package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record WardActivationPayload() implements CustomPacketPayload {
    public static final WardActivationPayload INSTANCE = new WardActivationPayload();
    public static final CustomPacketPayload.Type<WardActivationPayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("ward_activation"));
    public static final StreamCodec<ByteBuf, WardActivationPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
