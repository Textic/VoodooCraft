package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S control packet streamed from the possessing caster's client to the server every tick.
 */
public record PuppetControlPayload(
        float forward,
        float strafe,
        boolean jump,
        boolean sneak,
        float yRot,
        float xRot,
        boolean attack,
        boolean use,
        boolean releaseEarly
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PuppetControlPayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("puppet_control"));
    public static final StreamCodec<FriendlyByteBuf, PuppetControlPayload> STREAM_CODEC =
            CustomPacketPayload.codec(PuppetControlPayload::write, PuppetControlPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeFloat(this.forward);
        buf.writeFloat(this.strafe);
        buf.writeBoolean(this.jump);
        buf.writeBoolean(this.sneak);
        buf.writeFloat(this.yRot);
        buf.writeFloat(this.xRot);
        buf.writeBoolean(this.attack);
        buf.writeBoolean(this.use);
        buf.writeBoolean(this.releaseEarly);
    }

    private static PuppetControlPayload read(FriendlyByteBuf buf) {
        float forward = buf.readFloat();
        float strafe = buf.readFloat();
        boolean jump = buf.readBoolean();
        boolean sneak = buf.readBoolean();
        float yRot = buf.readFloat();
        float xRot = buf.readFloat();
        boolean attack = buf.readBoolean();
        boolean use = buf.readBoolean();
        boolean releaseEarly = buf.readBoolean();
        return new PuppetControlPayload(forward, strafe, jump, sneak, yRot, xRot, attack, use, releaseEarly);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
