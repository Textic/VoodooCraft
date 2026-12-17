package com.voodoocraft.client;

import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.registry.ModItems;
//? if <1.21.4 {
/*import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Shared client initialization, visual effect, and Puppet Possession helpers for VoodooCraft.
 * Registers legacy 1.21.1 item model predicates (modern 1.21.4+ versions use items/*.json conditions),
 * drives the Totem-style Voodoo Ward pop-up animation, and manages client-side possession camera control.
 */
public final class VoodooCraftClient {

    private static volatile boolean puppetActive = false;
    private static volatile int puppetTargetEntityId = -1;
    private static volatile String puppetTargetName = "";
    private static boolean cameraAttachedByVoodoo = false;

    private VoodooCraftClient() {
    }

    public static boolean isPuppetActive() {
        return puppetActive;
    }

    public static String getPuppetTargetName() {
        return puppetTargetName;
    }

    public static void handlePuppetState(PuppetStatePayload payload) {
        if (payload == null || !payload.active()) {
            puppetActive = false;
            puppetTargetEntityId = -1;
            puppetTargetName = "";
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null && cameraAttachedByVoodoo) {
                mc.setCameraEntity(mc.player);
            }
            cameraAttachedByVoodoo = false;
            return;
        }
        puppetActive = true;
        puppetTargetEntityId = payload.targetEntityId();
        puppetTargetName = payload.targetName() == null ? "" : payload.targetName();
    }

    public static void onClientTick(Minecraft mc) {
        if (mc == null) {
            return;
        }
        if (!puppetActive) {
            if (cameraAttachedByVoodoo) {
                if (mc.player != null) {
                    mc.setCameraEntity(mc.player);
                }
                cameraAttachedByVoodoo = false;
            }
            return;
        }

        if (mc.player == null || mc.level == null) {
            puppetActive = false;
            puppetTargetEntityId = -1;
            puppetTargetName = "";
            cameraAttachedByVoodoo = false;
            return;
        }

        Entity target = mc.level.getEntity(puppetTargetEntityId);
        if (target != null && target.isAlive()) {
            if (mc.getCameraEntity() != target) {
                mc.setCameraEntity(target);
            }
            cameraAttachedByVoodoo = true;
        }

        float forward = (mc.options.keyUp.isDown() ? 1.0f : 0.0f) - (mc.options.keyDown.isDown() ? 1.0f : 0.0f);
        float strafe = (mc.options.keyLeft.isDown() ? 1.0f : 0.0f) - (mc.options.keyRight.isDown() ? 1.0f : 0.0f);
        boolean jump = mc.options.keyJump.isDown();
        boolean sneak = mc.options.keyShift.isDown();
        boolean releaseEarly = mc.options.keyDrop.isDown();
        float yRot = mc.player.getYRot();
        float xRot = mc.player.getXRot();

        mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);

        ModNetworking.sendPuppetControlToServer(
                new PuppetControlPayload(forward, strafe, jump, sneak, yRot, xRot, releaseEarly)
        );
    }

    public static void openGrimoireScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            //? if >=26.2 {
            mc.gui.setScreen(new VoodooGrimoireScreen());
            //?} else {
            /*mc.setScreen(new VoodooGrimoireScreen());
            *///?}
        }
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
