package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks the client tick and left/right click handlers to drive Puppet Possession cleanly:
 * prevents the caster's body from swinging/breaking blocks at the Altar while routing clicks
 * into puppet attacks & mob abilities, and blocks a possessed victim from manually clicking.
 */
@Mixin(Minecraft.class)
public class MinecraftClientTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$onClientTick(CallbackInfo ci) {
        VoodooCraftClient.onClientTick((Minecraft) (Object) this);
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (VoodooCraftClient.isPuppetCaster()) {
            VoodooCraftClient.queuePuppetAttack();
            cir.setReturnValue(false);
        } else if (VoodooCraftClient.isBeingPossessed()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onStartUseItem(CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetCaster()) {
            VoodooCraftClient.queuePuppetUse();
            ci.cancel();
        } else if (VoodooCraftClient.isBeingPossessed()) {
            ci.cancel();
        }
    }
}
