package com.voodoocraft.item;

import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.ritual.RitualCircleDetector;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
//?} else {
/*import java.util.List;
import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Interactive 3D Occult Ritual Guide and Voodoo Altar hologram projector.
 * Uses a loader-safe client callback so no client-only classes are referenced on dedicated servers.
 * Overrides {@link #useOn(UseOnContext)} so Creative Sneak + Right-Click on a Voodoo Altar
 * auto-builds the selected Ritual Circle directly instead of opening the Grimoire screen.
 */
public class VoodooGrimoireItem extends Item {
    private static volatile Runnable clientOpenHandler = () -> {
    };

    public VoodooGrimoireItem(Properties properties) {
        super(properties);
    }

    public static void setClientOpenHandler(Runnable handler) {
        clientOpenHandler = handler != null ? handler : () -> {
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player != null
                && level.getBlockState(pos).is(ModBlocks.voodooAltar())
                && level.getBlockEntity(pos) instanceof VoodooAltarBlockEntity altar) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                if (player.isShiftKeyDown() && player.hasInfiniteMaterials()) {
                    int targetTier = altar.getPreviewCircleTier();
                    if (targetTier <= 0) {
                        RitualCircleDetector.CircleScanResult scan = RitualCircleDetector.scan(serverLevel, pos);
                        targetTier = Math.min(3, scan.tier() + 1);
                    }
                    RitualCircleDetector.autoBuildCircle(serverLevel, pos, targetTier);
                    altar.setPreviewCircleTier(0);
                    serverLevel.playSound((Player) null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 1.15f);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                            36, 1.2, 0.6, 1.2, 0.08);
                    return InteractionResult.SUCCESS;
                }
                int nextTier = altar.cyclePreviewCircleTier();
                float pitch = nextTier > 0 ? (0.85f + nextTier * 0.15f) : 0.70f;
                level.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.90f, pitch);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private InteractionResult handleUse(Level level) {
        if (level.isClientSide()) {
            clientOpenHandler.run();
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.21.11 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return handleUse(level);
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        handleUse(level);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    *///?}

    private void buildTooltip(Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.grimoire.hint")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.grimoire.altar_hint")
                .withStyle(ChatFormatting.GRAY));
    }

    //? if >=1.21.11 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        buildTooltip(tooltipAdder);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        buildTooltip(tooltipComponents::add);
    }
    *///?}
}
