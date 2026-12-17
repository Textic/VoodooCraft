package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C packet forwarded from the server to a controlled victim player's client so the victim moves
 * natively with zero rubberbanding and sees the live remaining possession countdown.
 */
public record PuppetVictimControlPayload(
        float forward,
        float strafe,
        boolean jump,
        boolean sneak,
        float yRot,
        float xRot,
        boolean attack,
        boolean use,
        int remainingTicks
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PuppetVictimControlPayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("puppet_victim_control"));
    public static final StreamCodec<FriendlyByteBuf, PuppetVictimControlPayload> STREAM_CODEC =
            CustomPacketPayload.codec(PuppetVictimControlPayload::write, PuppetVictimControlPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeFloat(this.forward);
        buf.writeFloat(this.strafe);
        buf.writeBoolean(this.jump);
        buf.writeBoolean(this.sneak);
        buf.writeFloat(this.yRot);
        buf.writeFloat(this.xRot);
        buf.writeBoolean(this.attack);
        buf.writeBoolean(this.use);
        buf.writeVarInt(this.remainingTicks);
    }

    private static PuppetVictimControlPayload read(FriendlyByteBuf buf) {
        float forward = buf.readFloat();
        float strafe = buf.readFloat();
        boolean jump = buf.readBoolean();
        boolean sneak = buf.readBoolean();
        float yRot = buf.readFloat();
        float xRot = buf.readFloat();
        boolean attack = buf.readBoolean();
        boolean use = buf.readBoolean();
        int remainingTicks = buf.readVarInt();
        return new PuppetVictimControlPayload(forward, strafe, jump, sneak, yRot, xRot, attack, use, remainingTicks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
