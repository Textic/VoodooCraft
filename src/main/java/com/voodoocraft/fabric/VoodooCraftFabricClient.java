//? if fabric && >=26.4 {
package com.voodoocraft.fabric;

import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.block.WardTableBlockEntity;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetHotbarPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.network.PuppetVictimControlPayload;
import com.voodoocraft.network.WardActivationPayload;
import com.voodoocraft.util.IdUtil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                IdUtil.of("ward_table"),
                (BlockEntityRendererProvider<WardTableBlockEntity, WardTableRenderer.WardTableRenderState>) WardTableRenderer::new
        );
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> {
            if (ClientPlayNetworking.canSend(PuppetControlPayload.TYPE)) {
                ClientPlayNetworking.send(payload);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(
                WardActivationPayload.TYPE,
                (payload, context) -> context.client().execute(ModNetworking::handleClientWardActivation)
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetStatePayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetState(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetVictimControlPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetVictimControl(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetHotbarPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetHotbar(payload))
        );
    }
}
//?} else if fabric && >=1.21.4 {
/*package com.voodoocraft.fabric;

import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetHotbarPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.network.PuppetVictimControlPayload;
import com.voodoocraft.network.WardActivationPayload;
import com.voodoocraft.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class VoodooCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.wardTable(), WardTableRenderer::new);
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> {
            if (ClientPlayNetworking.canSend(PuppetControlPayload.TYPE)) {
                ClientPlayNetworking.send(payload);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(
                WardActivationPayload.TYPE,
                (payload, context) -> context.client().execute(ModNetworking::handleClientWardActivation)
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetStatePayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetState(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetVictimControlPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetVictimControl(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetHotbarPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetHotbar(payload))
        );
    }
}
*///?} else if fabric {
/*package com.voodoocraft.fabric;

import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetHotbarPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.network.PuppetVictimControlPayload;
import com.voodoocraft.network.WardActivationPayload;
import com.voodoocraft.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class VoodooCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.wardTable(), WardTableRenderer::new);
        VoodooCraftClient.registerItemPredicates();
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> {
            if (ClientPlayNetworking.canSend(PuppetControlPayload.TYPE)) {
                ClientPlayNetworking.send(payload);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(
                WardActivationPayload.TYPE,
                (payload, context) -> context.client().execute(ModNetworking::handleClientWardActivation)
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetStatePayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetState(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetVictimControlPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetVictimControl(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PuppetHotbarPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ModNetworking.handleClientPuppetHotbar(payload))
        );
    }
}
*///?}
