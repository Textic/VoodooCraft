package com.voodoocraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Data component stored on a Voodoo Doll when forged on an Occult Circle Altar as a Ritual Vessel
 * (Soul Link, Puppet Possession, Soul Swap, or Hex Transfer).
 */
public record RitualDollData(
        String spellType,
        List<BoundTarget> souls,
        Optional<UUID> linkGroupId
) {
    public static final String SPELL_SOUL_LINK = "soul_link";
    public static final String SPELL_POSSESSION = "possession";
    public static final String SPELL_SOUL_SWAP = "soul_swap";
    public static final String SPELL_HEX_TRANSFER = "hex_transfer";

    public RitualDollData {
        Objects.requireNonNull(spellType, "spellType");
        souls = souls == null ? List.of() : List.copyOf(souls);
        linkGroupId = linkGroupId == null ? Optional.empty() : linkGroupId;
    }

    public boolean isSoulLink() {
        return SPELL_SOUL_LINK.equals(this.spellType);
    }

    public boolean isPossession() {
        return SPELL_POSSESSION.equals(this.spellType);
    }

    public boolean isSoulSwap() {
        return SPELL_SOUL_SWAP.equals(this.spellType);
    }

    public boolean isHexTransfer() {
        return SPELL_HEX_TRANSFER.equals(this.spellType);
    }

    public String translationKey() {
        return switch (this.spellType) {
            case SPELL_SOUL_LINK -> "tooltip.voodoocraft.ritual_doll.soul_link";
            case SPELL_POSSESSION -> "tooltip.voodoocraft.ritual_doll.possession";
            case SPELL_SOUL_SWAP -> "tooltip.voodoocraft.ritual_doll.soul_swap";
            case SPELL_HEX_TRANSFER -> "tooltip.voodoocraft.ritual_doll.hex_transfer";
            default -> "tooltip.voodoocraft.ritual_doll.unknown";
        };
    }

    public static final Codec<RitualDollData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("spell_type").forGetter(RitualDollData::spellType),
            BoundTarget.CODEC.listOf().optionalFieldOf("souls", List.of()).forGetter(RitualDollData::souls),
            UUIDUtil.STRING_CODEC.optionalFieldOf("link_group_id").forGetter(RitualDollData::linkGroupId)
    ).apply(instance, RitualDollData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RitualDollData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RitualDollData::spellType,
            BoundTarget.STREAM_CODEC.apply(ByteBufCodecs.list()), RitualDollData::souls,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), RitualDollData::linkGroupId,
            RitualDollData::new
    );
}
