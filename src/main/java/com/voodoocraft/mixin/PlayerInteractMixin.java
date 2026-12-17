package com.voodoocraft.mixin;

import com.voodoocraft.item.TaglockNeedleItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
//? if >=1.21.11 {
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
//?} else {
/*import net.minecraft.world.entity.boss.EnderDragonPart;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.world.phys.Vec3;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts {@link Player#interactOn} when right-clicking any multi-part {@link EnderDragonPart}
 * hitbox with a {@link TaglockNeedleItem}, forwarding extraction to the parent {@code EnderDragon}.
 */
@Mixin(Player.class)
public abstract class PlayerInteractMixin {

    //? if >=26.1 {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onInteractOn(Entity entityToInteractOn, InteractionHand hand, Vec3 location,
                                          CallbackInfoReturnable<InteractionResult> cir) {
        voodoocraft$handleDragonPartTaglock(entityToInteractOn, hand, cir);
    }
    //?} else {
    /*@Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onInteractOn(Entity entityToInteractOn, InteractionHand hand,
                                          CallbackInfoReturnable<InteractionResult> cir) {
        voodoocraft$handleDragonPartTaglock(entityToInteractOn, hand, cir);
    }
    *///?}

    @Unique
    private void voodoocraft$handleDragonPartTaglock(Entity entityToInteractOn, InteractionHand hand,
                                                     CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        if (self.isSpectator() || !(entityToInteractOn instanceof EnderDragonPart dragonPart)) {
            return;
        }
        ItemStack held = self.getItemInHand(hand);
        if (held.getItem() instanceof TaglockNeedleItem needle && dragonPart.parentMob != null) {
            InteractionResult result = needle.extractFromEntity(held, self, dragonPart.parentMob, hand, dragonPart.position());
            cir.setReturnValue(result);
        }
    }
}
