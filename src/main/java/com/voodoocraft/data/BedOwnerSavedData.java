package com.voodoocraft.data;

import com.voodoocraft.core.BoundTarget;
//? if >=26.1 {
import com.voodoocraft.util.IdUtil;
//?}
//? if >=1.21.11 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.saveddata.SavedDataType;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
//? if >=26.3 {
import net.minecraft.world.level.block.AbstractBedBlock;
//?} else {
/*import net.minecraft.world.level.block.BedBlock;
*///?}
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent per-dimension storage recording which entity last slept in each bed position.
 * Both halves (HEAD and FOOT) of a bed are indexed so clicking either half yields the sleeper.
 */
public class BedOwnerSavedData extends SavedData {
    //? if >=1.21.11 {
    private record BedEntry(long posLong, BoundTarget target) {
        private static final Codec<BedEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(BedEntry::posLong),
                BoundTarget.CODEC.fieldOf("target").forGetter(BedEntry::target)
        ).apply(instance, BedEntry::new));
    }

    private static final Codec<BedOwnerSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BedEntry.CODEC.listOf().optionalFieldOf("entries", List.of()).forGetter(BedOwnerSavedData::toEntryList)
    ).apply(instance, BedOwnerSavedData::fromEntryList));
    //?}

    //? if >=26.1 {
    private static final SavedDataType<BedOwnerSavedData> TYPE = new SavedDataType<>(
            IdUtil.of("bed_owners"),
            BedOwnerSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    //?} else if >=1.21.11 {
    /*private static final SavedDataType<BedOwnerSavedData> TYPE = new SavedDataType<>(
            "voodoocraft_bed_owners",
            BedOwnerSavedData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?} else {
    /*private static final String DATA_NAME = "voodoocraft_bed_owners";
    private static final SavedData.Factory<BedOwnerSavedData> FACTORY = new SavedData.Factory<>(
            BedOwnerSavedData::new,
            BedOwnerSavedData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );
    *///?}

    private final Map<Long, BoundTarget> bedOwners = new HashMap<>();

    public BedOwnerSavedData() {
    }

    //? if >=1.21.11 {
    private List<BedEntry> toEntryList() {
        List<BedEntry> entries = new ArrayList<>(this.bedOwners.size());
        for (Map.Entry<Long, BoundTarget> entry : this.bedOwners.entrySet()) {
            entries.add(new BedEntry(entry.getKey(), entry.getValue()));
        }
        return entries;
    }

    private static BedOwnerSavedData fromEntryList(List<BedEntry> entries) {
        BedOwnerSavedData data = new BedOwnerSavedData();
        for (BedEntry entry : entries) {
            data.bedOwners.put(entry.posLong(), entry.target());
        }
        return data;
    }
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, BoundTarget> entry : this.bedOwners.entrySet()) {
            BoundTarget target = entry.getValue();
            CompoundTag item = new CompoundTag();
            item.putLong("pos", entry.getKey());
            item.putUUID("targetUuid", target.targetUuid());
            item.putString("targetName", target.targetName());
            item.putBoolean("isPlayer", target.isPlayer());
            item.putString("entityTypeId", target.entityTypeId());
            target.ownerUuid().ifPresent(uuid -> item.putUUID("ownerUuid", uuid));
            list.add(item);
        }
        tag.put("entries", list);
        return tag;
    }

    private static BedOwnerSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        BedOwnerSavedData data = new BedOwnerSavedData();
        ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            if (!item.contains("pos") || !item.hasUUID("targetUuid")) {
                continue;
            }
            long posLong = item.getLong("pos");
            UUID targetUuid = item.getUUID("targetUuid");
            String targetName = item.getString("targetName");
            boolean isPlayer = item.getBoolean("isPlayer");
            String entityTypeId = item.getString("entityTypeId");
            Optional<UUID> ownerUuid = item.hasUUID("ownerUuid")
                    ? Optional.of(item.getUUID("ownerUuid"))
                    : Optional.empty();
            data.bedOwners.put(posLong, new BoundTarget(targetUuid, targetName, isPlayer, entityTypeId, ownerUuid));
        }
        return data;
    }
    *///?}

    public static BedOwnerSavedData get(ServerLevel level) {
        //? if >=1.21.11 {
        return level.getDataStorage().computeIfAbsent(TYPE);
        //?} else {
        /*return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        *///?}
    }

    public static boolean isBedBlock(BlockState state) {
        //? if >=26.3 {
        return state.getBlock() instanceof AbstractBedBlock;
        //?} else {
        /*return state.getBlock() instanceof BedBlock;
        *///?}
    }

    @Nullable
    public static BlockPos getPairedBedPos(BlockPos pos, BlockState state) {
        if (!isBedBlock(state)) {
            return null;
        }
        //? if >=26.3 {
        Direction connected = AbstractBedBlock.getConnectedDirection(state);
        //?} else {
        /*Direction connected = BedBlock.getConnectedDirection(state);
        *///?}
        return connected != null ? pos.relative(connected) : null;
    }

    public void recordSleeper(BlockPos pos, BlockState state, BoundTarget sleeper) {
        this.bedOwners.put(pos.asLong(), sleeper);
        BlockPos paired = getPairedBedPos(pos, state);
        if (paired != null) {
            this.bedOwners.put(paired.asLong(), sleeper);
        }
        setDirty();
    }

    public void recordSleeper(BlockPos pos, @Nullable BlockPos pairedPos, BoundTarget sleeper) {
        this.bedOwners.put(pos.asLong(), sleeper);
        if (pairedPos != null) {
            this.bedOwners.put(pairedPos.asLong(), sleeper);
        }
        setDirty();
    }

    public Optional<BoundTarget> getSleeper(BlockPos pos) {
        return Optional.ofNullable(this.bedOwners.get(pos.asLong()));
    }

    public Optional<BoundTarget> getSleeperForBed(BlockPos pos, BlockState state) {
        BoundTarget direct = this.bedOwners.get(pos.asLong());
        if (direct != null) {
            return Optional.of(direct);
        }
        BlockPos paired = getPairedBedPos(pos, state);
        if (paired != null) {
            return Optional.ofNullable(this.bedOwners.get(paired.asLong()));
        }
        return Optional.empty();
    }

    public void clearBed(BlockPos pos, BlockState state) {
        boolean removed = this.bedOwners.remove(pos.asLong()) != null;
        BlockPos paired = getPairedBedPos(pos, state);
        if (paired != null && this.bedOwners.remove(paired.asLong()) != null) {
            removed = true;
        }
        if (removed) {
            setDirty();
        }
    }
}
