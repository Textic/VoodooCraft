package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.player.KeyboardInput;
//? if >=1.21.11 {
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Overrides local movement inputs during Puppet Possession:
 * <ul>
 *     <li>Caster mode: zeroes out the caster's body movement so they remain anchored at the Altar.</li>
 *     <li>Victim mode: feeds the caster's live WASD/Jump/Sneak directly into the victim's own client
 *         movement input so physics run natively with zero rubberbanding.</li>
 * </ul>
 */
@Mixin(KeyboardInput.class)
public abstract class PuppetKeyboardInputMixin
//? if >=1.21.11 {
        extends net.minecraft.client.player.ClientInput {
//?} else {
/*        extends net.minecraft.client.player.Input {
*///?}

    //? if >=1.21.11 {
    @Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$overridePossessionInput(CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetCaster()) {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
        } else if (VoodooCraftClient.isBeingPossessed()) {
            float forward = VoodooCraftClient.getVictimForward();
            float strafe = VoodooCraftClient.getVictimStrafe();
            boolean jump = VoodooCraftClient.isVictimJump();
            boolean sneak = VoodooCraftClient.isVictimSneak();
            this.keyPresses = new Input(
                    forward > 0.1f,
                    forward < -0.1f,
                    strafe > 0.1f,
                    strafe < -0.1f,
                    jump,
                    sneak,
                    false
            );
            float scale = sneak ? 0.3f : 1.0f;
            Vec2 vec = new Vec2(strafe * scale, forward * scale);
            float len = vec.length();
            this.moveVector = len > 1.0f ? vec.scale(1.0f / len) : vec;
        }
    }
    //?} else {
    /*@Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$overridePossessionInput(boolean isSneaking, float sneakSlowDownFactor, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetCaster()) {
            this.up = false;
            this.down = false;
            this.left = false;
            this.right = false;
            this.forwardImpulse = 0.0f;
            this.leftImpulse = 0.0f;
            this.jumping = false;
            this.shiftKeyDown = false;
        } else if (VoodooCraftClient.isBeingPossessed()) {
            float forward = VoodooCraftClient.getVictimForward();
            float strafe = VoodooCraftClient.getVictimStrafe();
            boolean jump = VoodooCraftClient.isVictimJump();
            boolean sneak = VoodooCraftClient.isVictimSneak();
            this.up = forward > 0.1f;
            this.down = forward < -0.1f;
            this.left = strafe > 0.1f;
            this.right = strafe < -0.1f;
            this.jumping = jump;
            this.shiftKeyDown = sneak;
            float scale = sneak ? sneakSlowDownFactor : 1.0f;
            this.forwardImpulse = forward * scale;
            this.leftImpulse = strafe * scale;
        }
    }
    *///?}
}
