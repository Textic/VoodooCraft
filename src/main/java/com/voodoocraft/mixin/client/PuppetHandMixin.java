package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
//?} else if >=26.1 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
*///?} else if >=1.21.11 {
/*import org.joml.Matrix4f;
*///?} else {
/*import net.minecraft.client.Camera;
import org.joml.Matrix4f;
*///?}
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the caster's own first-person hand and held items while looking through a possessed
 * mob or player so the caster never sees their own items floating in front of the puppet's eyes.
 */
@Mixin(GameRenderer.class)
public abstract class PuppetHandMixin {

    //? if >=26.3 {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideCasterHandDuringPossession(
            CameraRenderState cameraRenderState,
            PlayerRenderState playerRenderState,
            GpuTextureView gpuTextureView,
            CallbackInfo ci
    ) {
        if (VoodooCraftClient.isPuppetCaster()) {
            ci.cancel();
        }
    }
    //?} else if >=26.1 {
    /*@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideCasterHandDuringPossession(
            CameraRenderState cameraRenderState,
            float partialTick,
            Matrix4fc matrix,
            CallbackInfo ci
    ) {
        if (VoodooCraftClient.isPuppetCaster()) {
            ci.cancel();
        }
    }
    *///?} else if >=1.21.11 {
    /*@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideCasterHandDuringPossession(
            float partialTick,
            boolean sleeping,
            Matrix4f matrix,
            CallbackInfo ci
    ) {
        if (VoodooCraftClient.isPuppetCaster()) {
            ci.cancel();
        }
    }
    *///?} else {
    /*@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$hideCasterHandDuringPossession(
            Camera camera,
            float partialTick,
            Matrix4f matrix,
            CallbackInfo ci
    ) {
        if (VoodooCraftClient.isPuppetCaster()) {
            ci.cancel();
        }
    }
    *///?}
}
