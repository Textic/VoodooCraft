package com.voodoocraft.data;

import com.voodoocraft.util.IdUtil;
//? if >=1.21.11 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.saveddata.SavedDataType;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent server-wide storage of active Soul Link groups (stored on the Overworld data storage).
 * Survives server restarts and chunk unloads across all supported Minecraft versions.
 */
public class SoulLinkSavedData extends SavedData {

    public record SoulMember(
            UUID entityUuid,
            String name,
            boolean isPlayer,
            boolean isBoss,
            double baseMaxHealth
    ) {
        public SoulMember {
            Objects.requireNonNull(entityUuid, "entityUuid");
            name = name != null ? name : "";
            baseMaxHealth = Math.max(1.0, baseMaxHealth);
        }

        //? if >=1.21.11 {
        private static final Codec<SoulMember> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("entity_uuid").forGetter(SoulMember::entityUuid),
                Codec.STRING.optionalFieldOf("name", "").forGetter(SoulMember::name),
                Codec.BOOL.optionalFieldOf("is_player", false).forGetter(SoulMember::isPlayer),
                Codec.BOOL.optionalFieldOf("is_boss", false).forGetter(SoulMember::isBoss),
                Codec.DOUBLE.optionalFieldOf("base_max_health", 20.0).forGetter(SoulMember::baseMaxHealth)
        ).apply(instance, SoulMember::new));
        //?}
    }

    public static final class SoulLinkGroup {
        public UUID groupId;
        public final List<SoulMember> members;
        public double sharedMaxHealth;
        public float lastSyncedHealth;
        public float lastSyncedAbsorption;
        public long expiresAtGameTime;
        public boolean permanent;
        public boolean containsBoss;
        public boolean vesselBound;
        @Nullable
        public UUID sourceContributorUuid;

        public SoulLinkGroup(
                UUID groupId,
                List<SoulMember> members,
                double sharedMaxHealth,
                float lastSyncedHealth,
                long expiresAtGameTime,
                boolean permanent,
                boolean containsBoss,
                @Nullable UUID sourceContributorUuid
        ) {
            this(groupId, members, sharedMaxHealth, lastSyncedHealth, 0.0f, expiresAtGameTime, permanent, containsBoss, false, sourceContributorUuid);
        }

        public SoulLinkGroup(
                UUID groupId,
                List<SoulMember> members,
                double sharedMaxHealth,
                float lastSyncedHealth,
                float lastSyncedAbsorption,
                long expiresAtGameTime,
                boolean permanent,
                boolean containsBoss,
                @Nullable UUID sourceContributorUuid
        ) {
            this(groupId, members, sharedMaxHealth, lastSyncedHealth, lastSyncedAbsorption, expiresAtGameTime, permanent, containsBoss, false, sourceContributorUuid);
        }

        public SoulLinkGroup(
                UUID groupId,
                List<SoulMember> members,
                double sharedMaxHealth,
                float lastSyncedHealth,
                float lastSyncedAbsorption,
                long expiresAtGameTime,
                boolean permanent,
                boolean containsBoss,
                boolean vesselBound,
                @Nullable UUID sourceContributorUuid
        ) {
            this.groupId = groupId != null ? groupId : UUID.randomUUID();
            this.members = new ArrayList<>();
            if (members != null) {
                for (SoulMember member : members) {
                    if (member != null && member.entityUuid() != null) {
                        this.members.add(member);
                    }
                }
            }
            this.sharedMaxHealth = Math.max(1.0, sharedMaxHealth);
            this.lastSyncedHealth = Math.max(0.0f, lastSyncedHealth);
            this.lastSyncedAbsorption = Math.max(0.0f, lastSyncedAbsorption);
            this.expiresAtGameTime = permanent ? -1L : expiresAtGameTime;
            this.permanent = permanent;
            this.containsBoss = containsBoss;
            this.vesselBound = vesselBound;
            this.sourceContributorUuid = sourceContributorUuid;
        }

        public boolean containsEntity(UUID entityUuid) {
            if (entityUuid == null) {
                return false;
            }
            for (SoulMember member : this.members) {
                if (entityUuid.equals(member.entityUuid())) {
                    return true;
                }
            }
            return false;
        }

        @Nullable
        public SoulMember findMember(UUID entityUuid) {
            if (entityUuid == null) {
                return null;
            }
            for (SoulMember member : this.members) {
                if (entityUuid.equals(member.entityUuid())) {
                    return member;
                }
            }
            return null;
        }

        public boolean removeMember(UUID entityUuid) {
            if (entityUuid == null) {
                return false;
            }
            return this.members.removeIf(member -> entityUuid.equals(member.entityUuid()));
        }

        //? if >=1.21.11 {
        private static final Codec<SoulLinkGroup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("group_id").forGetter(group -> group.groupId),
                SoulMember.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(group -> List.copyOf(group.members)),
                Codec.DOUBLE.optionalFieldOf("shared_max_health", 20.0).forGetter(group -> group.sharedMaxHealth),
                Codec.FLOAT.optionalFieldOf("last_synced_health", 20.0f).forGetter(group -> group.lastSyncedHealth),
                Codec.FLOAT.optionalFieldOf("last_synced_absorption", 0.0f).forGetter(group -> group.lastSyncedAbsorption),
                Codec.LONG.optionalFieldOf("expires_at_game_time", -1L).forGetter(group -> group.expiresAtGameTime),
                Codec.BOOL.optionalFieldOf("permanent", false).forGetter(group -> group.permanent),
                Codec.BOOL.optionalFieldOf("contains_boss", false).forGetter(group -> group.containsBoss),
                Codec.BOOL.optionalFieldOf("vessel_bound", false).forGetter(group -> group.vesselBound),
                UUIDUtil.STRING_CODEC.optionalFieldOf("source_contributor_uuid")
                        .forGetter(group -> Optional.ofNullable(group.sourceContributorUuid))
        ).apply(instance, (groupId, members, sharedMaxHealth, lastSyncedHealth, lastSyncedAbsorption,
                           expiresAtGameTime, permanent, containsBoss, vesselBound, sourceContributorOpt) -> new SoulLinkGroup(
                groupId,
                members,
                sharedMaxHealth,
                lastSyncedHealth,
                lastSyncedAbsorption,
                expiresAtGameTime,
                permanent,
                containsBoss,
                vesselBound,
                sourceContributorOpt.orElse(null)
        )));
        //?}
    }

    //? if >=1.21.11 {
    private static final Codec<SoulLinkSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SoulLinkGroup.CODEC.listOf().optionalFieldOf("groups", List.of()).forGetter(SoulLinkSavedData::getGroups)
    ).apply(instance, SoulLinkSavedData::fromGroupList));
    //?}

    //? if >=26.1 {
    private static final SavedDataType<SoulLinkSavedData> TYPE = new SavedDataType<>(
            IdUtil.of("soul_links"),
            SoulLinkSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    //?} else if >=1.21.11 {
    /*private static final SavedDataType<SoulLinkSavedData> TYPE = new SavedDataType<>(
            "voodoocraft_soul_links",
            SoulLinkSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?} else {
    /*private static final String DATA_NAME = "voodoocraft_soul_links";
    private static final SavedData.Factory<SoulLinkSavedData> FACTORY = new SavedData.Factory<>(
            SoulLinkSavedData::new,
            SoulLinkSavedData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?}

    private final List<SoulLinkGroup> groups = new ArrayList<>();

    public SoulLinkSavedData() {
    }

    //? if >=1.21.11 {
    private static SoulLinkSavedData fromGroupList(List<SoulLinkGroup> loadedGroups) {
        SoulLinkSavedData data = new SoulLinkSavedData();
        if (loadedGroups != null) {
            for (SoulLinkGroup group : loadedGroups) {
                if (group != null && !group.members.isEmpty()) {
                    data.groups.add(group);
                }
            }
        }
        return data;
    }
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag groupList = new ListTag();
        for (SoulLinkGroup group : this.groups) {
            CompoundTag groupTag = new CompoundTag();
            groupTag.putUUID("group_id", group.groupId);
            groupTag.putDouble("shared_max_health", group.sharedMaxHealth);
            groupTag.putFloat("last_synced_health", group.lastSyncedHealth);
            groupTag.putFloat("last_synced_absorption", group.lastSyncedAbsorption);
            groupTag.putLong("expires_at_game_time", group.expiresAtGameTime);
            groupTag.putBoolean("permanent", group.permanent);
            groupTag.putBoolean("contains_boss", group.containsBoss);
            groupTag.putBoolean("vessel_bound", group.vesselBound);
            if (group.sourceContributorUuid != null) {
                groupTag.putUUID("source_contributor_uuid", group.sourceContributorUuid);
            }

            ListTag membersTag = new ListTag();
            for (SoulMember member : group.members) {
                CompoundTag memberTag = new CompoundTag();
                memberTag.putUUID("entity_uuid", member.entityUuid());
                memberTag.putString("name", member.name());
                memberTag.putBoolean("is_player", member.isPlayer());
                memberTag.putBoolean("is_boss", member.isBoss());
                memberTag.putDouble("base_max_health", member.baseMaxHealth());
                membersTag.add(memberTag);
            }
            groupTag.put("members", membersTag);
            groupList.add(groupTag);
        }
        tag.put("groups", groupList);
        return tag;
    }

    private static SoulLinkSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        SoulLinkSavedData data = new SoulLinkSavedData();
        ListTag groupList = tag.getList("groups", Tag.TAG_COMPOUND);
        for (int i = 0; i < groupList.size(); i++) {
            CompoundTag groupTag = groupList.getCompound(i);
            if (!groupTag.hasUUID("group_id")) {
                continue;
            }
            UUID groupId = groupTag.getUUID("group_id");
            double sharedMaxHealth = groupTag.contains("shared_max_health") ? groupTag.getDouble("shared_max_health") : 20.0;
            float lastSyncedHealth = groupTag.contains("last_synced_health") ? groupTag.getFloat("last_synced_health") : 20.0f;
            float lastSyncedAbsorption = groupTag.contains("last_synced_absorption") ? groupTag.getFloat("last_synced_absorption") : 0.0f;
            long expiresAtGameTime = groupTag.contains("expires_at_game_time") ? groupTag.getLong("expires_at_game_time") : -1L;
            boolean permanent = groupTag.getBoolean("permanent");
            boolean containsBoss = groupTag.getBoolean("contains_boss");
            boolean vesselBound = groupTag.getBoolean("vessel_bound");
            UUID sourceContributorUuid = groupTag.hasUUID("source_contributor_uuid")
                    ? groupTag.getUUID("source_contributor_uuid")
                    : null;

            List<SoulMember> members = new ArrayList<>();
            ListTag membersTag = groupTag.getList("members", Tag.TAG_COMPOUND);
            for (int m = 0; m < membersTag.size(); m++) {
                CompoundTag memberTag = membersTag.getCompound(m);
                if (!memberTag.hasUUID("entity_uuid")) {
                    continue;
                }
                members.add(new SoulMember(
                        memberTag.getUUID("entity_uuid"),
                        memberTag.getString("name"),
                        memberTag.getBoolean("is_player"),
                        memberTag.getBoolean("is_boss"),
                        memberTag.contains("base_max_health") ? memberTag.getDouble("base_max_health") : 20.0
                ));
            }
            if (!members.isEmpty()) {
                data.groups.add(new SoulLinkGroup(
                        groupId,
                        members,
                        sharedMaxHealth,
                        lastSyncedHealth,
                        lastSyncedAbsorption,
                        expiresAtGameTime,
                        permanent,
                        containsBoss,
                        vesselBound,
                        sourceContributorUuid
                ));
            }
        }
        return data;
    }
    *///?}

    public static SoulLinkSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        //? if >=1.21.11 {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
        //?} else {
        /*return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        *///?}
    }

    public List<SoulLinkGroup> getGroups() {
        return List.copyOf(this.groups);
    }

    public void addGroup(SoulLinkGroup group) {
        if (group == null) {
            return;
        }
        this.groups.removeIf(existing -> existing.groupId.equals(group.groupId));
        this.groups.add(group);
        setDirty();
    }

    public void removeGroup(UUID groupId) {
        if (groupId == null) {
            return;
        }
        if (this.groups.removeIf(existing -> groupId.equals(existing.groupId))) {
            setDirty();
        }
    }

    @Nullable
    public SoulLinkGroup findGroupContaining(UUID entityUuid) {
        if (entityUuid == null) {
            return null;
        }
        for (SoulLinkGroup group : this.groups) {
            if (group.containsEntity(entityUuid)) {
                return group;
            }
        }
        return null;
    }

    public void markDirty() {
        setDirty();
    }
}
