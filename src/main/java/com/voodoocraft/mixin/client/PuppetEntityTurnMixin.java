package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents a possessed victim player's own mouse movement from fighting the caster's camera angle.
 */
@Mixin(Entity.class)
public abstract class PuppetEntityTurnMixin {

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$lockVictimMouseTurn(double yRotDelta, double xRotDelta, CallbackInfo ci) {
        if (!VoodooCraftClient.isBeingPossessed()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && (Object) this == mc.player) {
            ci.cancel();
        }
    }
}
