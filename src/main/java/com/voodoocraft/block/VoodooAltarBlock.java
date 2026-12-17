package com.voodoocraft.block;

import com.mojang.authlib.GameProfile;
//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
*///?}
import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.item.RawEffigyItem;
import com.voodoocraft.item.TaglockNeedleItem;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.ritual.RitualCircleDetector;
import com.voodoocraft.ritual.SoulLinkManager;
import com.voodoocraft.util.VoodooDamageHelper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.2 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Voodoo Altar block. Supports pure in-world ritual interactions with no GUI:
 * placing/retrieving effigies, dolls, and wards, awakening Raw Effigies via Imbuement,
 * binding/cleansing dolls or wards, Eternal Nether Star Infusion, and 3-tier Occult Circle Rituals
 * (Soul Link, Puppet Possession, Soul Swap, Summoning, Hex Transfer, and Sever Soul Link).
 */
public class VoodooAltarBlock extends BaseEntityBlock {

    private static final UUID NIL_UUID = new UUID(0L, 0L);

    /**
     * Live visual & functional Occult Circle tier (0 = Base Altar, 1 = Lesser, 2 = Greater, 3 = Abyssal).
     * Automatically updates as surrounding circle blocks are completed or broken.
     */
    public static final IntegerProperty CIRCLE_TIER = IntegerProperty.create("circle_tier", 0, 3);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0),
            Block.box(3.0, 3.0, 3.0, 13.0, 10.0, 13.0),
            Block.box(0.0, 10.0, 0.0, 16.0, 13.0, 16.0)
    );

    //? if <26.3 {
    /*public static final MapCodec<VoodooAltarBlock> CODEC = simpleCodec(VoodooAltarBlock::new);
    *///?}

    public VoodooAltarBlock(BlockBehaviour.Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any().setValue(CIRCLE_TIER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CIRCLE_TIER);
    }

    public static int getLightLevel(BlockState state) {
        int tier = state.hasProperty(CIRCLE_TIER) ? state.getValue(CIRCLE_TIER) : 0;
        return switch (tier) {
            case 1 -> 8;
            case 2 -> 11;
            case 3 -> 15;
            default -> 4;
        };
    }

    //? if <26.3 {
    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    *///?}

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VoodooAltarBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> blockEntityType
    ) {
        return createTickerHelper(
                blockEntityType,
                ModBlockEntities.voodooAltar(),
                level.isClientSide() ? VoodooAltarBlockEntity::clientTick : VoodooAltarBlockEntity::serverTick
        );
    }

    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof VoodooAltarBlockEntity altar) {
                altar.onAltarRemoved(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        ItemUseOutcome outcome = handleItemUse(stack, level, pos, player, hand);
        return switch (outcome) {
            case HANDLED -> InteractionResult.SUCCESS;
            case PASS -> InteractionResult.PASS;
        };
    }
    //?} else {
    /*@Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemUseOutcome outcome = handleItemUse(stack, level, pos, player, hand);
        return switch (outcome) {
            case HANDLED -> ItemInteractionResult.sidedSuccess(level.isClientSide());
            case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        };
    }
    *///?}

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {
        if (!(level.getBlockEntity(pos) instanceof VoodooAltarBlockEntity altar)) {
            return InteractionResult.PASS;
        }

        if (altar.isRitualActive()) {
            if (!level.isClientSide()) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                        "message.voodoocraft.altar.busy",
                        "The Voodoo Altar is already channeling a ritual."
                ));
            }
            return successInteraction(level);
        }

        if (!altar.hasPedestalItem()) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                    if (altar.hasOfferedSouls()) {
                        altar.clearOfferedSouls();
                        level.playSound((Player) null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.85f, 0.90f);
                        VoodooAltarBlockEntity.sendActionBar(
                                player,
                                Component.translatable("message.voodoocraft.altar.souls_cleared")
                        );
                    } else {
                        inspectRitualCircle(serverLevel, pos, player, altar);
                    }
                }
                return successInteraction(level);
            }

            if (player.getMainHandItem().isEmpty()) {
                if (!level.isClientSide()) {
                    if (altar.hasOfferedSouls()) {
                        int count = altar.getOfferedSoulCount();
                        int max = VoodooAltarBlockEntity.getMaxOfferedSouls();
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.altar.souls_queued_status",
                                "Offered souls: %s/%s (use a catalyst or Sneak + Right-Click to clear)",
                                count,
                                max
                        ));
                    } else {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.empty"));
                    }
                }
                return successInteraction(level);
            }
            return InteractionResult.PASS;
        }

        ItemStack pedestal = altar.getPedestalItem();
        if (pedestal.getItem() instanceof RawEffigyItem rawEffigy && !player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                VoodooTier tier = rawEffigy.getTier();
                VoodooConfig.TierSettings settings = tier.settings();
                if (!player.hasInfiniteMaterials()) {
                    if (player.experienceLevel < settings.ritualXpLevels) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.altar.insufficient_xp",
                                "You need at least %s XP levels to awaken this effigy.",
                                settings.ritualXpLevels
                        ));
                        return successInteraction(level);
                    }
                    if (player.getHealth() <= settings.ritualHealthCost) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.altar.insufficient_health",
                                "You need more than %s health to perform the blood sacrifice.",
                                VoodooAltarBlockEntity.formatHealthCost(settings.ritualHealthCost)
                        ));
                        return successInteraction(level);
                    }
                }
                altar.startImbueRitual(player);
                level.playSound((Player) null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.85f);
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                        "message.voodoocraft.altar.ritual_imbue_started",
                        "Awakening %s upon the Voodoo Altar...",
                        pedestal.getHoverName()
                ));
            }
            return successInteraction(level);
        }

        if (!level.isClientSide()) {
            ItemStack retrieved = altar.takePedestalItem();
            if (!retrieved.isEmpty()) {
                giveOrReturnItem(player, retrieved);
                level.playSound((Player) null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.90f, 1.0f);
                VoodooAltarBlockEntity.sendActionBar(
                        player,
                        Component.translatable("message.voodoocraft.altar.retrieved", retrieved.getHoverName())
                );
            }
        }
        return successInteraction(level);
    }

    private static void inspectRitualCircle(
            ServerLevel serverLevel,
            BlockPos pos,
            Player player,
            VoodooAltarBlockEntity altar
    ) {
        RitualCircleDetector.CircleScanResult scan = RitualCircleDetector.scan(serverLevel, pos);
        int targetPreviewTier = scan.tier() < 3 ? scan.tier() + 1 : 0;
        altar.setPreviewCircleTier(targetPreviewTier);
        if (scan.tier() >= 3) {
            VoodooAltarBlockEntity.sendActionBar(
                    player,
                    Component.translatable("message.voodoocraft.circle.max_tier", RitualCircleDetector.tierName(scan.tier()))
            );
            return;
        }
        RitualCircleDetector.spawnMissingGuideParticles(serverLevel, scan);
        Component message = Component.translatable(
                "message.voodoocraft.circle.tier_status",
                RitualCircleDetector.tierName(scan.tier())
        ).append(" - ").append(Component.translatable(
                "message.voodoocraft.circle.missing",
                RitualCircleDetector.formatMissingSummary(scan)
        ));
        VoodooAltarBlockEntity.sendActionBar(player, message);
    }

    private enum ItemUseOutcome {
        HANDLED,
        PASS
    }

    private ItemUseOutcome handleItemUse(
            ItemStack stack,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand
    ) {
        if (!(level.getBlockEntity(pos) instanceof VoodooAltarBlockEntity altar)) {
            return ItemUseOutcome.PASS;
        }

        if (altar.isRitualActive()) {
            if (!level.isClientSide()) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                        "message.voodoocraft.altar.busy",
                        "The Voodoo Altar is already channeling a ritual."
                ));
            }
            return ItemUseOutcome.HANDLED;
        }

        // Voodoo Grimoire projects or cycles the in-world 3D Ritual Circle hologram (even if pedestal holds an item).
        if (stack.getItem() instanceof VoodooGrimoireItem) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                int nextTier = altar.cyclePreviewCircleTier();
                if (nextTier > 0) {
                    int missingCount = RitualCircleDetector.getMissingBlueprintBlocks(serverLevel, pos, nextTier).size();
                    level.playSound(
                            (Player) null,
                            pos,
                            SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.BLOCKS,
                            0.90f,
                            0.85f + nextTier * 0.15f
                    );
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatable(
                            "message.voodoocraft.altar.preview_tier",
                            RitualCircleDetector.tierName(nextTier),
                            missingCount
                    ));
                } else {
                    level.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.70f, 0.70f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.preview_off"));
                }
            }
            return ItemUseOutcome.HANDLED;
        }

        // Empty pedestal (no Effigy, Doll, or Ward): handle placement, soul offering, severing, or occult catalysts.
        if (!altar.hasPedestalItem()) {
            if (stack.getItem() instanceof RawEffigyItem
                    || stack.getItem() instanceof VoodooDollItem
                    || stack.getItem() instanceof VoodooWardItem) {
                if (!level.isClientSide()) {
                    if (altar.hasOfferedSouls()) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.occupied"));
                        return ItemUseOutcome.HANDLED;
                    }
                    ItemStack placed = stack.copyWithCount(1);
                    altar.setPedestalItem(placed);
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    level.playSound((Player) null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.90f, 0.95f);
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable("message.voodoocraft.altar.placed_effigy", placed.getHoverName())
                    );
                }
                return ItemUseOutcome.HANDLED;
            }

            if (stack.getItem() instanceof TaglockNeedleItem) {
                if (!level.isClientSide()) {
                    if (!VoodooCraft.getConfig().enableOccultRituals) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                        return ItemUseOutcome.HANDLED;
                    }
                    BoundTarget taglockTarget = TaglockNeedleItem.getBoundTarget(stack);
                    if (taglockTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.bind.need_taglock"));
                        return ItemUseOutcome.HANDLED;
                    }
                    int maxSouls = VoodooAltarBlockEntity.getMaxOfferedSouls();
                    if (altar.getOfferedSoulCount() >= maxSouls) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.souls_full", maxSouls));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (altar.containsOfferedSoul(taglockTarget.targetUuid())) {
                        VoodooAltarBlockEntity.sendActionBar(
                                player,
                                Component.translatable("message.voodoocraft.altar.soul_duplicate", taglockTarget.targetName())
                        );
                        return ItemUseOutcome.HANDLED;
                    }
                    if (altar.addOfferedSoul(taglockTarget.withOwner(player.getUUID()))) {
                        if (!player.hasInfiniteMaterials()) {
                            if (stack.getCount() == 1) {
                                TaglockNeedleItem.clearBoundTarget(stack);
                            } else {
                                stack.shrink(1);
                                giveOrReturnItem(player, new ItemStack(ModItems.taglockNeedle()));
                            }
                        }
                        level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.95f, 1.05f);
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable(
                                "message.voodoocraft.altar.soul_offered",
                                taglockTarget.targetName(),
                                altar.getOfferedSoulCount(),
                                maxSouls
                        ));
                    }
                }
                return ItemUseOutcome.HANDLED;
            }

            if (stack.is(Items.PLAYER_HEAD)) {
                if (!level.isClientSide()) {
                    if (!VoodooCraft.getConfig().enableOccultRituals) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                        return ItemUseOutcome.HANDLED;
                    }
                    ResolvableProfile profile = stack.get(DataComponents.PROFILE);
                    BoundTarget headTarget = extractProfileTarget(profile, level, player);
                    if (headTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.taglock.invalid_target"));
                        return ItemUseOutcome.HANDLED;
                    }
                    int maxSouls = VoodooAltarBlockEntity.getMaxOfferedSouls();
                    if (altar.getOfferedSoulCount() >= maxSouls) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.souls_full", maxSouls));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (altar.containsOfferedSoul(headTarget.targetUuid())) {
                        VoodooAltarBlockEntity.sendActionBar(
                                player,
                                Component.translatable("message.voodoocraft.altar.soul_duplicate", headTarget.targetName())
                        );
                        return ItemUseOutcome.HANDLED;
                    }
                    if (altar.addOfferedSoul(headTarget)) {
                        if (!player.hasInfiniteMaterials()) {
                            stack.shrink(1);
                        }
                        level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.95f, 1.05f);
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable(
                                "message.voodoocraft.altar.soul_offered",
                                headTarget.targetName(),
                                altar.getOfferedSoulCount(),
                                maxSouls
                        ));
                    }
                }
                return ItemUseOutcome.HANDLED;
            }

            if (stack.is(Items.MILK_BUCKET)) {
                return handleSeverSoulLink(stack, level, pos, player, hand, altar);
            }

            if (altar.hasOfferedSouls()) {
                return handleOccultCatalyst(stack, level, pos, player, altar);
            }

            return ItemUseOutcome.PASS;
        }

        // Pedestal holds an Effigy, Doll, or Ward: run all existing pedestal rituals untouched!
        ItemStack pedestal = altar.getPedestalItem();

        // Pedestal holds a Voodoo Doll: support Eternal Infusion (Nether Star),
        // Binding (Taglock Needle / Player Head), and Cleansing (Milk / Water Bottle).
        if (pedestal.getItem() instanceof VoodooDollItem dollItem) {
            if (stack.is(Items.NETHER_STAR)) {
                if (!level.isClientSide()) {
                    if (!VoodooCraft.getConfig().enableNetherStarInfusion) {
                        VoodooAltarBlockEntity.sendActionBar(
                                player,
                                Component.translatable("message.voodoocraft.altar.eternal_disabled")
                        );
                        return ItemUseOutcome.HANDLED;
                    }
                    if (VoodooDollItem.isEternal(pedestal)) {
                        VoodooAltarBlockEntity.sendActionBar(
                                player,
                                Component.translatable("message.voodoocraft.altar.already_eternal")
                        );
                        return ItemUseOutcome.HANDLED;
                    }
                    if (player instanceof ServerPlayer serverPlayer) {
                        if (!player.hasInfiniteMaterials()) {
                            stack.shrink(1);
                        }
                        altar.startEternalInfusion(serverPlayer);
                        level.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 0.90f);
                        level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.85f, 1.15f);
                        VoodooAltarBlockEntity.sendActionBar(
                                serverPlayer,
                                Component.translatable("message.voodoocraft.altar.infuse_eternal_start")
                        );
                    }
                }
                return ItemUseOutcome.HANDLED;
            }

            BoundTarget existingTarget = VoodooDollItem.getBoundTarget(pedestal);
            boolean isBound = existingTarget != null;

            if (stack.getItem() instanceof TaglockNeedleItem) {
                if (!level.isClientSide()) {
                    if (isBound) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.bind.already_bound"));
                        return ItemUseOutcome.HANDLED;
                    }
                    BoundTarget taglockTarget = TaglockNeedleItem.getBoundTarget(stack);
                    if (taglockTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.bind.need_taglock"));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (VoodooAltarBlockEntity.isBossEntityType(taglockTarget.entityTypeId())
                            && !dollItem.getTier().settings().canBindBosses) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.bind.boss_tier_required",
                                "This tier of Voodoo Doll cannot bind a boss creature. Use an Abyssal Voodoo Doll."
                        ));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (!player.hasInfiniteMaterials()) {
                        if (stack.getCount() == 1) {
                            TaglockNeedleItem.clearBoundTarget(stack);
                        } else {
                            stack.shrink(1);
                            giveOrReturnItem(player, new ItemStack(ModItems.taglockNeedle()));
                        }
                    }
                    altar.startBindRitual(player, taglockTarget);
                    level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0f, 0.85f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_bind_started",
                            "Channeling sympathetic binding ritual for %s...",
                            taglockTarget.targetName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (stack.is(Items.PLAYER_HEAD)) {
                if (!level.isClientSide()) {
                    if (isBound) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.bind.already_bound"));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (!VoodooCraft.getConfig().allowPvpPlayers) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.taglock.invalid_target"));
                        return ItemUseOutcome.HANDLED;
                    }
                    ResolvableProfile profile = stack.get(DataComponents.PROFILE);
                    BoundTarget headTarget = extractProfileTarget(profile, level, player);
                    if (headTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.taglock.invalid_target"));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    altar.startBindRitual(player, headTarget);
                    level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0f, 0.85f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_bind_started",
                            "Channeling sympathetic binding ritual for %s...",
                            headTarget.targetName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (isBound && stack.is(Items.MILK_BUCKET)) {
                if (!level.isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    }
                    altar.startCleanseRitual(player);
                    level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.05f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_cleanse_started",
                            "Purifying %s upon the Voodoo Altar...",
                            pedestal.getHoverName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (isBound && isWaterBottle(stack)) {
                if (!level.isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    }
                    altar.startCleanseRitual(player);
                    level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.15f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_cleanse_started",
                            "Purifying %s upon the Voodoo Altar...",
                            pedestal.getHoverName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }
        }

        // Pedestal holds a Voodoo Ward: support Binding (Taglock Needle / Player Head, any player or mob)
        // and Cleansing (Milk Bucket / Water Bottle).
        if (pedestal.getItem() instanceof VoodooWardItem) {
            BoundTarget existingTarget = VoodooWardItem.getBoundTarget(pedestal);
            boolean isBound = existingTarget != null;

            if (stack.getItem() instanceof TaglockNeedleItem) {
                if (!level.isClientSide()) {
                    if (isBound) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.ward.already_bound",
                                "This Voodoo Ward is already bound to a target."
                        ));
                        return ItemUseOutcome.HANDLED;
                    }
                    BoundTarget taglockTarget = TaglockNeedleItem.getBoundTarget(stack);
                    if (taglockTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.bind.need_taglock"));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (!player.hasInfiniteMaterials()) {
                        if (stack.getCount() == 1) {
                            TaglockNeedleItem.clearBoundTarget(stack);
                        } else {
                            stack.shrink(1);
                            giveOrReturnItem(player, new ItemStack(ModItems.taglockNeedle()));
                        }
                    }
                    altar.startBindRitual(player, taglockTarget);
                    level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0f, 0.85f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_bind_started",
                            "Channeling sympathetic binding ritual for %s...",
                            taglockTarget.targetName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (stack.is(Items.PLAYER_HEAD)) {
                if (!level.isClientSide()) {
                    if (isBound) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                                "message.voodoocraft.ward.already_bound",
                                "This Voodoo Ward is already bound to a target."
                        ));
                        return ItemUseOutcome.HANDLED;
                    }
                    ResolvableProfile profile = stack.get(DataComponents.PROFILE);
                    BoundTarget headTarget = extractProfileTarget(profile, level, player);
                    if (headTarget == null) {
                        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.taglock.invalid_target"));
                        return ItemUseOutcome.HANDLED;
                    }
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    altar.startBindRitual(player, headTarget);
                    level.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0f, 0.85f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_bind_started",
                            "Channeling sympathetic binding ritual for %s...",
                            headTarget.targetName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (isBound && stack.is(Items.MILK_BUCKET)) {
                if (!level.isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    }
                    altar.startCleanseRitual(player);
                    level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.05f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_cleanse_started",
                            "Purifying %s upon the Voodoo Altar...",
                            pedestal.getHoverName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }

            if (isBound && isWaterBottle(stack)) {
                if (!level.isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    }
                    altar.startCleanseRitual(player);
                    level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.15f);
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                            "message.voodoocraft.altar.ritual_cleanse_started",
                            "Purifying %s upon the Voodoo Altar...",
                            pedestal.getHoverName()
                    ));
                }
                return ItemUseOutcome.HANDLED;
            }
        }

        // Trying to bind or infuse a Raw Effigy before awakening it: remind the player to consecrate it first.
        if (pedestal.getItem() instanceof RawEffigyItem
                && (stack.getItem() instanceof TaglockNeedleItem
                || stack.is(Items.PLAYER_HEAD)
                || stack.is(Items.NETHER_STAR))) {
            if (!level.isClientSide()) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("tooltip.voodoocraft.raw_effigy.hint"));
            }
            return ItemUseOutcome.HANDLED;
        }

        // Trying to place another effigy, doll, or ward when the pedestal is already occupied.
        if (stack.getItem() instanceof RawEffigyItem
                || stack.getItem() instanceof VoodooDollItem
                || stack.getItem() instanceof VoodooWardItem) {
            if (!level.isClientSide()) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.occupied"));
            }
            return ItemUseOutcome.HANDLED;
        }

        return ItemUseOutcome.PASS;
    }

    private static ItemUseOutcome handleSeverSoulLink(
            ItemStack stack,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            VoodooAltarBlockEntity altar
    ) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel) || serverLevel.getServer() == null) {
            return ItemUseOutcome.HANDLED;
        }

        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enableSoulLink) {
            VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
            return ItemUseOutcome.HANDLED;
        }

        MinecraftServer server = serverLevel.getServer();
        int soulCount = altar.getOfferedSoulCount();
        if (soulCount == 0) {
            if (!SoulLinkManager.hasActiveSoulLink(server, player.getUUID())) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.ritual.soul_link.none_active"));
                return ItemUseOutcome.HANDLED;
            }
            if (!player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            }
            altar.startOccultRitual(player, VoodooAltarBlockEntity.RitualType.SEVER_SOUL_LINK, 40, 0, 0, 0.0f);
            level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.05f);
            return ItemUseOutcome.HANDLED;
        }

        if (soulCount == 1) {
            RitualCircleDetector.CircleScanResult scan = RitualCircleDetector.scan(serverLevel, pos);
            if (scan.tier() < 1) {
                RitualCircleDetector.spawnMissingGuideParticles(serverLevel, scan);
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable(
                        "message.voodoocraft.circle.tier_required",
                        RitualCircleDetector.tierName(1),
                        RitualCircleDetector.formatMissingSummary(scan)
                ));
                return ItemUseOutcome.HANDLED;
            }
            UUID targetUuid = altar.getOfferedSouls().get(0).targetUuid();
            if (!SoulLinkManager.hasActiveSoulLink(server, targetUuid)) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.ritual.soul_link.none_active"));
                return ItemUseOutcome.HANDLED;
            }
            if (!player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            }
            altar.startOccultRitual(player, VoodooAltarBlockEntity.RitualType.SEVER_SOUL_LINK, 40, scan.tier(), 0, 0.0f);
            level.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.90f, 1.05f);
            return ItemUseOutcome.HANDLED;
        }

        VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "0 or 1"));
        return ItemUseOutcome.HANDLED;
    }

    private static ItemUseOutcome handleOccultCatalyst(
            ItemStack stack,
            Level level,
            BlockPos pos,
            Player player,
            VoodooAltarBlockEntity altar
    ) {
        boolean isSoulLantern = stack.is(Items.SOUL_LANTERN);
        boolean isNetherStar = stack.is(Items.NETHER_STAR);
        boolean isEnderEye = stack.is(Items.ENDER_EYE);
        boolean isChorusFruit = stack.is(Items.CHORUS_FRUIT);
        boolean isEnderPearl = stack.is(Items.ENDER_PEARL);
        boolean isFermentedEye = stack.is(Items.FERMENTED_SPIDER_EYE);

        if (!isSoulLantern && !isNetherStar && !isEnderEye && !isChorusFruit && !isEnderPearl && !isFermentedEye) {
            return ItemUseOutcome.PASS;
        }
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return ItemUseOutcome.HANDLED;
        }

        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals) {
            VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
            return ItemUseOutcome.HANDLED;
        }

        List<BoundTarget> souls = altar.getOfferedSouls();
        int soulCount = souls.size();

        if (isSoulLantern || isNetherStar) {
            if (!config.enableSoulLink || (isNetherStar && !config.allowNetherStarPermanentSoulLink)) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                return ItemUseOutcome.HANDLED;
            }
            if (soulCount < 2) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "2+"));
                return ItemUseOutcome.HANDLED;
            }
            boolean hasBoss = containsBossSoul(serverLevel, souls);
            int requiredTier = hasBoss ? 3 : (soulCount >= 3 ? 2 : 1);
            int xpCost = hasBoss ? 15 : (soulCount >= 3 ? 8 : 4);
            float healthCost = hasBoss ? 6.0f : (soulCount >= 3 ? 4.0f : 2.0f);
            int duration = isNetherStar ? 100 : 80;
            VoodooAltarBlockEntity.RitualType type = isNetherStar
                    ? VoodooAltarBlockEntity.RitualType.SOUL_LINK_PERMANENT
                    : VoodooAltarBlockEntity.RitualType.SOUL_LINK;
            tryStartOccultRitual(
                    serverLevel, pos, player, stack, altar,
                    type, duration, requiredTier, xpCost, healthCost,
                    Component.translatable("message.voodoocraft.ritual.soul_link.started", soulCount)
            );
            return ItemUseOutcome.HANDLED;
        }

        if (isEnderEye) {
            if (!config.enablePossessionRitual) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                return ItemUseOutcome.HANDLED;
            }
            if (soulCount != 1) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "1"));
                return ItemUseOutcome.HANDLED;
            }
            boolean crossDim = hasCrossDimensionTarget(serverLevel, souls);
            int requiredTier = crossDim ? 3 : 2;
            int xpCost = crossDim ? 12 : 8;
            float healthCost = crossDim ? 6.0f : 4.0f;
            tryStartOccultRitual(
                    serverLevel, pos, player, stack, altar,
                    VoodooAltarBlockEntity.RitualType.POSSESSION, 80, requiredTier, xpCost, healthCost,
                    Component.translatable("message.voodoocraft.ritual.possession.started", souls.get(0).targetName())
            );
            return ItemUseOutcome.HANDLED;
        }

        if (isChorusFruit) {
            if (!config.enableSoulSwapRitual) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                return ItemUseOutcome.HANDLED;
            }
            if (soulCount < 1 || soulCount > 2) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "1-2"));
                return ItemUseOutcome.HANDLED;
            }
            boolean crossDim = hasCrossDimensionTarget(serverLevel, souls);
            int requiredTier = crossDim ? 3 : 1;
            int xpCost = crossDim ? 10 : 4;
            float healthCost = crossDim ? 4.0f : 2.0f;
            tryStartOccultRitual(
                    serverLevel, pos, player, stack, altar,
                    VoodooAltarBlockEntity.RitualType.SOUL_SWAP, 60, requiredTier, xpCost, healthCost,
                    Component.translatable("message.voodoocraft.ritual.swap.started")
            );
            return ItemUseOutcome.HANDLED;
        }

        if (isEnderPearl) {
            if (!config.enableSummonRitual) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
                return ItemUseOutcome.HANDLED;
            }
            if (soulCount != 1) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "1"));
                return ItemUseOutcome.HANDLED;
            }
            boolean crossDim = hasCrossDimensionTarget(serverLevel, souls);
            int requiredTier = crossDim ? 3 : 2;
            int xpCost = crossDim ? 12 : 6;
            float healthCost = crossDim ? 6.0f : 4.0f;
            int warnSeconds = Math.max(1, config.summonWarningTicks / 20);
            tryStartOccultRitual(
                    serverLevel, pos, player, stack, altar,
                    VoodooAltarBlockEntity.RitualType.SUMMON, 40, requiredTier, xpCost, healthCost,
                    Component.translatable("message.voodoocraft.ritual.summon.started", souls.get(0).targetName(), warnSeconds)
            );
            return ItemUseOutcome.HANDLED;
        }

        // Fermented Spider Eye -> Hex Transfer
        if (!config.enableHexTransferRitual) {
            VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.ritual_disabled"));
            return ItemUseOutcome.HANDLED;
        }
        if (soulCount != 1) {
            VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.need_souls", "1"));
            return ItemUseOutcome.HANDLED;
        }
        tryStartOccultRitual(
                serverLevel, pos, player, stack, altar,
                VoodooAltarBlockEntity.RitualType.HEX_TRANSFER, 60, 1, 3, 2.0f,
                Component.translatable("message.voodoocraft.ritual.hex.started", souls.get(0).targetName())
        );
        return ItemUseOutcome.HANDLED;
    }

    private static void tryStartOccultRitual(
            ServerLevel serverLevel,
            BlockPos pos,
            Player player,
            ItemStack catalyst,
            VoodooAltarBlockEntity altar,
            VoodooAltarBlockEntity.RitualType type,
            int durationTicks,
            int requiredTier,
            int xpCost,
            float healthCost,
            Component startedMessage
    ) {
        RitualCircleDetector.CircleScanResult scan = RitualCircleDetector.scan(serverLevel, pos);
        if (scan.tier() < requiredTier) {
            RitualCircleDetector.spawnMissingGuideParticles(serverLevel, scan);
            VoodooAltarBlockEntity.sendActionBar(player, Component.translatable(
                    "message.voodoocraft.circle.tier_required",
                    RitualCircleDetector.tierName(requiredTier),
                    RitualCircleDetector.formatMissingSummary(scan)
            ));
            return;
        }

        if (!player.hasInfiniteMaterials()) {
            if (xpCost > 0 && player.experienceLevel < xpCost) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_xp",
                        "You need at least %s XP levels to perform this ritual.",
                        xpCost
                ));
                return;
            }
            if (healthCost > 0.0f && player.getHealth() <= healthCost) {
                VoodooAltarBlockEntity.sendActionBar(player, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_health",
                        "You need more than %s health to perform the blood sacrifice.",
                        VoodooAltarBlockEntity.formatHealthCost(healthCost)
                ));
                return;
            }
            catalyst.shrink(1);
        }

        altar.startOccultRitual(player, type, durationTicks, scan.tier(), xpCost, healthCost);
        serverLevel.playSound((Player) null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.80f);
        serverLevel.playSound((Player) null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.90f, 0.90f);
        VoodooAltarBlockEntity.sendActionBar(player, startedMessage);
    }

    private static boolean containsBossSoul(ServerLevel altarLevel, List<BoundTarget> souls) {
        MinecraftServer server = altarLevel.getServer();
        for (BoundTarget soul : souls) {
            if (VoodooAltarBlockEntity.isBossEntityType(soul.entityTypeId())) {
                return true;
            }
            if (server != null) {
                LivingEntity entity = findLoadedLivingEntity(server, soul.targetUuid());
                if (entity != null && VoodooDamageHelper.isBoss(entity)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasCrossDimensionTarget(ServerLevel altarLevel, List<BoundTarget> souls) {
        MinecraftServer server = altarLevel.getServer();
        if (server == null) {
            return false;
        }
        for (BoundTarget soul : souls) {
            LivingEntity entity = findLoadedLivingEntity(server, soul.targetUuid());
            if (entity != null && entity.level().dimension() != altarLevel.dimension()) {
                return true;
            }
        }
        return false;
    }

    private static LivingEntity findLoadedLivingEntity(MinecraftServer server, UUID uuid) {
        if (uuid == null) {
            return null;
        }
        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(uuid);
        if (onlinePlayer != null) {
            return onlinePlayer;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        if (!stack.is(Items.POTION)) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }

    private static BoundTarget extractProfileTarget(ResolvableProfile profile, Level level, Player initiator) {
        if (profile == null) {
            return null;
        }

        //? if >=1.21.9 {
        GameProfile gameProfile = profile.partialProfile();
        UUID targetUuid = gameProfile.id();
        String targetName = profile.name().orElse(gameProfile.name());
        //?} else {
        /*GameProfile gameProfile = profile.gameProfile();
        UUID targetUuid = profile.id().orElse(gameProfile.getId());
        String targetName = profile.name().orElse(gameProfile.getName());
        *///?}

        if ((targetUuid == null || NIL_UUID.equals(targetUuid))
                && targetName != null
                && !targetName.isBlank()
                && level instanceof ServerLevel serverLevel
                && serverLevel.getServer() != null) {
            ServerPlayer online = serverLevel.getServer().getPlayerList().getPlayerByName(targetName);
            if (online != null) {
                targetUuid = online.getUUID();
                targetName = online.getName().getString();
            }
        }

        if (targetUuid == null || NIL_UUID.equals(targetUuid)) {
            return null;
        }
        String displayName = (targetName != null && !targetName.isBlank()) ? targetName : targetUuid.toString();
        return new BoundTarget(targetUuid, displayName, true, "minecraft:player", Optional.of(initiator.getUUID()));
    }

    private static void giveOrReturnItem(Player player, ItemStack stack) {
        //? if >=26.3 {
        player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        //?} else {
        /*player.getInventory().placeItemBackInInventory(stack);
        *///?}
    }

    private static InteractionResult successInteraction(Level level) {
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*return InteractionResult.sidedSuccess(level.isClientSide());
        *///?}
    }
}
