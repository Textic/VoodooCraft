//? if neoforge && >=26.4 {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterClientRegistries);
    }

    private static void onRegisterClientRegistries(RegisterEvent event) {
        event.register(
                ClientRegistries.BLOCK_ENTITY_RENDERER,
                IdUtil.of("voodoo_altar"),
                () -> (BlockEntityRendererProvider<VoodooAltarBlockEntity, VoodooAltarRenderer.VoodooAltarRenderState>) VoodooAltarRenderer::new
        );
    }
}
*///?} else if neoforge && >=1.21.4 {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.registry.ModBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterRenderers);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
    }
}
*///?} else if neoforge {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.registry.ModBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterRenderers);
        modBus.addListener(VoodooCraftNeoForgeClient::onClientSetup);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(VoodooCraftClient::registerItemPredicates);
    }
}
*///?}
