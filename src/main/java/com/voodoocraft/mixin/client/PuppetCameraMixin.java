package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Camera;
//? if >=26.1 {
import net.minecraft.client.DeltaTracker;
//?} else if >=1.21.11 {
/*import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
*///?} else {
/*import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Synchronizes the local puppet's camera rotation right before {@link Camera} computes the view
 * transform every render frame, eliminating mouse-look delay during Puppet Possession.
 */
@Mixin(Camera.class)
public abstract class PuppetCameraMixin {

    //? if >=26.1 {
    @Inject(method = "update", at = @At("HEAD"))
    private void voodoocraft$preCameraUpdate(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPreRender();
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void voodoocraft$postCameraUpdate(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPostRender();
        }
    }
    //?} else if >=1.21.11 {
    /*@Inject(method = "setup", at = @At("HEAD"))
    private void voodoocraft$preCameraSetup(Level level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                            float partialTick, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPreRender();
        }
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void voodoocraft$postCameraSetup(Level level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                             float partialTick, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPostRender();
        }
    }
    *///?} else {
    /*@Inject(method = "setup", at = @At("HEAD"))
    private void voodoocraft$preCameraSetup(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                            float partialTick, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPreRender();
        }
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void voodoocraft$postCameraSetup(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                             float partialTick, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetActive()) {
            VoodooCraftClient.syncPuppetCameraPostRender();
        }
    }
    *///?}
}
