package com.voodoocraft.item;

import com.voodoocraft.core.VoodooTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
//?} else {
/*import java.util.List;
import java.util.function.Consumer;
*///?}

/**
 * Unawakened voodoo effigy that must be consecrated upon a Voodoo Altar to become a usable Voodoo Doll.
 */
public class RawEffigyItem extends Item {
    private final VoodooTier tier;

    public RawEffigyItem(VoodooTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public VoodooTier getTier() {
        return this.tier;
    }

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(Component.translatable(this.tier.translationKey()).withStyle(this.tier.color()));
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.raw_effigy.hint")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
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
