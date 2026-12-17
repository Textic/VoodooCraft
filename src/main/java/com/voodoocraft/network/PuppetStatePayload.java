package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PuppetStatePayload(
        int targetEntityId,
        boolean active,
        int remainingTicks,
        String targetName
) implements CustomPacketPayload {
    public PuppetStatePayload {
        targetName = targetName != null ? targetName : "";
    }

    public static final CustomPacketPayload.Type<PuppetStatePayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("puppet_state"));
    public static final StreamCodec<FriendlyByteBuf, PuppetStatePayload> STREAM_CODEC =
            CustomPacketPayload.codec(PuppetStatePayload::write, PuppetStatePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.targetEntityId);
        buf.writeBoolean(this.active);
        buf.writeVarInt(this.remainingTicks);
        buf.writeUtf(this.targetName, 64);
    }

    private static PuppetStatePayload read(FriendlyByteBuf buf) {
        int targetEntityId = buf.readVarInt();
        boolean active = buf.readBoolean();
        int remainingTicks = buf.readVarInt();
        String targetName = buf.readUtf(64);
        return new PuppetStatePayload(targetEntityId, active, remainingTicks, targetName);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
