package com.voodoocraft.mixin.client;

import com.voodoocraft.client.VoodooCraftClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks the end of each client tick to drive active Puppet Possession camera attachment
 * and C2S control input streaming.
 */
@Mixin(Minecraft.class)
public class MinecraftClientTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void voodoocraft$onClientTick(CallbackInfo ci) {
        VoodooCraftClient.onClientTick((Minecraft) (Object) this);
    }
}
