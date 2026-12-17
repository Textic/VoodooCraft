package com.voodoocraft.network;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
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
    private static volatile Consumer<PuppetStatePayload> clientPuppetStateHandler = payload -> {
    };
    private static volatile Consumer<PuppetVictimControlPayload> clientPuppetVictimControlHandler = payload -> {
    };
    private static volatile Consumer<PuppetHotbarPayload> clientPuppetHotbarHandler = payload -> {
    };
    private static volatile Consumer<PuppetControlPayload> clientSendPuppetControl = payload -> {
    };
    private static volatile BiConsumer<ServerPlayer, PuppetControlPayload> serverPuppetControlHandler =
            (player, payload) -> {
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

    public static void setClientPuppetStateHandler(Consumer<PuppetStatePayload> handler) {
        clientPuppetStateHandler = handler != null ? handler : payload -> {
        };
    }

    public static void handleClientPuppetState(PuppetStatePayload payload) {
        if (payload != null) {
            clientPuppetStateHandler.accept(payload);
        }
    }

    public static void setClientPuppetVictimControlHandler(Consumer<PuppetVictimControlPayload> handler) {
        clientPuppetVictimControlHandler = handler != null ? handler : payload -> {
        };
    }

    public static void handleClientPuppetVictimControl(PuppetVictimControlPayload payload) {
        if (payload != null) {
            clientPuppetVictimControlHandler.accept(payload);
        }
    }

    public static void setClientPuppetHotbarHandler(Consumer<PuppetHotbarPayload> handler) {
        clientPuppetHotbarHandler = handler != null ? handler : payload -> {
        };
    }

    public static void handleClientPuppetHotbar(PuppetHotbarPayload payload) {
        if (payload != null) {
            clientPuppetHotbarHandler.accept(payload);
        }
    }

    public static void setClientSendPuppetControl(Consumer<PuppetControlPayload> sender) {
        clientSendPuppetControl = sender != null ? sender : payload -> {
        };
    }

    public static void sendPuppetControlToServer(PuppetControlPayload payload) {
        if (payload != null) {
            clientSendPuppetControl.accept(payload);
        }
    }

    public static void setServerPuppetControlHandler(BiConsumer<ServerPlayer, PuppetControlPayload> handler) {
        serverPuppetControlHandler = handler != null ? handler : (player, payload) -> {
        };
    }

    public static void handleServerPuppetControl(ServerPlayer player, PuppetControlPayload payload) {
        if (player != null && payload != null) {
            serverPuppetControlHandler.accept(player, payload);
        }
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

    public static void sendPuppetState(ServerPlayer player, PuppetStatePayload payload) {
        if (player == null || payload == null) {
            return;
        }
        //? if fabric {
        if (ServerPlayNetworking.canSend(player, PuppetStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        //?} else {
        /*PacketDistributor.sendToPlayer(player, payload);
        *///?}
    }

    public static void sendPuppetVictimControl(ServerPlayer player, PuppetVictimControlPayload payload) {
        if (player == null || payload == null) {
            return;
        }
        //? if fabric {
        if (ServerPlayNetworking.canSend(player, PuppetVictimControlPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        //?} else {
        /*PacketDistributor.sendToPlayer(player, payload);
        *///?}
    }

    public static void sendPuppetHotbar(ServerPlayer player, PuppetHotbarPayload payload) {
        if (player == null || payload == null) {
            return;
        }
        //? if fabric {
        if (ServerPlayNetworking.canSend(player, PuppetHotbarPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        //?} else {
        /*PacketDistributor.sendToPlayer(player, payload);
        *///?}
    }

    //? if fabric && >=26.1 {
    public static void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                PuppetStatePayload.TYPE,
                PuppetStatePayload.STREAM_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                PuppetVictimControlPayload.TYPE,
                PuppetVictimControlPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                PuppetHotbarPayload.TYPE,
                PuppetHotbarPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                PuppetControlPayload.TYPE,
                PuppetControlPayload.STREAM_CODEC
        );
        registerFabricServerReceivers();
    }
    //?} else if fabric {
    /*public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playS2C().register(
                PuppetStatePayload.TYPE,
                PuppetStatePayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playS2C().register(
                PuppetVictimControlPayload.TYPE,
                PuppetVictimControlPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playS2C().register(
                PuppetHotbarPayload.TYPE,
                PuppetHotbarPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playC2S().register(
                PuppetControlPayload.TYPE,
                PuppetControlPayload.STREAM_CODEC
        );
        registerFabricServerReceivers();
    }
    *///?}

    //? if fabric {
    private static void registerFabricServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(
                PuppetControlPayload.TYPE,
                (payload, context) -> context.server().execute(
                        () -> handleServerPuppetControl(context.player(), payload)
                )
        );
    }
    //?}

    //? if neoforge {
    /*public static void register(IEventBus modBus) {
        modBus.addListener(ModNetworking::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(
                WardActivationPayload.TYPE,
                WardActivationPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(ModNetworking::handleClientWardActivation)
        );
        registrar.playToClient(
                PuppetStatePayload.TYPE,
                PuppetStatePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> handleClientPuppetState(payload))
        );
        registrar.playToClient(
                PuppetVictimControlPayload.TYPE,
                PuppetVictimControlPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> handleClientPuppetVictimControl(payload))
        );
        registrar.playToClient(
                PuppetHotbarPayload.TYPE,
                PuppetHotbarPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> handleClientPuppetHotbar(payload))
        );
        registrar.playToServer(
                PuppetControlPayload.TYPE,
                PuppetControlPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer serverPlayer) {
                        handleServerPuppetControl(serverPlayer, payload);
                    }
                })
        );
    }
    *///?}
}
