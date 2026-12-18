package com.voodoocraft.mixin;

import com.voodoocraft.ritual.PossessionManager;
//? if >=1.21.11 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Suppresses the Ender Dragon's autonomous phase steering and target-chasing inside
 * {@link EnderDragon#aiStep()} while the dragon is controlled via Puppet Possession,
 * while preserving wing flapping, flight history, and all multi-part sub-entity updates.
 */
@Mixin(EnderDragon.class)
public abstract class EnderDragonAiMixin {

    //? if >=1.21.11 {
    @Redirect(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/boss/enderdragon/phases/DragonPhaseInstance;doServerTick(Lnet/minecraft/server/level/ServerLevel;)V"
            )
    )
    private void voodoocraft$suppressDragonPhaseTick(DragonPhaseInstance phase, ServerLevel level) {
        if (!PossessionManager.isPossessedEntity((EnderDragon) (Object) this)) {
            phase.doServerTick(level);
        }
    }
    //?} else {
    /*@Redirect(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/boss/enderdragon/phases/DragonPhaseInstance;doServerTick()V"
            )
    )
    private void voodoocraft$suppressDragonPhaseTick(DragonPhaseInstance phase) {
        if (!PossessionManager.isPossessedEntity((EnderDragon) (Object) this)) {
            phase.doServerTick();
        }
    }
    *///?}

    @Redirect(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/boss/enderdragon/phases/DragonPhaseInstance;getFlyTargetLocation()Lnet/minecraft/world/phys/Vec3;"
            )
    )
    @Nullable
    private Vec3 voodoocraft$suppressDragonFlyTarget(DragonPhaseInstance phase) {
        if (PossessionManager.isPossessedEntity((EnderDragon) (Object) this)) {
            return null;
        }
        return phase.getFlyTargetLocation();
    }
}
