package com.voodoocraft.engine;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Duck interface implemented by {@code ItemEntityMixin} to track per-entity sympathetic voodoo state
 * for dropped {@code VoodooDollItem} stacks.
 */
public interface VoodooItemEntityAccess {
    @Nullable
    UUID voodoocraft$getOwnerUuid();

    void voodoocraft$setOwnerUuid(@Nullable UUID ownerUuid);

    boolean voodoocraft$isGentleDrop();

    void voodoocraft$setGentleDrop(boolean gentleDrop);

    boolean voodoocraft$hasProcessedThrow();

    void voodoocraft$setProcessedThrow(boolean processed);

    boolean voodoocraft$isInVoidCurse();

    void voodoocraft$setInVoidCurse(boolean inVoidCurse);

    int voodoocraft$getVoidCurseTicks();

    void voodoocraft$setVoidCurseTicks(int ticks);

    int voodoocraft$getHazardTickCooldown();

    void voodoocraft$setHazardTickCooldown(int ticks);

    int voodoocraft$getPushCooldown();

    void voodoocraft$setPushCooldown(int ticks);

    @Nullable
    Vec3 voodoocraft$getLastVelocity();

    void voodoocraft$setLastVelocity(@Nullable Vec3 velocity);

    int voodoocraft$getTicksAliveInWorld();

    void voodoocraft$setTicksAliveInWorld(int ticks);

    boolean voodoocraft$isAirborne();

    void voodoocraft$setAirborne(boolean airborne);

    double voodoocraft$getAirPeakY();

    void voodoocraft$setAirPeakY(double peakY);

    int voodoocraft$getPortalCurseCooldown();

    void voodoocraft$setPortalCurseCooldown(int ticks);
}
