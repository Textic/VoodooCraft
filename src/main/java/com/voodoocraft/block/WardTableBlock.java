package com.voodoocraft.block;

//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
*///?}
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Voodoo Ward Table block. Holds up to 6 Voodoo Wards in-world and protects
 * its owner remotely against incoming voodoo curses.
 */
public class WardTableBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0);

    //? if <26.3 {
    /*public static final MapCodec<WardTableBlock> CODEC = simpleCodec(WardTableBlock::new);
    *///?}

    public WardTableBlock(BlockBehaviour.Properties props) {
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
        return new WardTableBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> blockEntityType
    ) {
        return createTickerHelper(
                blockEntityType,
                ModBlockEntities.wardTable(),
                level.isClientSide() ? WardTableBlockEntity::clientTick : WardTableBlockEntity::serverTick
        );
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer != null && level.getBlockEntity(pos) instanceof WardTableBlockEntity table) {
            table.setOwner(placer.getUUID(), placer.getName().getString());
        }
    }

    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof WardTableBlockEntity table) {
                table.dropAllWardsAndUnregister(level, pos);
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
        ItemUseOutcome outcome = handleItemUse(stack, level, pos, player);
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
        ItemUseOutcome outcome = handleItemUse(stack, level, pos, player);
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
        if (!(level.getBlockEntity(pos) instanceof WardTableBlockEntity table)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                if (table.hasOwner() && !table.isOwner(player)) {
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable("message.voodoocraft.ward_table.not_owner", displayOwnerName(table))
                    );
                    return successInteraction(level);
                }
                ItemStack removed = table.removeLastWard();
                if (!removed.isEmpty()) {
                    giveOrReturnItem(player, removed);
                    level.playSound((Player) null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.80f, 1.05f);
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable(
                                    "message.voodoocraft.ward_table.removed",
                                    table.getWardCount(),
                                    WardTableBlockEntity.MAX_WARDS
                            )
                    );
                } else {
                    sendStatus(player, table);
                }
            }
            return successInteraction(level);
        }

        if (!level.isClientSide()) {
            sendStatus(player, table);
        }
        return successInteraction(level);
    }

    private enum ItemUseOutcome {
        HANDLED,
        PASS
    }

    private ItemUseOutcome handleItemUse(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof WardTableBlockEntity table)) {
            return ItemUseOutcome.PASS;
        }

        if (stack.getItem() instanceof VoodooWardItem) {
            if (!level.isClientSide()) {
                if (!table.hasOwner()) {
                    table.setOwner(player.getUUID(), player.getName().getString());
                } else if (!table.isOwner(player)) {
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable("message.voodoocraft.ward_table.not_owner", displayOwnerName(table))
                    );
                    return ItemUseOutcome.HANDLED;
                }

                if (!VoodooWardItem.isBound(stack)) {
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable("message.voodoocraft.ward_table.must_be_bound")
                    );
                    return ItemUseOutcome.HANDLED;
                }

                if (table.getWardCount() >= WardTableBlockEntity.MAX_WARDS) {
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable("message.voodoocraft.ward_table.full")
                    );
                    return ItemUseOutcome.HANDLED;
                }

                if (table.addWard(stack)) {
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    level.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.90f, 1.15f);
                    VoodooAltarBlockEntity.sendActionBar(
                            player,
                            Component.translatable(
                                    "message.voodoocraft.ward_table.placed",
                                    table.getWardCount(),
                                    WardTableBlockEntity.MAX_WARDS
                            )
                    );
                }
            }
            return ItemUseOutcome.HANDLED;
        }

        return ItemUseOutcome.PASS;
    }

    private static void sendStatus(Player player, WardTableBlockEntity table) {
        VoodooAltarBlockEntity.sendActionBar(
                player,
                Component.translatable(
                        "message.voodoocraft.ward_table.status",
                        displayOwnerName(table),
                        table.getWardCount(),
                        WardTableBlockEntity.MAX_WARDS,
                        table.getTotalRemainingCharges()
                )
        );
    }

    private static String displayOwnerName(WardTableBlockEntity table) {
        String name = table.getOwnerName();
        return (name == null || name.isBlank()) ? "Unclaimed" : name;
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
