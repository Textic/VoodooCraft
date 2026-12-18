//? if neoforge && >=26.4 {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.block.WardTableBlockEntity;
import com.voodoocraft.client.PuppetInventoryScreen;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.menu.PuppetInventoryMenu;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> ClientPacketDistributor.sendToServer(payload));
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterClientRegistries);
    }

    private static void onRegisterClientRegistries(RegisterEvent event) {
        event.register(
                ClientRegistries.BLOCK_ENTITY_RENDERER,
                IdUtil.of("voodoo_altar"),
                () -> (BlockEntityRendererProvider<VoodooAltarBlockEntity, VoodooAltarRenderer.VoodooAltarRenderState>) VoodooAltarRenderer::new
        );
        event.register(
                ClientRegistries.BLOCK_ENTITY_RENDERER,
                IdUtil.of("ward_table"),
                () -> (BlockEntityRendererProvider<WardTableBlockEntity, WardTableRenderer.WardTableRenderState>) WardTableRenderer::new
        );
        event.register(
                ClientRegistries.MENU_SCREEN,
                IdUtil.of("puppet_inventory"),
                () -> (MenuScreens.ScreenConstructor<PuppetInventoryMenu, PuppetInventoryScreen>) PuppetInventoryScreen::new
        );
    }
}
*///?} else if neoforge && >=1.21.4 {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.client.PuppetInventoryScreen;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> ClientPacketDistributor.sendToServer(payload));
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterRenderers);
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterMenuScreens);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.wardTable(), WardTableRenderer::new);
    }

    private static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.puppetInventory(), PuppetInventoryScreen::new);
    }
}
*///?} else if neoforge {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.client.PuppetInventoryScreen;
import com.voodoocraft.client.VoodooAltarRenderer;
import com.voodoocraft.client.VoodooCraftClient;
import com.voodoocraft.client.WardTableRenderer;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = VoodooCraft.MOD_ID, dist = Dist.CLIENT)
public final class VoodooCraftNeoForgeClient {
    public VoodooCraftNeoForgeClient(IEventBus modBus) {
        ModNetworking.setClientWardActivationHandler(VoodooCraftClient::displayWardTotemAnimation);
        ModNetworking.setClientPuppetStateHandler(VoodooCraftClient::handlePuppetState);
        ModNetworking.setClientPuppetVictimControlHandler(VoodooCraftClient::handlePuppetVictimControl);
        ModNetworking.setClientPuppetHotbarHandler(VoodooCraftClient::handlePuppetHotbar);
        VoodooGrimoireItem.setClientOpenHandler(VoodooCraftClient::openGrimoireScreen);
        ModNetworking.setClientSendPuppetControl(payload -> PacketDistributor.sendToServer(payload));
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterRenderers);
        modBus.addListener(VoodooCraftNeoForgeClient::onRegisterMenuScreens);
        modBus.addListener(VoodooCraftNeoForgeClient::onClientSetup);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.voodooAltar(), VoodooAltarRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.wardTable(), WardTableRenderer::new);
    }

    private static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.puppetInventory(), PuppetInventoryScreen::new);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(VoodooCraftClient::registerItemPredicates);
    }
}
*///?}
