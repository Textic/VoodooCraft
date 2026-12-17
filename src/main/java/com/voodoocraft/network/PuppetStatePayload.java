package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C state packet synchronizing Puppet Possession mode to either the caster ({@link #MODE_CASTER}),
 * the controlled victim player ({@link #MODE_VICTIM}), or ending possession ({@link #MODE_OFF}).
 */
public record PuppetStatePayload(
        int targetEntityId,
        byte mode,
        int remainingTicks,
        String displayName
) implements CustomPacketPayload {
    public static final byte MODE_OFF = 0;
    public static final byte MODE_CASTER = 1;
    public static final byte MODE_VICTIM = 2;

    public PuppetStatePayload {
        displayName = displayName != null ? displayName : "";
    }

    public boolean active() {
        return this.mode != MODE_OFF;
    }

    public boolean isCaster() {
        return this.mode == MODE_CASTER;
    }

    public boolean isVictim() {
        return this.mode == MODE_VICTIM;
    }

    public static final CustomPacketPayload.Type<PuppetStatePayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("puppet_state"));
    public static final StreamCodec<FriendlyByteBuf, PuppetStatePayload> STREAM_CODEC =
            CustomPacketPayload.codec(PuppetStatePayload::write, PuppetStatePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.targetEntityId);
        buf.writeByte(this.mode);
        buf.writeVarInt(this.remainingTicks);
        buf.writeUtf(this.displayName, 64);
    }

    private static PuppetStatePayload read(FriendlyByteBuf buf) {
        int targetEntityId = buf.readVarInt();
        byte mode = buf.readByte();
        int remainingTicks = buf.readVarInt();
        String displayName = buf.readUtf(64);
        return new PuppetStatePayload(targetEntityId, mode, remainingTicks, displayName);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
