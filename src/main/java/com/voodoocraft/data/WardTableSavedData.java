package com.voodoocraft.data;

import com.voodoocraft.block.WardTableBlockEntity;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent server-wide registry of all placed {@code Voodoo Ward Table} blocks (stored on the
 * Overworld data storage). Tracks per-target bound {@code VoodooWardItem}s so tables protect any
 * bound Player or Mob across multiple tables, dimensions, and unloaded chunks.
 */
public class WardTableSavedData extends SavedData {

    public record WardEntry(UUID targetUuid, int charges) {
        //? if >=1.21.11 {
        private static final Codec<WardEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("target_uuid").forGetter(WardEntry::targetUuid),
                Codec.INT.fieldOf("charges").forGetter(WardEntry::charges)
        ).apply(instance, WardEntry::new));
        //?}
    }

    public record PendingDrain(UUID targetUuid, int cost) {
        //? if >=1.21.11 {
        private static final Codec<PendingDrain> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("target_uuid").forGetter(PendingDrain::targetUuid),
                Codec.INT.fieldOf("cost").forGetter(PendingDrain::cost)
        ).apply(instance, PendingDrain::new));
        //?}
    }

    public record RemoteWardConsumeResult(
            boolean absorbed,
            boolean wardShattered,
            int remainingTableCharges,
            int remainingTableWards,
            @Nullable ServerLevel tableLevel,
            @Nullable BlockPos tablePos
    ) {
        public static final RemoteWardConsumeResult NONE =
                new RemoteWardConsumeResult(false, false, 0, 0, null, null);
    }

    private static final class TableRecord {
        final String dimensionId;
        final BlockPos pos;
        UUID ownerUuid;
        String ownerName;
        final List<WardEntry> boundWards;
        final List<PendingDrain> pendingDrains;

        TableRecord(String dimensionId, BlockPos pos, UUID ownerUuid, String ownerName,
                    List<WardEntry> boundWards, List<PendingDrain> pendingDrains) {
            this.dimensionId = dimensionId;
            this.pos = pos.immutable();
            this.ownerUuid = ownerUuid;
            this.ownerName = ownerName != null ? ownerName : "";
            this.boundWards = new ArrayList<>();
            if (boundWards != null) {
                for (WardEntry entry : boundWards) {
                    if (entry != null && entry.targetUuid() != null && entry.charges() > 0) {
                        this.boundWards.add(entry);
                    }
                }
            }
            this.pendingDrains = new ArrayList<>();
            if (pendingDrains != null) {
                for (PendingDrain drain : pendingDrains) {
                    if (drain != null && drain.targetUuid() != null && drain.cost() > 0) {
                        this.pendingDrains.add(drain);
                    }
                }
            }
        }

        boolean hasWardFor(UUID targetUuid) {
            for (WardEntry entry : this.boundWards) {
                if (targetUuid.equals(entry.targetUuid()) && entry.charges() > 0) {
                    return true;
                }
            }
            return false;
        }

        int totalChargesFor(UUID targetUuid) {
            int sum = 0;
            for (WardEntry entry : this.boundWards) {
                if (targetUuid.equals(entry.targetUuid()) && entry.charges() > 0) {
                    sum += entry.charges();
                }
            }
            return sum;
        }

        int countWardsFor(UUID targetUuid) {
            int count = 0;
            for (WardEntry entry : this.boundWards) {
                if (targetUuid.equals(entry.targetUuid()) && entry.charges() > 0) {
                    count++;
                }
            }
            return count;
        }
    }

    //? if >=1.21.11 {
    private record SerializedEntry(
            String dimensionId,
            long posLong,
            UUID ownerUuid,
            String ownerName,
            List<WardEntry> boundWards,
            List<PendingDrain> pendingDrains
    ) {
        private static final Codec<SerializedEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("dimension").forGetter(SerializedEntry::dimensionId),
                Codec.LONG.fieldOf("pos").forGetter(SerializedEntry::posLong),
                UUIDUtil.STRING_CODEC.fieldOf("owner_uuid").forGetter(SerializedEntry::ownerUuid),
                Codec.STRING.optionalFieldOf("owner_name", "").forGetter(SerializedEntry::ownerName),
                WardEntry.CODEC.listOf().optionalFieldOf("bound_wards", List.of()).forGetter(SerializedEntry::boundWards),
                PendingDrain.CODEC.listOf().optionalFieldOf("pending_drains", List.of()).forGetter(SerializedEntry::pendingDrains)
        ).apply(instance, SerializedEntry::new));
    }

    private static final Codec<WardTableSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SerializedEntry.CODEC.listOf().optionalFieldOf("tables", List.of()).forGetter(WardTableSavedData::toEntryList)
    ).apply(instance, WardTableSavedData::fromEntryList));
    //?}

    //? if >=26.1 {
    private static final SavedDataType<WardTableSavedData> TYPE = new SavedDataType<>(
            IdUtil.of("ward_tables"),
            WardTableSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    //?} else if >=1.21.11 {
    /*private static final SavedDataType<WardTableSavedData> TYPE = new SavedDataType<>(
            "voodoocraft_ward_tables",
            WardTableSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?} else {
    /*private static final String DATA_NAME = "voodoocraft_ward_tables";
    private static final SavedData.Factory<WardTableSavedData> FACTORY = new SavedData.Factory<>(
            WardTableSavedData::new,
            WardTableSavedData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?}

    private final Map<String, TableRecord> tables = new LinkedHashMap<>();

    public WardTableSavedData() {
    }

    //? if >=1.21.11 {
    private List<SerializedEntry> toEntryList() {
        List<SerializedEntry> list = new ArrayList<>(this.tables.size());
        for (TableRecord record : this.tables.values()) {
            list.add(new SerializedEntry(
                    record.dimensionId,
                    record.pos.asLong(),
                    record.ownerUuid,
                    record.ownerName,
                    List.copyOf(record.boundWards),
                    List.copyOf(record.pendingDrains)
            ));
        }
        return list;
    }

    private static WardTableSavedData fromEntryList(List<SerializedEntry> entries) {
        WardTableSavedData data = new WardTableSavedData();
        for (SerializedEntry entry : entries) {
            BlockPos pos = BlockPos.of(entry.posLong());
            String key = makeKey(entry.dimensionId(), pos);
            data.tables.put(key, new TableRecord(
                    entry.dimensionId(),
                    pos,
                    entry.ownerUuid(),
                    entry.ownerName(),
                    entry.boundWards(),
                    entry.pendingDrains()
            ));
        }
        return data;
    }
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (TableRecord record : this.tables.values()) {
            CompoundTag item = new CompoundTag();
            item.putString("dimension", record.dimensionId);
            item.putLong("pos", record.pos.asLong());
            item.putUUID("owner_uuid", record.ownerUuid);
            item.putString("owner_name", record.ownerName);

            ListTag wardsTag = new ListTag();
            for (WardEntry entry : record.boundWards) {
                CompoundTag entryTag = new CompoundTag();
                entryTag.putUUID("target_uuid", entry.targetUuid());
                entryTag.putInt("charges", entry.charges());
                wardsTag.add(entryTag);
            }
            item.put("bound_wards", wardsTag);

            ListTag drainsTag = new ListTag();
            for (PendingDrain drain : record.pendingDrains) {
                CompoundTag drainTag = new CompoundTag();
                drainTag.putUUID("target_uuid", drain.targetUuid());
                drainTag.putInt("cost", drain.cost());
                drainsTag.add(drainTag);
            }
            item.put("pending_drains", drainsTag);
            list.add(item);
        }
        tag.put("tables", list);
        return tag;
    }

    private static WardTableSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        WardTableSavedData data = new WardTableSavedData();
        ListTag list = tag.getList("tables", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            if (!item.contains("dimension") || !item.contains("pos") || !item.hasUUID("owner_uuid")) {
                continue;
            }
            String dim = item.getString("dimension");
            BlockPos pos = BlockPos.of(item.getLong("pos"));
            UUID ownerUuid = item.getUUID("owner_uuid");
            String ownerName = item.getString("owner_name");

            List<WardEntry> boundWards = new ArrayList<>();
            ListTag wardsTag = item.getList("bound_wards", Tag.TAG_COMPOUND);
            for (int w = 0; w < wardsTag.size(); w++) {
                CompoundTag entryTag = wardsTag.getCompound(w);
                if (entryTag.hasUUID("target_uuid")) {
                    int charges = entryTag.getInt("charges");
                    if (charges > 0) {
                        boundWards.add(new WardEntry(entryTag.getUUID("target_uuid"), charges));
                    }
                }
            }

            List<PendingDrain> pendingDrains = new ArrayList<>();
            ListTag drainsTag = item.getList("pending_drains", Tag.TAG_COMPOUND);
            for (int d = 0; d < drainsTag.size(); d++) {
                CompoundTag drainTag = drainsTag.getCompound(d);
                if (drainTag.hasUUID("target_uuid")) {
                    int cost = drainTag.getInt("cost");
                    if (cost > 0) {
                        pendingDrains.add(new PendingDrain(drainTag.getUUID("target_uuid"), cost));
                    }
                }
            }

            data.tables.put(makeKey(dim, pos), new TableRecord(dim, pos, ownerUuid, ownerName, boundWards, pendingDrains));
        }
        return data;
    }
    *///?}

    public static WardTableSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        //? if >=1.21.11 {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
        //?} else {
        /*return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        *///?}
    }

    public static String dimensionId(ServerLevel level) {
        //? if >=1.21.11 {
        return level.dimension().identifier().toString();
        //?} else {
        /*return level.dimension().location().toString();
        *///?}
    }

    private static String makeKey(String dimensionId, BlockPos pos) {
        return dimensionId + "|" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public void upsertTable(ServerLevel level, BlockPos pos, UUID ownerUuid, String ownerName, List<WardEntry> boundWards) {
        if (ownerUuid == null) {
            removeTable(level, pos);
            return;
        }
        String dim = dimensionId(level);
        String key = makeKey(dim, pos);
        this.tables.put(key, new TableRecord(dim, pos, ownerUuid, ownerName, boundWards, List.of()));
        setDirty();
    }

    public void removeTable(ServerLevel level, BlockPos pos) {
        String key = makeKey(dimensionId(level), pos);
        if (this.tables.remove(key) != null) {
            setDirty();
        }
    }

    public List<PendingDrain> popPendingDrains(ServerLevel level, BlockPos pos) {
        String key = makeKey(dimensionId(level), pos);
        TableRecord record = this.tables.get(key);
        if (record == null || record.pendingDrains.isEmpty()) {
            return List.of();
        }
        List<PendingDrain> snapshot = List.copyOf(record.pendingDrains);
        record.pendingDrains.clear();
        setDirty();
        return snapshot;
    }

    public RemoteWardConsumeResult tryConsumeWardForTarget(
            MinecraftServer server,
            LivingEntity target,
            int cost,
            boolean allowCrossDimensional,
            boolean allowUnloaded
    ) {
        if (server == null || target == null) {
            return RemoteWardConsumeResult.NONE;
        }
        int safeCost = Math.max(1, cost);
        UUID targetUuid = target.getUUID();
        String targetDimId = target.level() instanceof ServerLevel targetLevel
                ? dimensionId(targetLevel)
                : "";

        List<Map.Entry<String, TableRecord>> snapshot = new ArrayList<>(this.tables.entrySet());
        for (Map.Entry<String, TableRecord> entry : snapshot) {
            String key = entry.getKey();
            TableRecord record = entry.getValue();
            if (!allowCrossDimensional && !targetDimId.equals(record.dimensionId)) {
                continue;
            }
            if (!record.hasWardFor(targetUuid)) {
                continue;
            }

            ServerLevel tableLevel = resolveLevel(server, record.dimensionId);
            if (tableLevel != null && tableLevel.isLoaded(record.pos)) {
                if (tableLevel.getBlockEntity(record.pos) instanceof WardTableBlockEntity table) {
                    WardTableBlockEntity.ConsumeResult res = table.consumeWardChargeForTarget(targetUuid, safeCost);
                    if (record.pendingDrains.isEmpty()) {
                        record.boundWards.clear();
                        for (WardEntry refreshed : table.snapshotBoundWards()) {
                            if (refreshed != null && refreshed.targetUuid() != null && refreshed.charges() > 0) {
                                record.boundWards.add(refreshed);
                            }
                        }
                        setDirty();
                    }
                    if (res.absorbed()) {
                        return new RemoteWardConsumeResult(
                                true,
                                res.shattered(),
                                res.remainingCharges(),
                                res.remainingWards(),
                                tableLevel,
                                record.pos
                        );
                    }
                } else {
                    // Block at recorded position is no longer a Ward Table: prune stale entry.
                    this.tables.remove(key);
                    setDirty();
                }
            } else if (allowUnloaded) {
                for (int i = 0; i < record.boundWards.size(); i++) {
                    WardEntry wardEntry = record.boundWards.get(i);
                    if (!targetUuid.equals(wardEntry.targetUuid()) || wardEntry.charges() <= 0) {
                        continue;
                    }
                    boolean shattered = safeCost >= wardEntry.charges();
                    int drained = shattered ? wardEntry.charges() : safeCost;
                    if (shattered) {
                        record.boundWards.remove(i);
                    } else {
                        record.boundWards.set(i, new WardEntry(targetUuid, wardEntry.charges() - safeCost));
                    }
                    record.pendingDrains.add(new PendingDrain(targetUuid, drained));
                    setDirty();
                    return new RemoteWardConsumeResult(
                            true,
                            shattered,
                            record.totalChargesFor(targetUuid),
                            record.countWardsFor(targetUuid),
                            null,
                            record.pos
                    );
                }
            }
        }

        return RemoteWardConsumeResult.NONE;
    }

    @Nullable
    private static ServerLevel resolveLevel(MinecraftServer server, String dimensionId) {
        if (dimensionId == null || dimensionId.isEmpty()) {
            return null;
        }
        try {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, IdUtil.parse(dimensionId));
            return server.getLevel(key);
        } catch (Exception ignored) {
            return null;
        }
    }
}
