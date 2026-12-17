package com.voodoocraft.mixin;

import com.voodoocraft.engine.VoodooItemEntityAccess;
import com.voodoocraft.engine.VoodooWorldEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Hooks dropped {@link ItemEntity} lifecycle for bound Voodoo Dolls:
 * grants fire immunity, intercepts damage and void-deletion, tracks per-entity sympathy state,
 * and ticks environmental hazards via {@link VoodooWorldEngine}.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin extends Entity implements VoodooItemEntityAccess {
    @Unique
    @Nullable
    private UUID voodoocraft$ownerUuid;

    @Unique
    private boolean voodoocraft$gentleDrop;

    @Unique
    private boolean voodoocraft$processedThrow;

    @Unique
    private boolean voodoocraft$inVoidCurse;

    @Unique
    private int voodoocraft$voidCurseTicks;

    @Unique
    private int voodoocraft$hazardTickCooldown;

    @Unique
    private int voodoocraft$pushCooldown;

    @Unique
    @Nullable
    private Vec3 voodoocraft$lastVelocity;

    @Unique
    private int voodoocraft$ticksAliveInWorld;

    @Unique
    private boolean voodoocraft$airborne;

    @Unique
    private double voodoocraft$airPeakY = Double.NEGATIVE_INFINITY;

    @Unique
    private int voodoocraft$portalCurseCooldown;

    protected ItemEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$boundDollFireImmune(CallbackInfoReturnable<Boolean> cir) {
        if (VoodooWorldEngine.isBoundDoll(this.getItem())) {
            cir.setReturnValue(true);
        }
    }

    //? if >=1.21.11 {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onHurtServer(ServerLevel level, DamageSource source, float amount,
                                          CallbackInfoReturnable<Boolean> cir) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (VoodooWorldEngine.onDollHurt(self, level, source, amount)) {
            cir.setReturnValue(false);
        }
    }
    //?} else {
    /*@Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onHurt(DamageSource source, float amount,
                                    CallbackInfoReturnable<Boolean> cir) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (self.level() instanceof ServerLevel level
                && VoodooWorldEngine.onDollHurt(self, level, source, amount)) {
            cir.setReturnValue(false);
        }
    }
    *///?}

    @Override
    protected void onBelowWorld() {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!VoodooWorldEngine.handleBelowWorld(self)) {
            super.onBelowWorld();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void voodoocraft$onTickHead(CallbackInfo ci) {
        VoodooWorldEngine.preTickDollEntity((ItemEntity) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$onTickTail(CallbackInfo ci) {
        VoodooWorldEngine.tickDollEntity((ItemEntity) (Object) this);
    }

    @Override
    @Nullable
    public UUID voodoocraft$getOwnerUuid() {
        return this.voodoocraft$ownerUuid;
    }

    @Override
    public void voodoocraft$setOwnerUuid(@Nullable UUID ownerUuid) {
        this.voodoocraft$ownerUuid = ownerUuid;
    }

    @Override
    public boolean voodoocraft$isGentleDrop() {
        return this.voodoocraft$gentleDrop;
    }

    @Override
    public void voodoocraft$setGentleDrop(boolean gentleDrop) {
        this.voodoocraft$gentleDrop = gentleDrop;
    }

    @Override
    public boolean voodoocraft$hasProcessedThrow() {
        return this.voodoocraft$processedThrow;
    }

    @Override
    public void voodoocraft$setProcessedThrow(boolean processed) {
        this.voodoocraft$processedThrow = processed;
    }

    @Override
    public boolean voodoocraft$isInVoidCurse() {
        return this.voodoocraft$inVoidCurse;
    }

    @Override
    public void voodoocraft$setInVoidCurse(boolean inVoidCurse) {
        this.voodoocraft$inVoidCurse = inVoidCurse;
    }

    @Override
    public int voodoocraft$getVoidCurseTicks() {
        return this.voodoocraft$voidCurseTicks;
    }

    @Override
    public void voodoocraft$setVoidCurseTicks(int ticks) {
        this.voodoocraft$voidCurseTicks = ticks;
    }

    @Override
    public int voodoocraft$getHazardTickCooldown() {
        return this.voodoocraft$hazardTickCooldown;
    }

    @Override
    public void voodoocraft$setHazardTickCooldown(int ticks) {
        this.voodoocraft$hazardTickCooldown = ticks;
    }

    @Override
    public int voodoocraft$getPushCooldown() {
        return this.voodoocraft$pushCooldown;
    }

    @Override
    public void voodoocraft$setPushCooldown(int ticks) {
        this.voodoocraft$pushCooldown = ticks;
    }

    @Override
    @Nullable
    public Vec3 voodoocraft$getLastVelocity() {
        return this.voodoocraft$lastVelocity;
    }

    @Override
    public void voodoocraft$setLastVelocity(@Nullable Vec3 velocity) {
        this.voodoocraft$lastVelocity = velocity;
    }

    @Override
    public int voodoocraft$getTicksAliveInWorld() {
        return this.voodoocraft$ticksAliveInWorld;
    }

    @Override
    public void voodoocraft$setTicksAliveInWorld(int ticks) {
        this.voodoocraft$ticksAliveInWorld = ticks;
    }

    @Override
    public boolean voodoocraft$isAirborne() {
        return this.voodoocraft$airborne;
    }

    @Override
    public void voodoocraft$setAirborne(boolean airborne) {
        this.voodoocraft$airborne = airborne;
    }

    @Override
    public double voodoocraft$getAirPeakY() {
        return this.voodoocraft$airPeakY;
    }

    @Override
    public void voodoocraft$setAirPeakY(double peakY) {
        this.voodoocraft$airPeakY = peakY;
    }

    @Override
    public int voodoocraft$getPortalCurseCooldown() {
        return this.voodoocraft$portalCurseCooldown;
    }

    @Override
    public void voodoocraft$setPortalCurseCooldown(int ticks) {
        this.voodoocraft$portalCurseCooldown = ticks;
    }
}
