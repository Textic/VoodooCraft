package com.voodoocraft.client;

import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetHotbarPayload;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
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
    private static boolean pendingOpenInventory = false;
    private static int savedCasterHotbarSlot = -1;
    private static boolean initializedVictimSlot = false;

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

    public static boolean isControllingPlayer() {
        if (puppetMode != PuppetStatePayload.MODE_CASTER) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return false;
        }
        return mc.level.getEntity(puppetTargetEntityId) instanceof Player;
    }

    public static boolean isControllingMob() {
        return puppetMode == PuppetStatePayload.MODE_CASTER && !isControllingPlayer();
    }

    public static boolean shouldBlockHotbarInput() {
        return isBeingPossessed() || isControllingMob();
    }

    public static Entity getPuppetTargetEntity() {
        if (puppetMode != PuppetStatePayload.MODE_CASTER || puppetTargetEntityId < 0) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        return (mc != null && mc.level != null) ? mc.level.getEntity(puppetTargetEntityId) : null;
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

    public static void queueOpenVictimInventory() {
        pendingOpenInventory = true;
    }

    public static boolean hasOpenScreen(Minecraft mc) {
        if (mc == null) {
            return false;
        }
        //? if >=26.2 {
        return mc.gui != null && mc.gui.screen() != null;
        //?} else {
        /*return mc.screen != null;
        *///?}
    }

    private static int getSelectedHotbarSlot(Player player) {
        //? if >=1.21.11 {
        return player.getInventory().getSelectedSlot();
        //?} else {
        /*return player.getInventory().selected;
        *///?}
    }

    private static void setSelectedHotbarSlot(Player player, int slot) {
        int clamped = Math.max(0, Math.min(8, slot));
        //? if >=1.21.11 {
        player.getInventory().setSelectedSlot(clamped);
        //?} else {
        /*player.getInventory().selected = clamped;
        *///?}
    }

    private static void resetAllPuppetState() {
        puppetMode = PuppetStatePayload.MODE_OFF;
        puppetTargetEntityId = -1;
        puppetDisplayName = "";
        puppetRemainingTicks = 0;
        pendingAttackPulse = false;
        pendingUsePulse = false;
        pendingOpenInventory = false;
        initializedVictimSlot = false;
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
            if (mc != null && mc.player != null) {
                if (cameraAttachedByVoodoo) {
                    mc.setCameraEntity(mc.player);
                }
                if (savedCasterHotbarSlot >= 0) {
                    setSelectedHotbarSlot(mc.player, savedCasterHotbarSlot);
                    savedCasterHotbarSlot = -1;
                }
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
        pendingOpenInventory = false;
        initializedVictimSlot = false;

        if (payload.isCaster() && mc != null && mc.player != null && mc.level != null) {
            savedCasterHotbarSlot = getSelectedHotbarSlot(mc.player);
            Entity target = mc.level.getEntity(puppetTargetEntityId);
            if (target != null && target.isAlive()) {
                // Start caster look aligned with puppet's current facing (EnderDragon's yRot is reversed by 180 deg)
                float initialYaw = target instanceof EnderDragon
                        ? Mth.wrapDegrees(target.getYRot() + 180.0f)
                        : target.getYRot();
                mc.player.setYRot(initialYaw);
                mc.player.yRotO = initialYaw;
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

    public static void handlePuppetHotbar(PuppetHotbarPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload == null || mc == null || mc.level == null || puppetMode != PuppetStatePayload.MODE_CASTER) {
            return;
        }
        Entity target = mc.level.getEntity(payload.targetEntityId());
        if (!(target instanceof Player remoteVictim)) {
            return;
        }
        int limit = Math.min(9, payload.hotbarItems().size());
        for (int i = 0; i < limit; i++) {
            remoteVictim.getInventory().setItem(i, payload.hotbarItems().get(i).copy());
        }
        remoteVictim.setItemSlot(EquipmentSlot.OFFHAND, payload.offhandItem().copy());
        int slot = Math.max(0, Math.min(8, payload.selectedSlot()));
        setSelectedHotbarSlot(remoteVictim, slot);
        if (!initializedVictimSlot && mc.player != null) {
            initializedVictimSlot = true;
            setSelectedHotbarSlot(mc.player, slot);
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

    public static void syncPuppetCameraPostRender() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null || puppetMode != PuppetStatePayload.MODE_CASTER) {
            return;
        }
        Entity target = mc.level.getEntity(puppetTargetEntityId);
        if (target instanceof EnderDragon dragon && dragon.isAlive()) {
            // Restore EnderDragon's 180-degree reversed model yaw right after Camera reads forward look
            float dragonYaw = Mth.wrapDegrees(mc.player.getYRot() + 180.0f);
            applyInstantRotation(dragon, dragonYaw, mc.player.getXRot());
            dragon.yBodyRot = dragonYaw;
            dragon.yBodyRotO = dragonYaw;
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
        byte selectedSlot = -1;
        if (target != null && target.isAlive()) {
            if (mc.getCameraEntity() != target) {
                mc.setCameraEntity(target);
            }
            cameraAttachedByVoodoo = true;
            float tickYaw = target instanceof EnderDragon
                    ? Mth.wrapDegrees(mc.player.getYRot() + 180.0f)
                    : mc.player.getYRot();
            applyInstantRotation(target, tickYaw, mc.player.getXRot());
            if (target instanceof EnderDragon dragon) {
                dragon.yBodyRot = tickYaw;
                dragon.yBodyRotO = tickYaw;
            }
            if (target instanceof Player remoteVictim && initializedVictimSlot) {
                int slot = getSelectedHotbarSlot(mc.player);
                setSelectedHotbarSlot(remoteVictim, slot);
                selectedSlot = (byte) slot;
            } else if (!(target instanceof Player) && savedCasterHotbarSlot >= 0
                    && getSelectedHotbarSlot(mc.player) != savedCasterHotbarSlot) {
                // Keep the caster's own hotbar slot locked while piloting a non-player mob
                setSelectedHotbarSlot(mc.player, savedCasterHotbarSlot);
            }
        }

        boolean screenOpen = hasOpenScreen(mc);
        float forward = screenOpen ? 0.0f
                : ((mc.options.keyUp.isDown() ? 1.0f : 0.0f) - (mc.options.keyDown.isDown() ? 1.0f : 0.0f));
        float strafe = screenOpen ? 0.0f
                : ((mc.options.keyLeft.isDown() ? 1.0f : 0.0f) - (mc.options.keyRight.isDown() ? 1.0f : 0.0f));
        boolean jump = !screenOpen && mc.options.keyJump.isDown();
        boolean sneak = !screenOpen && mc.options.keyShift.isDown();
        boolean attack = !screenOpen && pendingAttackPulse;
        boolean attackHeld = !screenOpen && (pendingAttackPulse || mc.options.keyAttack.isDown());
        boolean use = !screenOpen && (pendingUsePulse || mc.options.keyUse.isDown());
        boolean releaseEarly = !screenOpen && mc.options.keyDrop.isDown();
        boolean openInventory = !screenOpen && pendingOpenInventory;
        pendingAttackPulse = false;
        pendingUsePulse = false;
        pendingOpenInventory = false;

        float yRot = mc.player.getYRot();
        float xRot = mc.player.getXRot();

        mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);

        ModNetworking.sendPuppetControlToServer(
                new PuppetControlPayload(
                        forward, strafe, jump, sneak, yRot, xRot,
                        attack, attackHeld, use, releaseEarly, selectedSlot, openInventory
                )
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
