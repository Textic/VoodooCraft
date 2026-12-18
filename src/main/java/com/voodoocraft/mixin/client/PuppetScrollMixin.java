package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks mouse-wheel hotbar scrolling while possessing a non-player mob (or while being possessed
 * as a victim) when no menu screen is open, while still allowing scrolling when piloting another
 * player's hotbar.
 */
@Mixin(MouseHandler.class)
public abstract class PuppetScrollMixin {

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void voodoocraft$blockHotbarScrollDuringMobPossession(
            long windowPointer,
            double xOffset,
            double yOffset,
            CallbackInfo ci
    ) {
        if (VoodooCraftClient.shouldBlockHotbarInput() && !VoodooCraftClient.hasOpenScreen(Minecraft.getInstance())) {
            ci.cancel();
        }
    }
}
