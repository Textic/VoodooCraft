package com.voodoocraft.mixin;

import com.voodoocraft.ritual.PossessionManager;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents a possessed Wither from autonomously chasing remembered targets stored in
 * {@code DATA_TARGET_A/B/C} or forcibly overwriting its yaw from velocity inside
 * {@link WitherBoss#aiStep()}.
 */
@Mixin(WitherBoss.class)
public abstract class WitherBossAiMixin {

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void voodoocraft$clearWitherTargetsWhilePossessed(CallbackInfo ci) {
        WitherBoss self = (WitherBoss) (Object) this;
        if (!self.level().isClientSide() && PossessionManager.isPossessedEntity(self)) {
            if (self.getAlternativeTarget(0) != 0) {
                self.setAlternativeTarget(0, 0);
            }
            if (self.getAlternativeTarget(1) != 0) {
                self.setAlternativeTarget(1, 0);
            }
            if (self.getAlternativeTarget(2) != 0) {
                self.setAlternativeTarget(2, 0);
            }
        }
    }

    @Redirect(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/boss/wither/WitherBoss;setYRot(F)V"
            )
    )
    private void voodoocraft$keepCasterYawOnWither(WitherBoss instance, float yRot) {
        if (!PossessionManager.isPossessedEntity(instance)) {
            instance.setYRot(yRot);
        }
    }
}
