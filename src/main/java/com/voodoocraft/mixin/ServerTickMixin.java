package com.voodoocraft.mixin;

import com.voodoocraft.ritual.OccultRitualEngine;
import com.voodoocraft.ritual.PossessionManager;
import com.voodoocraft.ritual.SoulLinkManager;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * Hooks the end of every server tick to drive active Soul Links, Puppet Possession trances,
 * and pending Occult Summoning countdowns.
 */
@Mixin(MinecraftServer.class)
public abstract class ServerTickMixin {

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void voodoocraft$onServerTickTail(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        MinecraftServer self = (MinecraftServer) (Object) this;
        SoulLinkManager.tickServer(self);
        PossessionManager.tickServer(self);
        OccultRitualEngine.tickServer(self);
    }
}
