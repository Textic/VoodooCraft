package com.voodoocraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record BoundTarget(
        UUID targetUuid,
        String targetName,
        boolean isPlayer,
        String entityTypeId,
        Optional<UUID> ownerUuid
) {
    public BoundTarget {
        Objects.requireNonNull(targetUuid, "targetUuid");
        targetName = targetName == null ? "" : targetName;
        entityTypeId = entityTypeId == null ? "" : entityTypeId;
        ownerUuid = ownerUuid == null ? Optional.empty() : ownerUuid;
    }

    public static final Codec<BoundTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("target_uuid").forGetter(BoundTarget::targetUuid),
            Codec.STRING.fieldOf("target_name").forGetter(BoundTarget::targetName),
            Codec.BOOL.fieldOf("is_player").forGetter(BoundTarget::isPlayer),
            Codec.STRING.fieldOf("entity_type_id").forGetter(BoundTarget::entityTypeId),
            UUIDUtil.STRING_CODEC.optionalFieldOf("owner_uuid").forGetter(BoundTarget::ownerUuid)
    ).apply(instance, BoundTarget::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BoundTarget> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, BoundTarget::targetUuid,
            ByteBufCodecs.STRING_UTF8, BoundTarget::targetName,
            ByteBufCodecs.BOOL, BoundTarget::isPlayer,
            ByteBufCodecs.STRING_UTF8, BoundTarget::entityTypeId,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), BoundTarget::ownerUuid,
            BoundTarget::new
    );

    public BoundTarget withOwner(UUID ownerUuid) {
        return new BoundTarget(
                this.targetUuid,
                this.targetName,
                this.isPlayer,
                this.entityTypeId,
                Optional.ofNullable(ownerUuid)
        );
    }
}
