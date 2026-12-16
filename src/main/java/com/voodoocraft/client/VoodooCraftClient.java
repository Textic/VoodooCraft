package com.voodoocraft.client;

import com.voodoocraft.registry.ModItems;
//? if <1.21.4 {
/*import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Shared client initialization and visual effect helpers for VoodooCraft.
 * Registers legacy 1.21.1 item model predicates (modern 1.21.4+ versions use items/*.json conditions)
 * and drives the client-side Totem-style Voodoo Ward activation pop-up animation.
 */
public final class VoodooCraftClient {

    private VoodooCraftClient() {
    }

    public static void displayWardTotemAnimation() {
        Minecraft mc = Minecraft.getInstance();
        ItemStack wardIcon = new ItemStack(ModItems.voodooWard());
        //? if >=26.3 {
        if (mc.player != null) {
            mc.player.displayItemActivation(wardIcon);
        }
        //?} else {
        /*if (mc.gameRenderer != null) {
            mc.gameRenderer.displayItemActivation(wardIcon);
        }
        *///?}
    }

    public static void registerItemPredicates() {
        //? if <1.21.4 {
        /*ResourceLocation boundPredicate = IdUtil.of("bound");
        registerBoundPredicate(ModItems.strawVoodooDoll(), boundPredicate);
        registerBoundPredicate(ModItems.soulVoodooDoll(), boundPredicate);
        registerBoundPredicate(ModItems.abyssalVoodooDoll(), boundPredicate);
        registerBoundPredicate(ModItems.taglockNeedle(), boundPredicate);
        *///?}
    }

    //? if <1.21.4 {
    /*private static void registerBoundPredicate(Item item, ResourceLocation predicateId) {
        ItemProperties.register(item, predicateId, (stack, level, entity, seed) ->
                stack.has(ModDataComponents.boundTarget()) ? 1.0f : 0.0f
        );
    }
    *///?}
}
