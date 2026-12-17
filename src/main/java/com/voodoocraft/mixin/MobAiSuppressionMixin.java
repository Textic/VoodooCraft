package com.voodoocraft.mixin;

import com.voodoocraft.ritual.PossessionManager;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses autonomous mob AI (goals, targeting, look-at-player, wandering, and melee attacks)
 * while the mob is being controlled via Puppet Possession, while keeping full physics, gravity,
 * knockback, and animations intact.
 */
@Mixin(Mob.class)
public abstract class MobAiSuppressionMixin {

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$suppressAiWhilePossessed(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (PossessionManager.isPossessedEntity(self)) {
            if (self.getTarget() != null) {
                self.setTarget(null);
            }
            self.getNavigation().stop();
            ci.cancel();
        }
    }
}
