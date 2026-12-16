package com.voodoocraft.network;

import net.minecraft.server.level.ServerPlayer;
//? if fabric {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
*///?}

public final class ModNetworking {
    private static volatile Runnable clientWardActivationHandler = () -> {
    };

    private ModNetworking() {
    }

    public static void setClientWardActivationHandler(Runnable handler) {
        clientWardActivationHandler = handler != null ? handler : () -> {
        };
    }

    public static void handleClientWardActivation() {
        clientWardActivationHandler.run();
    }

    public static void sendWardActivation(ServerPlayer player) {
        if (player == null) {
            return;
        }
        //? if fabric {
        if (ServerPlayNetworking.canSend(player, WardActivationPayload.TYPE)) {
            ServerPlayNetworking.send(player, WardActivationPayload.INSTANCE);
        }
        //?} else {
        /*PacketDistributor.sendToPlayer(player, WardActivationPayload.INSTANCE);
        *///?}
    }

    //? if fabric && >=26.1 {
    public static void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC
        );
    }
    //?} else if fabric {
    /*public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC
        );
    }
    *///?}

    //? if neoforge {
    /*public static void register(IEventBus modBus) {
        modBus.addListener(ModNetworking::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(ModNetworking::handleClientWardActivation)
        );
    }
    *///?}
}
