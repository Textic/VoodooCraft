package com.voodoocraft.block;

import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.data.WardTableSavedData;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.ritual.SoulLinkManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
//? if >=26.4 {
import net.minecraft.core.HolderGetter;
//?} else {
/*import net.minecraft.core.HolderLookup;
*///?}
import net.minecraft.core.NonNullList;
//? if >=1.21.6 {
import net.minecraft.core.UUIDUtil;
//?}
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

/**
 * Block entity for the Voodoo Ward Table.
 * Stores up to 6 bound Voodoo Wards and syncs their per-target charge state with
 * WardTableSavedData so bound players and mobs stay protected remotely across dimensions
 * and unloaded chunks.
 */
public class WardTableBlockEntity extends BlockEntity {

    public static final int MAX_WARDS = 6;

    public record ConsumeResult(boolean absorbed, boolean shattered, int remainingCharges, int remainingWards) {
    }

    private final NonNullList<ItemStack> wards = NonNullList.withSize(MAX_WARDS, ItemStack.EMPTY);
    private UUID ownerUuid;
    private String ownerName = "";
    private boolean syncedWithSavedData;
    private int serverTickCounter;
    private int clientBobTicks;

    public WardTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.wardTable(), pos, state);
    }

    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public String getOwnerName() {
        return this.ownerName;
    }

    public boolean hasOwner() {
        return this.ownerUuid != null;
    }

    public boolean isOwner(Player player) {
        return this.ownerUuid != null && this.ownerUuid.equals(player.getUUID());
    }

    public void setOwner(UUID uuid, String name) {
        this.ownerUuid = uuid;
        this.ownerName = name == null ? "" : name;
        this.syncedWithSavedData = false;
        syncToClientsAndSavedData();
    }

    public NonNullList<ItemStack> getWards() {
        return this.wards;
    }

    public ItemStack getWard(int slot) {
        if (slot < 0 || slot >= MAX_WARDS) {
            return ItemStack.EMPTY;
        }
        return this.wards.get(slot);
    }

    public int getWardCount() {
        int count = 0;
        for (int i = 0; i < MAX_WARDS; i++) {
            if (!this.wards.get(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public int getTotalRemainingCharges() {
        int total = 0;
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (!stack.isEmpty()) {
                total += VoodooWardItem.getRemainingCharges(stack);
            }
        }
        return total;
    }

    private int getRemainingWardsForTarget(UUID targetUuid) {
        int count = 0;
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (!stack.isEmpty() && VoodooWardItem.isBoundTo(stack, targetUuid)) {
                count++;
            }
        }
        return count;
    }

    private int getRemainingChargesForTarget(UUID targetUuid) {
        int total = 0;
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (!stack.isEmpty() && VoodooWardItem.isBoundTo(stack, targetUuid)) {
                total += VoodooWardItem.getRemainingCharges(stack);
            }
        }
        return total;
    }

    public int getClientBobTicks() {
        return this.clientBobTicks;
    }

    public boolean addWard(ItemStack stack) {
        boolean isBoundWard = stack.getItem() instanceof VoodooWardItem && VoodooWardItem.isBound(stack);
        boolean isSoulLinkDoll = VoodooDollItem.isSoulLinkDoll(stack);
        if (stack.isEmpty() || (!isBoundWard && !isSoulLinkDoll)) {
            return false;
        }
        for (int i = 0; i < MAX_WARDS; i++) {
            if (this.wards.get(i).isEmpty()) {
                ItemStack copy = stack.copyWithCount(1);
                if (isBoundWard) {
                    VoodooWardItem.syncMaxCharges(copy);
                } else {
                    VoodooDollItem.syncMaxDurability(copy);
                    RitualDollData data = VoodooDollItem.getRitualData(copy);
                    if (data != null && data.linkGroupId().isPresent() && this.level != null) {
                        SoulLinkManager.reportBlockVessel(data.linkGroupId().get(), this.level.dimension(), this.worldPosition);
                    }
                }
                this.wards.set(i, copy);
                syncToClientsAndSavedData();
                return true;
            }
        }
        return false;
    }

    public SoulLinkManager.VesselCheckResult tickSoulLinkDoll(UUID groupId, boolean permanent) {
        if (groupId == null) {
            return SoulLinkManager.VesselCheckResult.MISSING;
        }
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (!SoulLinkManager.matchesSoulLinkDoll(stack, groupId)) {
                continue;
            }
            if (permanent || VoodooDollItem.isEternal(stack)) {
                return SoulLinkManager.VesselCheckResult.ALIVE;
            }
            VoodooDollItem.syncMaxDurability(stack);
            int max = Math.max(1, stack.getMaxDamage());
            int next = stack.getDamageValue() + 1;
            if (next >= max) {
                this.wards.set(i, ItemStack.EMPTY);
                if (this.level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound((Player) null, this.worldPosition, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.9f, 0.6f);
                    serverLevel.sendParticles(ParticleTypes.SOUL,
                            this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.95, this.worldPosition.getZ() + 0.5,
                            16, 0.3, 0.25, 0.3, 0.04);
                }
                syncToClients();
                return SoulLinkManager.VesselCheckResult.SHATTERED;
            }
            stack.setDamageValue(next);
            syncToClients();
            return SoulLinkManager.VesselCheckResult.ALIVE;
        }
        return SoulLinkManager.VesselCheckResult.MISSING;
    }

    public boolean clearSoulLinkDoll(UUID groupId) {
        if (groupId == null) {
            return false;
        }
        boolean cleared = false;
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (SoulLinkManager.matchesSoulLinkDoll(stack, groupId)) {
                VoodooDollItem.clearRitualData(stack);
                cleared = true;
            }
        }
        if (cleared) {
            syncToClients();
        }
        return cleared;
    }

    public ItemStack removeLastWard() {
        for (int i = MAX_WARDS - 1; i >= 0; i--) {
            ItemStack stack = this.wards.get(i);
            if (!stack.isEmpty()) {
                ItemStack removed = stack.copy();
                this.wards.set(i, ItemStack.EMPTY);
                syncToClientsAndSavedData();
                return removed;
            }
        }
        return ItemStack.EMPTY;
    }

    public List<WardTableSavedData.WardEntry> snapshotBoundWards() {
        List<WardTableSavedData.WardEntry> entries = new ArrayList<>(MAX_WARDS);
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof VoodooWardItem)) {
                continue;
            }
            BoundTarget boundTarget = VoodooWardItem.getBoundTarget(stack);
            if (boundTarget == null) {
                continue;
            }
            VoodooWardItem.syncMaxCharges(stack);
            int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            if (remaining > 0) {
                entries.add(new WardTableSavedData.WardEntry(boundTarget.targetUuid(), remaining));
            }
        }
        return entries;
    }

    public ConsumeResult consumeWardChargeForTarget(UUID targetUuid, int cost) {
        if (targetUuid == null) {
            return new ConsumeResult(false, false, 0, 0);
        }
        int effectiveCost = Math.max(1, cost);
        for (int i = 0; i < MAX_WARDS; i++) {
            ItemStack stack = this.wards.get(i);
            if (stack.isEmpty() || !VoodooWardItem.isBoundTo(stack, targetUuid)) {
                continue;
            }
            VoodooWardItem.syncMaxCharges(stack);
            int max = Math.max(1, stack.getMaxDamage());
            int currentDamage = stack.getDamageValue();
            int remaining = Math.max(0, max - currentDamage);
            boolean shattered = effectiveCost >= remaining;
            int nextDamage = shattered ? max : currentDamage + effectiveCost;
            if (shattered) {
                this.wards.set(i, ItemStack.EMPTY);
            } else {
                stack.setDamageValue(nextDamage);
            }

            if (this.level instanceof ServerLevel serverLevel) {
                double cx = this.worldPosition.getX() + 0.5;
                double cy = this.worldPosition.getY() + 0.95;
                double cz = this.worldPosition.getZ() + 0.5;
                if (shattered) {
                    serverLevel.playSound((Player) null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.95f, 1.15f);
                    serverLevel.playSound((Player) null, this.worldPosition, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.55f, 1.30f);
                    serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, 26, 0.35, 0.30, 0.35, 0.20);
                } else {
                    serverLevel.playSound((Player) null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.90f, 1.25f);
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, 12, 0.35, 0.25, 0.35, 0.04);
                    serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 8, 0.30, 0.25, 0.30, 0.04);
                }
            }

            syncToClients();
            return new ConsumeResult(
                    true,
                    shattered,
                    getRemainingChargesForTarget(targetUuid),
                    getRemainingWardsForTarget(targetUuid)
            );
        }
        return new ConsumeResult(false, false, 0, 0);
    }

    private void applyPendingDrains(List<WardTableSavedData.PendingDrain> drains) {
        for (WardTableSavedData.PendingDrain drain : drains) {
            if (drain == null || drain.targetUuid() == null || drain.cost() <= 0) {
                continue;
            }
            UUID targetUuid = drain.targetUuid();
            int remainingDrain = drain.cost();
            for (int i = 0; i < MAX_WARDS && remainingDrain > 0; i++) {
                ItemStack stack = this.wards.get(i);
                if (stack.isEmpty() || !VoodooWardItem.isBoundTo(stack, targetUuid)) {
                    continue;
                }
                VoodooWardItem.syncMaxCharges(stack);
                int max = Math.max(1, stack.getMaxDamage());
                int available = Math.max(0, max - stack.getDamageValue());
                if (remainingDrain >= available) {
                    remainingDrain -= available;
                    this.wards.set(i, ItemStack.EMPTY);
                } else {
                    stack.setDamageValue(stack.getDamageValue() + remainingDrain);
                    remainingDrain = 0;
                }
            }
        }
        syncToClients();
    }

    public void syncToClients() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    public void syncToClientsAndSavedData() {
        syncToClients();
        if (this.level instanceof ServerLevel serverLevel && this.ownerUuid != null) {
            MinecraftServer server = serverLevel.getServer();
            if (server != null) {
                WardTableSavedData.get(server).upsertTable(
                        serverLevel,
                        this.worldPosition,
                        this.ownerUuid,
                        this.ownerName,
                        snapshotBoundWards()
                );
                this.syncedWithSavedData = true;
            }
        }
    }

    public void dropAllWardsAndUnregister(Level level, BlockPos pos) {
        if (level != null) {
            for (int i = 0; i < MAX_WARDS; i++) {
                ItemStack stack = this.wards.get(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
                    this.wards.set(i, ItemStack.EMPTY);
                }
            }
            if (level instanceof ServerLevel serverLevel && serverLevel.getServer() != null) {
                WardTableSavedData.get(serverLevel.getServer()).removeTable(serverLevel, pos);
            }
        }
        this.syncedWithSavedData = false;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, WardTableBlockEntity table) {
        table.clientBobTicks++;
        if (table.getWardCount() > 0 && table.clientBobTicks % 16 == 0) {
            double x = pos.getX() + 0.20 + level.getRandom().nextDouble() * 0.60;
            double y = pos.getY() + 0.88 + level.getRandom().nextDouble() * 0.18;
            double z = pos.getZ() + 0.20 + level.getRandom().nextDouble() * 0.60;
            if (table.clientBobTicks % 32 == 0) {
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.012, 0.0);
            } else {
                level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0.0, 0.02, 0.0);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WardTableBlockEntity table) {
        if (!(level instanceof ServerLevel serverLevel) || table.ownerUuid == null) {
            return;
        }
        table.serverTickCounter++;
        if (table.serverTickCounter % 20 == 0) {
            MinecraftServer srv = serverLevel.getServer();
            boolean cleanedAny = false;
            for (int i = 0; i < MAX_WARDS; i++) {
                ItemStack slotStack = table.wards.get(i);
                if (VoodooDollItem.isSoulLinkDoll(slotStack)) {
                    RitualDollData data = VoodooDollItem.getRitualData(slotStack);
                    if (data != null && data.linkGroupId().isPresent()) {
                        UUID gid = data.linkGroupId().get();
                        if (srv != null && !SoulLinkManager.isGroupActive(srv, gid)) {
                            VoodooDollItem.clearRitualData(slotStack);
                            cleanedAny = true;
                        } else {
                            SoulLinkManager.reportBlockVessel(gid, serverLevel.dimension(), pos);
                        }
                    } else {
                        VoodooDollItem.clearRitualData(slotStack);
                        cleanedAny = true;
                    }
                }
            }
            if (cleanedAny) {
                table.syncToClients();
            }
        }
        if (table.syncedWithSavedData && table.serverTickCounter % 20 != 0) {
            return;
        }
        MinecraftServer server = serverLevel.getServer();
        if (server == null) {
            return;
        }

        WardTableSavedData savedData = WardTableSavedData.get(server);
        List<WardTableSavedData.PendingDrain> drains = savedData.popPendingDrains(serverLevel, pos);
        if (!drains.isEmpty()) {
            table.applyPendingDrains(drains);
        }
        if (!table.syncedWithSavedData || !drains.isEmpty()) {
            savedData.upsertTable(serverLevel, pos, table.ownerUuid, table.ownerName, table.snapshotBoundWards());
            table.syncedWithSavedData = true;
        }
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropAllWardsAndUnregister(this.level, pos);
    }
    //?}

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.wards, true);
        if (this.ownerUuid != null) {
            output.store("OwnerUuid", UUIDUtil.CODEC, this.ownerUuid);
        }
        output.putString("OwnerName", this.ownerName);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        Collections.fill(this.wards, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, this.wards);
        this.ownerUuid = input.read("OwnerUuid", UUIDUtil.CODEC).orElse(null);
        this.ownerName = input.getStringOr("OwnerName", "");
        this.syncedWithSavedData = false;
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.wards, true, registries);
        if (this.ownerUuid != null) {
            tag.putUUID("OwnerUuid", this.ownerUuid);
        }
        tag.putString("OwnerName", this.ownerName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Collections.fill(this.wards, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.wards, registries);
        this.ownerUuid = tag.hasUUID("OwnerUuid") ? tag.getUUID("OwnerUuid") : null;
        this.ownerName = tag.getString("OwnerName");
        this.syncedWithSavedData = false;
    }
    *///?}

    //? if >=26.4 {
    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    //?} else {
    /*@Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
