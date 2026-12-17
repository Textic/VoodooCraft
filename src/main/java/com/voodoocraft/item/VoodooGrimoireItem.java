package com.voodoocraft.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.Level;

/**
 * Interactive 3D Occult Ritual Guide and Voodoo Altar hologram projector.
 * Uses a loader-safe client callback so no client-only classes are referenced on dedicated servers.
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
