package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
//? if >=26.4 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
//?} else if >=26.2 {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
*///?} else if >=26.1 {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the entire vanilla HUD (hotbar, hearts, crosshair, chat, effects) while the local player
 * is being possessed, displaying only the dark occult vignette and remaining possession timer.
 */
//? if >=26.2 {
@Mixin(Hud.class)
//?} else {
/*@Mixin(Gui.class)
*///?}
public abstract class PuppetHudMixin {

    //? if >=26.4 {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideHudWhilePossessed(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (VoodooCraftClient.isBeingPossessed()) {
            VoodooCraftClient.renderVictimPossessionOverlay(g);
            ci.cancel();
        }
    }
    //?} else if >=26.1 {
    /*@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideHudWhilePossessed(GuiGraphicsExtractor g, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (VoodooCraftClient.isBeingPossessed()) {
            VoodooCraftClient.renderVictimPossessionOverlay(g);
            ci.cancel();
        }
    }
    *///?} else {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideHudWhilePossessed(GuiGraphics g, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (VoodooCraftClient.isBeingPossessed()) {
            VoodooCraftClient.renderVictimPossessionOverlay(g);
            ci.cancel();
        }
    }
    *///?}
}
