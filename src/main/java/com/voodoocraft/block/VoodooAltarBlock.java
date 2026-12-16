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
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
//? if <1.21.5 {
/*import net.minecraft.world.Containers;
*///?}
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.2 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Voodoo Altar block. Supports pure in-world ritual interactions with no GUI:
 * placing/retrieving effigies, dolls, and wards, awakening Raw Effigies via Imbuement,
 * binding dolls or wards with filled Taglock Needles or Player Heads, cleansing bound dolls
 * or wards, and infusing any Voodoo Doll with a Nether Star for permanent infinite durability.
 */
public class VoodooAltarBlock extends BaseEntityBlock {

    private static final UUID NIL_UUID = new UUID(0L, 0L);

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
            if (blockEntity instanceof VoodooAltarBlockEntity altar && altar.hasPedestalItem()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, altar.takePedestalItem());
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
            if (player.getMainHandItem().isEmpty()) {
                if (!level.isClientSide()) {
                    VoodooAltarBlockEntity.sendActionBar(player, Component.translatable("message.voodoocraft.altar.empty"));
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

        // Empty pedestal: place a Raw Effigy, Voodoo Doll, or Voodoo Ward onto the altar.
        if (!altar.hasPedestalItem()) {
            if (stack.getItem() instanceof RawEffigyItem
                    || stack.getItem() instanceof VoodooDollItem
                    || stack.getItem() instanceof VoodooWardItem) {
                if (!level.isClientSide()) {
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
            return ItemUseOutcome.PASS;
        }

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
