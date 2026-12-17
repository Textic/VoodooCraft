package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks the client tick, keybinds, and left/right click handlers to drive Puppet Possession cleanly:
 * prevents the caster's body from swinging or mining blocks at the Altar while routing clicks,
 * held-mining, hotbar scrolling, and inventory ('E') into the controlled puppet, and locks out
 * a possessed victim from opening menus or interacting manually.
 */
@Mixin(Minecraft.class)
public class MinecraftClientTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$onClientTick(CallbackInfo ci) {
        VoodooCraftClient.onClientTick((Minecraft) (Object) this);
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void voodoocraft$onHandleKeybinds(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (VoodooCraftClient.isBeingPossessed()) {
            while (mc.options.keyInventory.consumeClick()) {
                // Swallow victim inventory open while possessed
            }
            while (mc.options.keyDrop.consumeClick()) {
                // Swallow victim item drops while possessed
            }
            while (mc.options.keySwapOffhand.consumeClick()) {
                // Swallow victim offhand swaps while possessed
            }
        } else if (VoodooCraftClient.isPuppetCaster()) {
            if (!VoodooCraftClient.hasOpenScreen(mc)) {
                boolean pressedInventory = false;
                while (mc.options.keyInventory.consumeClick()) {
                    pressedInventory = true;
                }
                if (pressedInventory) {
                    VoodooCraftClient.queueOpenVictimInventory();
                }
            }
            while (mc.options.keySwapOffhand.consumeClick()) {
                // Prevent swapping the caster's own offhand at the Altar
            }
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (VoodooCraftClient.isPuppetCaster()) {
            VoodooCraftClient.queuePuppetAttack();
            cir.setReturnValue(false);
        } else if (VoodooCraftClient.isBeingPossessed()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onContinueAttack(boolean leftClick, CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetCaster() || VoodooCraftClient.isBeingPossessed()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$onStartUseItem(CallbackInfo ci) {
        if (VoodooCraftClient.isPuppetCaster()) {
            VoodooCraftClient.queuePuppetUse();
            ci.cancel();
        } else if (VoodooCraftClient.isBeingPossessed()) {
            ci.cancel();
        }
    }
}
