package com.voodoocraft.mixin;

import com.voodoocraft.engine.VoodooWorldEngine;
//? if >=1.21.11 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.HitResult;
//?} else {
/*import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.jetbrains.annotations.Nullable;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Transfers splash potion effects to the bound targets of nearby dropped Voodoo Dolls on impact.
 */
//? if >=1.21.11 {
@Mixin(ThrownSplashPotion.class)
public abstract class SplashPotionMixin {

    @Inject(method = "onHitAsPotion", at = @At("TAIL"))
    private void voodoocraft$onSplashPotionHit(ServerLevel level, ItemStack potionItem, HitResult hitResult,
                                               CallbackInfo ci) {
        PotionContents contents = potionItem.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (!contents.hasEffects()) {
            return;
        }
        ThrownSplashPotion self = (ThrownSplashPotion) (Object) this;
        VoodooWorldEngine.onSplashPotionImpact(level, self.position(), contents.getAllEffects(), self);
    }
}
//?} else {
/*@Mixin(ThrownPotion.class)
public abstract class SplashPotionMixin {

    @Inject(method = "applySplash", at = @At("TAIL"))
    private void voodoocraft$onApplySplash(Iterable<MobEffectInstance> effects, @Nullable Entity directTarget,
                                           CallbackInfo ci) {
        ThrownPotion self = (ThrownPotion) (Object) this;
        if (self.level() instanceof ServerLevel level) {
            VoodooWorldEngine.onSplashPotionImpact(level, self.position(), effects, self);
        }
    }
}
*///?}
