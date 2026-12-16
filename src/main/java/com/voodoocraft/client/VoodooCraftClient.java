package com.voodoocraft.client;

//? if <1.21.4 {
/*import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
*///?}

/**
 * Shared client initialization helpers for VoodooCraft.
 * Registers legacy 1.21.1 item model predicates (modern 1.21.4+ versions use items/*.json conditions).
 */
public final class VoodooCraftClient {

    private VoodooCraftClient() {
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
