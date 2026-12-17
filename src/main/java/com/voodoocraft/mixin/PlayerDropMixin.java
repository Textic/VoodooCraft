package com.voodoocraft.mixin;

import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.engine.VoodooItemEntityAccess;
import com.voodoocraft.engine.VoodooWorldEngine;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.ritual.PossessionManager;
import com.voodoocraft.ritual.SoulLinkManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records the dropping player's UUID and sneak state (gentle drop vs throw) onto dropped
 * {@link VoodooDollItem} entities, and ensures {@link BoundTarget#ownerUuid()} is stamped.
 */
@Mixin(ServerPlayer.class)
public abstract class PlayerDropMixin {

    //? if >=26.3 {
    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void voodoocraft$cancelDropWhilePossessing(ItemStack stack, boolean includeThrowerName, Prediction prediction,
                                                       CallbackInfoReturnable<ItemEntity> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (PossessionManager.isCaster(self.getUUID())) {
            if (self.containerMenu != self.inventoryMenu) {
                cir.setReturnValue(PossessionManager.dropItemAtVictim(self, stack));
            } else {
                cir.setReturnValue(null);
            }
        } else if (PossessionManager.isVictim(self.getUUID())) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("RETURN")
    )
    private void voodoocraft$onDrop(ItemStack stack, boolean includeThrowerName, Prediction prediction,
                                    CallbackInfoReturnable<ItemEntity> cir) {
        voodoocraft$stampDroppedDoll(cir.getReturnValue());
    }
    //?} else {
    /*@Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void voodoocraft$cancelDropWhilePossessing(ItemStack stack, boolean dropAround, boolean includeThrowerName,
                                                       CallbackInfoReturnable<ItemEntity> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (PossessionManager.isCaster(self.getUUID())) {
            if (self.containerMenu != self.inventoryMenu) {
                cir.setReturnValue(PossessionManager.dropItemAtVictim(self, stack));
            } else {
                cir.setReturnValue(null);
            }
        } else if (PossessionManager.isVictim(self.getUUID())) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("RETURN")
    )
    private void voodoocraft$onDrop(ItemStack stack, boolean dropAround, boolean includeThrowerName,
                                    CallbackInfoReturnable<ItemEntity> cir) {
        voodoocraft$stampDroppedDoll(cir.getReturnValue());
    }
    *///?}

    @Unique
    private void voodoocraft$stampDroppedDoll(@Nullable ItemEntity dropped) {
        if (dropped == null) {
            return;
        }
        ItemStack droppedStack = dropped.getItem();
        if (!(droppedStack.getItem() instanceof VoodooDollItem)) {
            return;
        }

        ServerPlayer self = (ServerPlayer) (Object) this;
        VoodooItemEntityAccess access = (VoodooItemEntityAccess) dropped;
        access.voodoocraft$setOwnerUuid(self.getUUID());
        access.voodoocraft$setGentleDrop(self.isShiftKeyDown());

        BoundTarget bound = VoodooDollItem.getBoundTarget(droppedStack);
        if (bound != null && bound.ownerUuid().isEmpty()) {
            VoodooDollItem.setBoundTarget(droppedStack, bound.withOwner(self.getUUID()));
            dropped.setItem(droppedStack);
        }
        VoodooWorldEngine.onDollDropped(self, dropped, self.isShiftKeyDown());
    }

    /**
     * {@code ServerPlayer#die(DamageSource)} overrides {@code LivingEntity#die} without calling
     * {@code super.die}, so we also notify {@link VoodooWorldEngine} directly on player death.
     */
    @Inject(method = "die", at = @At("TAIL"))
    private void voodoocraft$onPlayerDie(DamageSource damageSource, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            VoodooWorldEngine.onLivingEntityDeath(serverLevel, self);
            SoulLinkManager.onLivingEntityDeath(serverLevel, self);
            PossessionManager.onEntityDeath(self);
        }
    }
}
