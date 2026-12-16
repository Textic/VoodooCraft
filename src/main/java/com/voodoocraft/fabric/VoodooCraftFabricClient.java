//? if fabric && >=26.4 {
package com.voodoocraft.fabric;

import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.util.IdUtil;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public final class VoodooCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                IdUtil.of("voodoo_altar"),
                (BlockEntityRendererProvider<VoodooAltarBlockEntity, VoodooAltarRenderer.VoodooAltarRenderState>) VoodooAltarRenderer::new
        );
    }
}
//?} else if fabric && >=1.21.4 {
/*package com.voodoocraft.fabric;

import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class VoodooCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
    }
}
*///?} else if fabric {
/*package com.voodoocraft.fabric;

import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class VoodooCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
        VoodooCraftClient.registerItemPredicates();
    }
}
*///?}
