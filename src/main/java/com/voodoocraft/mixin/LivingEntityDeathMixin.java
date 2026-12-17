package com.voodoocraft.mixin;

import com.voodoocraft.engine.VoodooWorldEngine;
import com.voodoocraft.ritual.PossessionManager;
import com.voodoocraft.ritual.SoulLinkManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Notifies {@link VoodooWorldEngine} whenever any living entity dies on the server so dolls
 * configured with {@code unbindOnTargetDeath} (e.g. Tier III Abyssal) automatically unbind
 * regardless of how or where the target perished.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathMixin {

    @Inject(method = "die", at = @At("TAIL"))
    private void voodoocraft$onLivingDie(DamageSource damageSource, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            VoodooWorldEngine.onLivingEntityDeath(serverLevel, self);
            SoulLinkManager.onLivingEntityDeath(serverLevel, self);
            PossessionManager.onEntityDeath(self);
        }
    }
}
