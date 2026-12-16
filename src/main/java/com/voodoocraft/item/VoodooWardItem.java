package com.voodoocraft.item;

import com.voodoocraft.VoodooCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
//?} else {
/*import java.util.List;
*///?}

import java.util.function.Consumer;

/**
 * Passive protective poppet carried in the player's inventory or offhand.
 * Automatically intercepts and absorbs incoming voodoo curses until its charges are depleted.
 */
public class VoodooWardItem extends Item {

    public VoodooWardItem(Properties properties) {
        super(properties);
    }

    public static int getConfiguredMaxCharges() {
        return Math.max(1, VoodooCraft.getConfig().voodooWardCharges);
    }

    public static void syncMaxCharges(ItemStack stack) {
        int configured = getConfiguredMaxCharges();
        if (stack.getMaxDamage() != configured) {
            stack.set(DataComponents.MAX_DAMAGE, configured);
            if (stack.getDamageValue() > configured) {
                stack.setDamageValue(configured);
            }
        }
        if (!stack.has(DataComponents.DAMAGE)) {
            stack.set(DataComponents.DAMAGE, 0);
        }
    }

    public static int getRemainingCharges(ItemStack stack) {
        int max = getConfiguredMaxCharges();
        return Math.max(0, max - stack.getDamageValue());
    }

    /**
     * Consumes the requested charge count from the ward stack.
     *
     * @return {@code true} if the ward shattered (0 charges remaining), {@code false} otherwise.
     */
    public static boolean consumeCharges(ItemStack stack, int amount) {
        syncMaxCharges(stack);
        int max = stack.getMaxDamage();
        int nextDamage = stack.getDamageValue() + Math.max(1, amount);
        if (nextDamage >= max) {
            stack.setDamageValue(max);
            stack.shrink(1);
            return true;
        }
        stack.setDamageValue(nextDamage);
        return false;
    }

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        int max = getConfiguredMaxCharges();
        int remaining = Math.max(0, max - stack.getDamageValue());
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ward.hint")
                .withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.charges", remaining, max)
                .withStyle(ChatFormatting.GOLD));
    }

    //? if >=1.21.11 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        buildTooltip(stack, tooltipAdder);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        buildTooltip(stack, tooltipComponents::add);
    }
    *///?}
}
