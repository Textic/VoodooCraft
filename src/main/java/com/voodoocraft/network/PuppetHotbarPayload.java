package com.voodoocraft.network;

import com.voodoocraft.util.IdUtil;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * S2C packet syncing a controlled victim player's 9 hotbar items, offhand item, and selected slot
 * onto the possessing caster's client so the caster sees and scrolls the victim's real hotbar.
 */
public record PuppetHotbarPayload(
        int targetEntityId,
        int selectedSlot,
        List<ItemStack> hotbarItems,
        ItemStack offhandItem
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PuppetHotbarPayload> TYPE =
            new CustomPacketPayload.Type<>(IdUtil.of("puppet_hotbar"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PuppetHotbarPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PuppetHotbarPayload::targetEntityId,
                    ByteBufCodecs.VAR_INT, PuppetHotbarPayload::selectedSlot,
                    ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), PuppetHotbarPayload::hotbarItems,
                    ItemStack.OPTIONAL_STREAM_CODEC, PuppetHotbarPayload::offhandItem,
                    PuppetHotbarPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
