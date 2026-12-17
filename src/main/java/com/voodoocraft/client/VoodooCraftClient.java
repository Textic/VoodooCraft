package com.voodoocraft.client;

import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.network.PuppetVictimControlPayload;
import com.voodoocraft.registry.ModItems;
//? if <1.21.4 {
/*import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Shared client initialization, visual effects, and zero-lag Puppet Possession controller.
 * Supports both Caster mode (0ms local camera-look sync on the puppet + attack/ability capture +
 * own-body visibility) and Victim mode (hidden HUD with countdown overlay + smooth native client-side
 * movement driven by the caster's live inputs).
 */
public final class VoodooCraftClient {

    private static volatile byte puppetMode = PuppetStatePayload.MODE_OFF;
    private static volatile int puppetTargetEntityId = -1;
    private static volatile String puppetDisplayName = "";
    private static volatile int puppetRemainingTicks = 0;

    private static boolean cameraAttachedByVoodoo = false;
    private static boolean pendingAttackPulse = false;
    private static boolean pendingUsePulse = false;

    // Victim-side live control inputs received from server
    private static volatile float victimForward = 0.0f;
    private static volatile float victimStrafe = 0.0f;
    private static volatile boolean victimJump = false;
    private static volatile boolean victimSneak = false;
    private static volatile float victimYRot = 0.0f;
    private static volatile float victimXRot = 0.0f;
    private static volatile boolean victimHasControl = false;

    private VoodooCraftClient() {
    }

    public static boolean isPuppetActive() {
        return puppetMode != PuppetStatePayload.MODE_OFF;
    }

    public static boolean isPuppetCaster() {
        return puppetMode == PuppetStatePayload.MODE_CASTER;
    }

    public static boolean isBeingPossessed() {
        return puppetMode == PuppetStatePayload.MODE_VICTIM;
    }

    public static String getPuppetDisplayName() {
        return puppetDisplayName;
    }

    public static int getPuppetRemainingSeconds() {
        return Math.max(1, (puppetRemainingTicks + 19) / 20);
    }

    public static float getVictimForward() {
        return victimForward;
    }

    public static float getVictimStrafe() {
        return victimStrafe;
    }

    public static boolean isVictimJump() {
        return victimJump;
    }

    public static boolean isVictimSneak() {
        return victimSneak;
    }

    public static void queuePuppetAttack() {
        pendingAttackPulse = true;
    }

    public static void queuePuppetUse() {
        pendingUsePulse = true;
    }

    private static void resetAllPuppetState() {
        puppetMode = PuppetStatePayload.MODE_OFF;
        puppetTargetEntityId = -1;
        puppetDisplayName = "";
        puppetRemainingTicks = 0;
        pendingAttackPulse = false;
        pendingUsePulse = false;
        victimForward = 0.0f;
        victimStrafe = 0.0f;
        victimJump = false;
        victimSneak = false;
        victimHasControl = false;
    }

    public static void handlePuppetState(PuppetStatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload == null || !payload.active()) {
            resetAllPuppetState();
            if (mc != null && mc.player != null && cameraAttachedByVoodoo) {
                mc.setCameraEntity(mc.player);
            }
            cameraAttachedByVoodoo = false;
            return;
        }
        puppetMode = payload.mode();
        puppetTargetEntityId = payload.targetEntityId();
        puppetDisplayName = payload.displayName() == null ? "" : payload.displayName();
        puppetRemainingTicks = Math.max(0, payload.remainingTicks());
        pendingAttackPulse = false;
        pendingUsePulse = false;

        if (payload.isCaster() && mc != null && mc.player != null && mc.level != null) {
            Entity target = mc.level.getEntity(puppetTargetEntityId);
            if (target != null && target.isAlive()) {
                // Start caster look aligned with puppet's current facing so camera doesn't snap awkwardly
                mc.player.setYRot(target.getYRot());
                mc.player.yRotO = target.getYRot();
                mc.player.setXRot(target.getXRot());
                mc.player.xRotO = target.getXRot();
            }
        } else if (payload.isVictim() && mc != null && mc.player != null) {
            victimForward = 0.0f;
            victimStrafe = 0.0f;
            victimJump = false;
            victimSneak = false;
            victimYRot = mc.player.getYRot();
            victimXRot = mc.player.getXRot();
            victimHasControl = true;
        }
    }

    public static void handlePuppetVictimControl(PuppetVictimControlPayload payload) {
        if (payload == null || puppetMode != PuppetStatePayload.MODE_VICTIM) {
            return;
        }
        victimForward = payload.forward();
        victimStrafe = payload.strafe();
        victimJump = payload.jump();
        victimSneak = payload.sneak();
        victimYRot = payload.yRot();
        victimXRot = payload.xRot();
        puppetRemainingTicks = Math.max(0, payload.remainingTicks());
        victimHasControl = true;
    }

    /**
     * Called right before {@code Camera} updates every render frame so caster look rotates at
     * full monitor refresh rate (0ms latency) and victim look stays locked smoothly to the caster.
     */
    public static void syncPuppetCameraPreRender() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            return;
        }
        if (puppetMode == PuppetStatePayload.MODE_CASTER) {
            Entity target = mc.level.getEntity(puppetTargetEntityId);
            if (target != null && target.isAlive()) {
                float yRot = mc.player.getYRot();
                float xRot = mc.player.getXRot();
                applyInstantRotation(target, yRot, xRot);
            }
        } else if (puppetMode == PuppetStatePayload.MODE_VICTIM && victimHasControl) {
            applyInstantRotation(mc.player, victimYRot, victimXRot);
        }
    }

    private static void applyInstantRotation(Entity entity, float yRot, float xRot) {
        entity.setYRot(yRot);
        entity.yRotO = yRot;
        entity.setXRot(xRot);
        entity.xRotO = xRot;
        entity.setYHeadRot(yRot);
        if (entity instanceof LivingEntity living) {
            living.yHeadRot = yRot;
            living.yHeadRotO = yRot;
        }
    }

    public static void onClientTick(Minecraft mc) {
        if (mc == null) {
            return;
        }
        if (puppetMode == PuppetStatePayload.MODE_OFF) {
            if (cameraAttachedByVoodoo) {
                if (mc.player != null) {
                    mc.setCameraEntity(mc.player);
                }
                cameraAttachedByVoodoo = false;
            }
            return;
        }

        if (mc.player == null || mc.level == null) {
            resetAllPuppetState();
            cameraAttachedByVoodoo = false;
            return;
        }

        if (puppetRemainingTicks > 0) {
            puppetRemainingTicks--;
        }

        if (puppetMode == PuppetStatePayload.MODE_VICTIM) {
            if (victimHasControl) {
                applyInstantRotation(mc.player, victimYRot, victimXRot);
            }
            return;
        }

        // MODE_CASTER
        Entity target = mc.level.getEntity(puppetTargetEntityId);
        if (target != null && target.isAlive()) {
            if (mc.getCameraEntity() != target) {
                mc.setCameraEntity(target);
            }
            cameraAttachedByVoodoo = true;
            applyInstantRotation(target, mc.player.getYRot(), mc.player.getXRot());
        }

        float forward = (mc.options.keyUp.isDown() ? 1.0f : 0.0f) - (mc.options.keyDown.isDown() ? 1.0f : 0.0f);
        float strafe = (mc.options.keyLeft.isDown() ? 1.0f : 0.0f) - (mc.options.keyRight.isDown() ? 1.0f : 0.0f);
        boolean jump = mc.options.keyJump.isDown();
        boolean sneak = mc.options.keyShift.isDown();
        boolean attack = pendingAttackPulse || mc.options.keyAttack.isDown();
        boolean use = pendingUsePulse || mc.options.keyUse.isDown();
        boolean releaseEarly = mc.options.keyDrop.isDown();
        pendingAttackPulse = false;
        pendingUsePulse = false;

        float yRot = mc.player.getYRot();
        float xRot = mc.player.getXRot();

        mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);

        ModNetworking.sendPuppetControlToServer(
                new PuppetControlPayload(forward, strafe, jump, sneak, yRot, xRot, attack, use, releaseEarly)
        );
    }

    //? if >=26.1 {
    public static void renderVictimPossessionOverlay(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        int border = 6;
        int edgeColor = 0x66220836;
        g.fill(0, 0, w, border, edgeColor);
        g.fill(0, h - border, w, h, edgeColor);
        g.fill(0, border, border, h - border, edgeColor);
        g.fill(w - border, border, w, h - border, edgeColor);

        Font font = mc.font;
        int sec = getPuppetRemainingSeconds();
        Component title = Component.translatable("message.voodoocraft.ritual.possession.victim_overlay", sec);
        Component sub = puppetDisplayName.isEmpty()
                ? Component.empty()
                : Component.translatable("message.voodoocraft.ritual.possession.victim_controller", puppetDisplayName);

        int titleW = font.width(title);
        int subW = sub.getString().isEmpty() ? 0 : font.width(sub);
        int boxW = Math.max(titleW, subW) + 20;
        int boxH = subW > 0 ? 30 : 18;
        int bx = (w - boxW) / 2;
        int by = h - boxH - 28;

        g.fill(bx, by, bx + boxW, by + boxH, 0xB814081E);
        g.fill(bx, by, bx + boxW, by + 1, 0xFFC84CFF);
        g.fill(bx, by + boxH - 1, bx + boxW, by + boxH, 0xFFC84CFF);
        g.centeredText(font, title, w / 2, by + 5, 0xFFFF5577);
        if (subW > 0) {
            g.centeredText(font, sub, w / 2, by + 17, 0xFFD8B4FF);
        }
    }
    //?} else {
    /*public static void renderVictimPossessionOverlay(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        int border = 6;
        int edgeColor = 0x66220836;
        g.fill(0, 0, w, border, edgeColor);
        g.fill(0, h - border, w, h, edgeColor);
        g.fill(0, border, border, h - border, edgeColor);
        g.fill(w - border, border, w, h - border, edgeColor);

        Font font = mc.font;
        int sec = getPuppetRemainingSeconds();
        Component title = Component.translatable("message.voodoocraft.ritual.possession.victim_overlay", sec);
        Component sub = puppetDisplayName.isEmpty()
                ? Component.empty()
                : Component.translatable("message.voodoocraft.ritual.possession.victim_controller", puppetDisplayName);

        int titleW = font.width(title);
        int subW = sub.getString().isEmpty() ? 0 : font.width(sub);
        int boxW = Math.max(titleW, subW) + 20;
        int boxH = subW > 0 ? 30 : 18;
        int bx = (w - boxW) / 2;
        int by = h - boxH - 28;

        g.fill(bx, by, bx + boxW, by + boxH, 0xB814081E);
        g.fill(bx, by, bx + boxW, by + 1, 0xFFC84CFF);
        g.fill(bx, by + boxH - 1, bx + boxW, by + boxH, 0xFFC84CFF);
        g.drawCenteredString(font, title, w / 2, by + 5, 0xFFFF5577);
        if (subW > 0) {
            g.drawCenteredString(font, sub, w / 2, by + 17, 0xFFD8B4FF);
        }
    }
    *///?}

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
