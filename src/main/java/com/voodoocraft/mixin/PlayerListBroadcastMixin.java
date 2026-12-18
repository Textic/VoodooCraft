package com.voodoocraft.mixin;

import com.voodoocraft.ritual.PossessionManager;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Relays distance-filtered server sound and level-event packets around a possessed entity directly
 * to its possessing caster so the caster hears the world from their puppet's location even when
 * far away from their own player body.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListBroadcastMixin {

    @Inject(method = "broadcast", at = @At("TAIL"))
    private void voodoocraft$relayPuppetAudioBroadcast(
            @Nullable Player except,
            double x,
            double y,
            double z,
            double radius,
            ResourceKey<Level> dimension,
            Packet<?> packet,
            CallbackInfo ci
    ) {
        PossessionManager.forwardBroadcastToCasters(
                ((PlayerList) (Object) this).getServer(),
                except,
                x,
                y,
                z,
                radius,
                dimension,
                packet
        );
    }
}
