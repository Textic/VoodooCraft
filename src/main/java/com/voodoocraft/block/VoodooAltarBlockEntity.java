package com.voodoocraft.block;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.item.RawEffigyItem;
import com.voodoocraft.item.TaglockNeedleItem;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.ritual.OccultRitualEngine;
import com.voodoocraft.ritual.PossessionManager;
import com.voodoocraft.ritual.RitualCircleDetector;
import com.voodoocraft.ritual.SoulLinkManager;
import com.voodoocraft.util.VoodooDamageHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
//? if >=26.4 {
import net.minecraft.core.HolderGetter;
//?} else {
/*import net.minecraft.core.HolderLookup;
*///?}
//? if >=1.21.6 {
import net.minecraft.core.UUIDUtil;
//?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
//? if <1.21.6 {
/*import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import net.minecraft.world.entity.EntityType;
*///?}
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

/**
 * Block entity for the Voodoo Altar.
 * Holds a single pedestal offering or a queue of offered souls, driving in-world Imbuement,
 * Binding, Cleansing, Eternal Nether Star Infusion, and 3-tier Occult Circle Rituals.
 */
public class VoodooAltarBlockEntity extends BlockEntity {

    public static final int BASE_IMBUE_TICKS = 60;
    public static final int MIN_IMBUE_TICKS = 30;
    public static final int CANDLE_SPEEDUP_TICKS = 6;
    public static final int CANDLE_RADIUS = 3;
    public static final int BIND_TICKS = 40;
    public static final int CLEANSE_TICKS = 40;

    private static final Set<String> BOSS_ENTITY_IDS = Set.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:warden",
            "minecraft:elder_guardian"
    );

    public enum RitualType {
        NONE("none", false),
        IMBUE("imbue", false),
        BIND("bind", false),
        CLEANSE("cleanse", false),
        INFUSE_ETERNAL("infuse_eternal", false),
        SOUL_LINK("soul_link", true),
        SOUL_LINK_PERMANENT("soul_link_permanent", true),
        POSSESSION("possession", true),
        SOUL_SWAP("soul_swap", true),
        SUMMON("summon", true),
        HEX_TRANSFER("hex_transfer", true),
        SEVER_SOUL_LINK("sever_soul_link", true);

        private final String id;
        private final boolean occultRitual;

        RitualType(String id, boolean occultRitual) {
            this.id = id;
            this.occultRitual = occultRitual;
        }

        public String id() {
            return this.id;
        }

        public boolean isOccultRitual() {
            return this.occultRitual;
        }

        public static RitualType fromId(String id) {
            if (id == null) {
                return NONE;
            }
            for (RitualType type : values()) {
                if (type.id.equals(id)) {
                    return type;
                }
            }
            return NONE;
        }
    }

    private ItemStack pedestalItem = ItemStack.EMPTY;
    private final List<BoundTarget> offeredSouls = new ArrayList<>();
    private final List<ItemStack> offeredItems = new ArrayList<>();
    private BoundTarget pendingTarget;
    private RitualType ritualType = RitualType.NONE;
    private int ritualTicks;
    private int ritualTotalTicks;
    private int ritualCircleTier;
    private int ritualXpCost;
    private float ritualHealthCost;
    private UUID initiatorUuid;
    private int previewCircleTier;
    private int clientBobTicks;

    public VoodooAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.voodooAltar(), pos, state);
    }

    public static boolean isBossEntityType(String entityTypeId) {
        return entityTypeId != null && BOSS_ENTITY_IDS.contains(entityTypeId);
    }

    public static int getMaxOfferedSouls() {
        return Math.max(2, VoodooCraft.getConfig().soulLinkMaxSouls);
    }

    public static void sendActionBar(Player player, Component message) {
        // Silenced by design; only Altar tier transitions use sendPriorityOverlay via broadcastNearby.
    }

    private static void broadcastNearby(ServerLevel serverLevel, BlockPos pos, Component message) {
        for (ServerPlayer nearby : serverLevel.players()) {
            if (nearby.blockPosition().distSqr(pos) <= 256.0) {
                VoodooEffectDispatcher.sendPriorityOverlay(nearby, message);
            }
        }
    }

    public ItemStack getPedestalItem() {
        return this.pedestalItem;
    }

    public boolean hasPedestalItem() {
        return !this.pedestalItem.isEmpty();
    }

    public void setPedestalItem(ItemStack stack) {
        this.pedestalItem = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        resetRitual();
        syncToClients();
    }

    public SoulLinkManager.VesselCheckResult tickPedestalSoulLinkDoll(UUID groupId, boolean permanent) {
        if (groupId == null || !SoulLinkManager.matchesSoulLinkDoll(this.pedestalItem, groupId)) {
            return SoulLinkManager.VesselCheckResult.MISSING;
        }
        if (permanent || VoodooDollItem.isEternal(this.pedestalItem)) {
            return SoulLinkManager.VesselCheckResult.ALIVE;
        }
        VoodooDollItem.syncMaxDurability(this.pedestalItem);
        int max = Math.max(1, this.pedestalItem.getMaxDamage());
        int next = this.pedestalItem.getDamageValue() + 1;
        if (next >= max) {
            this.pedestalItem = ItemStack.EMPTY;
            if (this.level instanceof ServerLevel serverLevel) {
                serverLevel.playSound((Player) null, this.worldPosition, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.9f, 0.6f);
                serverLevel.sendParticles(ParticleTypes.SOUL,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5,
                        16, 0.3, 0.25, 0.3, 0.04);
            }
            syncToClients();
            return SoulLinkManager.VesselCheckResult.SHATTERED;
        }
        this.pedestalItem.setDamageValue(next);
        syncToClients();
        return SoulLinkManager.VesselCheckResult.ALIVE;
    }

    public boolean clearPedestalSoulLinkDoll(UUID groupId) {
        if (groupId == null || !SoulLinkManager.matchesSoulLinkDoll(this.pedestalItem, groupId)) {
            return false;
        }
        VoodooDollItem.clearRitualData(this.pedestalItem);
        syncToClients();
        return true;
    }

    public ItemStack takePedestalItem() {
        ItemStack taken = this.pedestalItem.copy();
        this.pedestalItem = ItemStack.EMPTY;
        resetRitual();
        syncToClients();
        return taken;
    }

    public List<BoundTarget> getOfferedSouls() {
        return Collections.unmodifiableList(this.offeredSouls);
    }

    public ItemStack getOfferedItem(int index) {
        if (index >= 0 && index < this.offeredItems.size()) {
            ItemStack stored = this.offeredItems.get(index);
            if (!stored.isEmpty()) {
                return stored;
            }
        }
        if (index >= 0 && index < this.offeredSouls.size()) {
            ItemStack fallback = new ItemStack(ModItems.taglockNeedle());
            TaglockNeedleItem.setBoundTarget(fallback, this.offeredSouls.get(index));
            return fallback;
        }
        return ItemStack.EMPTY;
    }

    public boolean hasOfferedSouls() {
        return !this.offeredSouls.isEmpty();
    }

    public int getOfferedSoulCount() {
        return this.offeredSouls.size();
    }

    public boolean containsOfferedSoul(UUID targetUuid) {
        if (targetUuid == null) {
            return false;
        }
        for (BoundTarget soul : this.offeredSouls) {
            if (targetUuid.equals(soul.targetUuid())) {
                return true;
            }
        }
        return false;
    }

    public boolean addOfferedSoul(BoundTarget target) {
        ItemStack needle = new ItemStack(ModItems.taglockNeedle());
        if (target != null) {
            TaglockNeedleItem.setBoundTarget(needle, target);
        }
        return addOfferedSoul(target, needle);
    }

    public boolean addOfferedSoul(BoundTarget target, ItemStack offeringStack) {
        if (target == null || target.targetUuid() == null) {
            return false;
        }
        if (this.offeredSouls.size() >= getMaxOfferedSouls()) {
            return false;
        }
        if (containsOfferedSoul(target.targetUuid())) {
            return false;
        }
        ItemStack storedItem = (offeringStack != null && !offeringStack.isEmpty())
                ? offeringStack.copyWithCount(1)
                : new ItemStack(ModItems.taglockNeedle());
        if (storedItem.getItem() instanceof TaglockNeedleItem) {
            TaglockNeedleItem.setBoundTarget(storedItem, target);
        }
        this.offeredSouls.add(target);
        this.offeredItems.add(storedItem);
        syncToClients();
        return true;
    }

    public ItemStack popLastOfferedItem() {
        if (this.offeredSouls.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int lastIdx = this.offeredSouls.size() - 1;
        ItemStack returned = getOfferedItem(lastIdx).copy();
        this.offeredSouls.remove(lastIdx);
        if (lastIdx < this.offeredItems.size()) {
            this.offeredItems.remove(lastIdx);
        }
        syncToClients();
        return returned;
    }

    public List<ItemStack> takeAllOfferedItems() {
        if (this.offeredSouls.isEmpty()) {
            return List.of();
        }
        List<ItemStack> returned = new ArrayList<>(this.offeredSouls.size());
        for (int i = 0; i < this.offeredSouls.size(); i++) {
            ItemStack item = getOfferedItem(i);
            if (!item.isEmpty()) {
                returned.add(item.copy());
            }
        }
        this.offeredSouls.clear();
        this.offeredItems.clear();
        syncToClients();
        return returned;
    }

    public void clearOfferedSouls() {
        if (!this.offeredSouls.isEmpty() || !this.offeredItems.isEmpty()) {
            this.offeredSouls.clear();
            this.offeredItems.clear();
            syncToClients();
        }
    }

    private void ensureOfferedItemsAligned() {
        while (this.offeredItems.size() < this.offeredSouls.size()) {
            BoundTarget target = this.offeredSouls.get(this.offeredItems.size());
            ItemStack needle = new ItemStack(ModItems.taglockNeedle());
            TaglockNeedleItem.setBoundTarget(needle, target);
            this.offeredItems.add(needle);
        }
        while (this.offeredItems.size() > this.offeredSouls.size()) {
            this.offeredItems.remove(this.offeredItems.size() - 1);
        }
    }

    public boolean isRitualActive() {
        return this.ritualType != RitualType.NONE && this.ritualTotalTicks > 0;
    }

    public RitualType getRitualType() {
        return this.ritualType;
    }

    public int getRitualTicks() {
        return this.ritualTicks;
    }

    public int getRitualTotalTicks() {
        return this.ritualTotalTicks;
    }

    public float getRitualProgress(float partialTick) {
        if (!isRitualActive()) {
            return 0.0f;
        }
        return Math.clamp((this.ritualTicks + partialTick) / (float) this.ritualTotalTicks, 0.0f, 1.0f);
    }

    public int getClientBobTicks() {
        return this.clientBobTicks;
    }

    public int getPreviewCircleTier() {
        return this.previewCircleTier;
    }

    public void setPreviewCircleTier(int tier) {
        int clamped = Math.clamp(tier, 0, 3);
        if (this.previewCircleTier != clamped) {
            this.previewCircleTier = clamped;
            syncToClients();
        }
    }

    public int cyclePreviewCircleTier() {
        int next = (this.previewCircleTier + 1) % 4;
        this.previewCircleTier = next;
        syncToClients();
        return next;
    }

    public int countNearbyLitCandles(Level level, BlockPos center) {
        int litCandles = 0;
        for (BlockPos scan : BlockPos.betweenClosed(
                center.offset(-CANDLE_RADIUS, -1, -CANDLE_RADIUS),
                center.offset(CANDLE_RADIUS, 2, CANDLE_RADIUS)
        )) {
            BlockState candidate = level.getBlockState(scan);
            if (candidate.getBlock() instanceof CandleBlock && candidate.getValue(CandleBlock.LIT)) {
                litCandles++;
            }
        }
        return litCandles;
    }

    public int computeImbueDuration(Level level, BlockPos center) {
        int litCandles = countNearbyLitCandles(level, center);
        return Math.max(MIN_IMBUE_TICKS, BASE_IMBUE_TICKS - litCandles * CANDLE_SPEEDUP_TICKS);
    }

    public void startImbueRitual(Player initiator) {
        this.ritualType = RitualType.IMBUE;
        this.ritualTicks = 0;
        this.ritualTotalTicks = this.level != null
                ? computeImbueDuration(this.level, this.worldPosition)
                : BASE_IMBUE_TICKS;
        this.ritualCircleTier = 0;
        this.ritualXpCost = 0;
        this.ritualHealthCost = 0.0f;
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    public void startBindRitual(Player initiator, BoundTarget target) {
        this.ritualType = RitualType.BIND;
        this.ritualTicks = 0;
        this.ritualTotalTicks = BIND_TICKS;
        this.ritualCircleTier = 0;
        this.ritualXpCost = 0;
        this.ritualHealthCost = 0.0f;
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = target.withOwner(initiator.getUUID());
        syncToClients();
    }

    public void startCleanseRitual(Player initiator) {
        this.ritualType = RitualType.CLEANSE;
        this.ritualTicks = 0;
        this.ritualTotalTicks = CLEANSE_TICKS;
        this.ritualCircleTier = 0;
        this.ritualXpCost = 0;
        this.ritualHealthCost = 0.0f;
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    public void startEternalInfusion(ServerPlayer player) {
        this.ritualType = RitualType.INFUSE_ETERNAL;
        this.ritualTicks = 0;
        this.ritualTotalTicks = this.level != null
                ? computeImbueDuration(this.level, this.worldPosition)
                : BASE_IMBUE_TICKS;
        this.ritualCircleTier = 0;
        this.ritualXpCost = 0;
        this.ritualHealthCost = 0.0f;
        this.initiatorUuid = player.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    public void startOccultRitual(
            Player initiator,
            RitualType type,
            int durationTicks,
            int circleTier,
            int xpCost,
            float healthCost
    ) {
        this.ritualType = type;
        this.ritualTicks = 0;
        this.ritualTotalTicks = Math.max(20, durationTicks);
        this.ritualCircleTier = Math.max(0, circleTier);
        this.ritualXpCost = Math.max(0, xpCost);
        this.ritualHealthCost = Math.max(0.0f, healthCost);
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    private void resetRitual() {
        this.ritualType = RitualType.NONE;
        this.ritualTicks = 0;
        this.ritualTotalTicks = 0;
        this.ritualCircleTier = 0;
        this.ritualXpCost = 0;
        this.ritualHealthCost = 0.0f;
        this.pendingTarget = null;
        this.initiatorUuid = null;
    }

    public void syncToClients() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    public void onAltarRemoved(Level level, BlockPos pos) {
        if (level != null) {
            if (!this.pedestalItem.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.pedestalItem.copy());
                this.pedestalItem = ItemStack.EMPTY;
            }
            for (int i = 0; i < this.offeredSouls.size(); i++) {
                ItemStack offered = getOfferedItem(i);
                if (!offered.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, offered.copy());
                }
            }
            if (level instanceof ServerLevel serverLevel) {
                PossessionManager.onAltarBroken(serverLevel, pos);
                OccultRitualEngine.onAltarBroken(serverLevel, pos);
            }
        }
        this.offeredSouls.clear();
        this.offeredItems.clear();
        this.previewCircleTier = 0;
        resetRitual();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, VoodooAltarBlockEntity altar) {
        altar.clientBobTicks++;
        if (altar.isRitualActive()) {
            altar.ritualTicks = Math.min(altar.ritualTicks + 1, altar.ritualTotalTicks);
            spawnClientRitualParticles(level, pos, altar);
        } else {
            int circleTier = state.hasProperty(VoodooAltarBlock.CIRCLE_TIER)
                    ? state.getValue(VoodooAltarBlock.CIRCLE_TIER) : 0;
            spawnClientTierAuraParticles(level, pos, altar, circleTier);
            // Gentle pale-turquoise spirit mist rising out of Altar D's recessed ritual basin
            if (altar.clientBobTicks % 14 == 0) {
                double mx = pos.getX() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.36;
                double my = pos.getY() + 0.90 + level.getRandom().nextDouble() * 0.08;
                double mz = pos.getZ() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.36;
                level.addParticle(
                        altar.clientBobTicks % 28 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME,
                        mx, my, mz, 0.0, 0.016, 0.0
                );
            }
            if ((altar.hasPedestalItem() || altar.hasOfferedSouls()) && altar.clientBobTicks % 18 == 0) {
                double cx = pos.getX() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.35;
                double cy = pos.getY() + 1.18 + level.getRandom().nextDouble() * 0.15;
                double cz = pos.getZ() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.35;
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 0.0, 0.015, 0.0);
            }
        }
    }

    private static void spawnClientTierAuraParticles(Level level, BlockPos pos, VoodooAltarBlockEntity altar, int tier) {
        if (tier <= 0) {
            return;
        }
        if (tier == 1 && altar.clientBobTicks % 14 == 0) {
            double angle = altar.clientBobTicks * 0.12;
            double px = pos.getX() + 0.5 + Math.cos(angle) * 0.48;
            double pz = pos.getZ() + 0.5 + Math.sin(angle) * 0.48;
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, px, pos.getY() + 0.96, pz, 0.0, 0.018, 0.0);
        } else if (tier == 2 && altar.clientBobTicks % 8 == 0) {
            double angle = altar.clientBobTicks * 0.18;
            double px = pos.getX() + 0.5 + Math.cos(angle) * 0.55;
            double pz = pos.getZ() + 0.5 + Math.sin(angle) * 0.55;
            level.addParticle(ParticleTypes.ENCHANT, px, pos.getY() + 1.15, pz, 0.0, 0.04, 0.0);
            if (altar.clientBobTicks % 24 == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5, 0.0, 0.025, 0.0);
            }
        } else if (tier >= 3 && altar.clientBobTicks % 5 == 0) {
            double angle = altar.clientBobTicks * 0.24;
            double px = pos.getX() + 0.5 + Math.cos(angle) * 0.58;
            double pz = pos.getZ() + 0.5 + Math.sin(angle) * 0.58;
            level.addParticle(ParticleTypes.PORTAL, px, pos.getY() + 1.08, pz, 0.0, 0.03, 0.0);
            if (altar.clientBobTicks % 15 == 0) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5 - Math.cos(angle) * 0.45,
                        pos.getY() + 1.0, pos.getZ() + 0.5 - Math.sin(angle) * 0.45, 0.0, 0.025, 0.0);
            }
            if (altar.clientBobTicks % 20 == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0.0, 0.035, 0.0);
            }
        }
    }

    private static void spawnClientRitualParticles(Level level, BlockPos pos, VoodooAltarBlockEntity altar) {
        float progress = altar.getRitualProgress(0.0f);
        double centerX = pos.getX() + 0.5;
        double centerY = pos.getY() + 1.05 + progress * 0.40;
        double centerZ = pos.getZ() + 0.5;
        double angle = altar.clientBobTicks * 0.35;
        double radius = 0.85 * (1.0 - progress * 0.55);

        ParticleOptions primary;
        ParticleOptions secondary;
        ParticleOptions tertiary = null;
        switch (altar.ritualType) {
            case IMBUE -> {
                primary = ParticleTypes.SOUL_FIRE_FLAME;
                secondary = ParticleTypes.ENCHANT;
            }
            case BIND -> {
                primary = ParticleTypes.WITCH;
                secondary = ParticleTypes.PORTAL;
            }
            case CLEANSE -> {
                primary = ParticleTypes.END_ROD;
                secondary = ParticleTypes.SPLASH;
            }
            case INFUSE_ETERNAL -> {
                primary = ParticleTypes.END_ROD;
                secondary = ParticleTypes.ENCHANT;
                tertiary = ParticleTypes.TOTEM_OF_UNDYING;
            }
            case SOUL_LINK, SOUL_LINK_PERMANENT -> {
                primary = ParticleTypes.SOUL_FIRE_FLAME;
                secondary = ParticleTypes.SOUL;
                tertiary = ParticleTypes.END_ROD;
            }
            case POSSESSION -> {
                primary = ParticleTypes.REVERSE_PORTAL;
                secondary = ParticleTypes.WITCH;
                tertiary = ParticleTypes.PORTAL;
            }
            case SOUL_SWAP -> {
                primary = ParticleTypes.PORTAL;
                secondary = ParticleTypes.END_ROD;
            }
            case SUMMON -> {
                primary = ParticleTypes.REVERSE_PORTAL;
                secondary = ParticleTypes.FLAME;
            }
            case HEX_TRANSFER -> {
                primary = ParticleTypes.WITCH;
                secondary = ParticleTypes.SMOKE;
            }
            case SEVER_SOUL_LINK -> {
                primary = ParticleTypes.SPLASH;
                secondary = ParticleTypes.END_ROD;
            }
            default -> {
                return;
            }
        }

        for (int arm = 0; arm < 2; arm++) {
            double theta = angle + arm * Math.PI;
            double px = centerX + Math.cos(theta) * radius;
            double pz = centerZ + Math.sin(theta) * radius;
            double py = pos.getY() + 0.90 + progress * 0.45;
            double vx = (centerX - px) * 0.08;
            double vy = 0.025 + progress * 0.02;
            double vz = (centerZ - pz) * 0.08;
            level.addParticle(primary, px, py, pz, vx, vy, vz);
        }

        if (altar.clientBobTicks % 2 == 0) {
            double ox = (level.getRandom().nextDouble() - 0.5) * 0.9;
            double oz = (level.getRandom().nextDouble() - 0.5) * 0.9;
            level.addParticle(secondary, centerX + ox, centerY + 0.15, centerZ + oz, -ox * 0.1, 0.04, -oz * 0.1);
            if (tertiary != null) {
                double tx = centerX + (level.getRandom().nextDouble() - 0.5) * 0.55;
                double tz = centerZ + (level.getRandom().nextDouble() - 0.5) * 0.55;
                level.addParticle(tertiary, tx, centerY, tz, 0.0, 0.08 + progress * 0.05, 0.0);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VoodooAltarBlockEntity altar) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // Keep SoulLinkManager informed if a Soul-Link Doll is resting on this Altar pedestal,
        // and self-clean if its Soul Link group has already ended.
        if (serverLevel.getGameTime() % 20L == 0L && VoodooDollItem.isSoulLinkDoll(altar.pedestalItem)) {
            RitualDollData data = VoodooDollItem.getRitualData(altar.pedestalItem);
            if (data != null && data.linkGroupId().isPresent()) {
                UUID gid = data.linkGroupId().get();
                if (serverLevel.getServer() != null && !SoulLinkManager.isGroupActive(serverLevel.getServer(), gid)) {
                    VoodooDollItem.clearRitualData(altar.pedestalItem);
                    altar.syncToClients();
                } else {
                    SoulLinkManager.reportBlockVessel(gid, serverLevel.dimension(), pos);
                }
            } else {
                VoodooDollItem.clearRitualData(altar.pedestalItem);
                altar.syncToClients();
            }
        }
        // Live Occult Circle tier synchronization (upgrades & downgrades automatically every 0.5s)
        if (serverLevel.getGameTime() % 10L == 0L) {
            int detectedTier = RitualCircleDetector.scan(serverLevel, pos).tier();
            int currentTier = state.hasProperty(VoodooAltarBlock.CIRCLE_TIER)
                    ? state.getValue(VoodooAltarBlock.CIRCLE_TIER) : 0;

            if (detectedTier != currentTier) {
                if (state.hasProperty(VoodooAltarBlock.CIRCLE_TIER)) {
                    serverLevel.setBlock(
                            pos,
                            state.setValue(VoodooAltarBlock.CIRCLE_TIER, detectedTier),
                            Block.UPDATE_ALL
                    );
                }
                double cx = pos.getX() + 0.5;
                double cy = pos.getY() + 1.15;
                double cz = pos.getZ() + 0.5;
                if (detectedTier > currentTier) {
                    if (altar.previewCircleTier > 0 && detectedTier >= altar.previewCircleTier) {
                        altar.previewCircleTier = 0;
                        altar.syncToClients();
                    }
                    serverLevel.playSound(
                            (Player) null,
                            pos,
                            SoundEvents.BEACON_ACTIVATE,
                            SoundSource.BLOCKS,
                            0.95f,
                            0.85f + detectedTier * 0.15f
                    );
                    if (detectedTier == 1) {
                        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 26, 0.45, 0.35, 0.45, 0.06);
                    } else if (detectedTier == 2) {
                        serverLevel.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 36, 0.55, 0.45, 0.55, 0.12);
                        serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 20, 0.40, 0.35, 0.40, 0.06);
                    } else {
                        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 40, 0.55, 0.45, 0.55, 0.10);
                        serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 28, 0.45, 0.40, 0.45, 0.07);
                        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 20, 0.45, 0.35, 0.45, 0.06);
                    }
                    broadcastNearby(
                            serverLevel,
                            pos,
                            Component.translatable(
                                    "message.voodoocraft.altar.tier_upgraded",
                                    RitualCircleDetector.tierName(detectedTier)
                            )
                    );
                } else {
                    serverLevel.playSound(
                            (Player) null,
                            pos,
                            SoundEvents.BEACON_DEACTIVATE,
                            SoundSource.BLOCKS,
                            0.85f,
                            0.80f
                    );
                    serverLevel.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 24, 0.40, 0.30, 0.40, 0.05);
                    serverLevel.sendParticles(ParticleTypes.SOUL, cx, cy, cz, 12, 0.35, 0.30, 0.35, 0.04);
                    Component downgradeMsg = detectedTier == 0
                            ? Component.translatable("message.voodoocraft.altar.tier_lost")
                            : Component.translatable(
                                    "message.voodoocraft.altar.tier_downgraded",
                                    RitualCircleDetector.tierName(detectedTier)
                            );
                    broadcastNearby(serverLevel, pos, downgradeMsg);

                    // If an occult ritual is actively channeling and lost its required circle tier, collapse it safely.
                    if (altar.isRitualActive() && altar.ritualType.isOccultRitual()
                            && detectedTier < altar.ritualCircleTier) {
                        ServerPlayer initiator = altar.findInitiator(serverLevel);
                        if (initiator != null) {
                            sendActionBar(initiator, Component.translatable("message.voodoocraft.altar.ritual_disrupted"));
                        }
                        altar.resetRitual();
                        altar.syncToClients();
                    }
                }
            } else if (altar.previewCircleTier > 0 && detectedTier >= altar.previewCircleTier) {
                altar.previewCircleTier = 0;
                altar.syncToClients();
                double cx = pos.getX() + 0.5;
                double cy = pos.getY() + 1.15;
                double cz = pos.getZ() + 0.5;
                serverLevel.playSound((Player) null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0f, 1.15f);
                serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 24, 0.45, 0.35, 0.45, 0.06);
            }
        }
        if (!altar.isRitualActive()) {
            return;
        }
        if (!altar.ritualType.isOccultRitual() && altar.pedestalItem.isEmpty()) {
            altar.resetRitual();
            altar.syncToClients();
            return;
        }

        altar.ritualTicks++;
        if (altar.ritualTicks % 10 == 0 && altar.ritualTicks < altar.ritualTotalTicks) {
            float progress = altar.getRitualProgress(0.0f);
            float pitch = 0.70f + progress * 0.65f;
            if (altar.ritualType == RitualType.INFUSE_ETERNAL || altar.ritualType == RitualType.SOUL_LINK_PERMANENT) {
                serverLevel.playSound(
                        (Player) null,
                        pos,
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS,
                        0.75f,
                        0.85f + progress * 0.85f
                );
                serverLevel.playSound(
                        (Player) null,
                        pos,
                        SoundEvents.SOUL_ESCAPE.value(),
                        SoundSource.BLOCKS,
                        0.30f,
                        pitch
                );
            } else {
                serverLevel.playSound(
                        (Player) null,
                        pos,
                        SoundEvents.SOUL_ESCAPE.value(),
                        SoundSource.BLOCKS,
                        0.40f,
                        pitch
                );
            }
        }

        if (altar.ritualTicks >= altar.ritualTotalTicks) {
            altar.completeRitual(serverLevel, pos);
        }
    }

    private void completeRitual(ServerLevel serverLevel, BlockPos pos) {
        ServerPlayer initiator = findInitiator(serverLevel);
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 1.35;
        double cz = pos.getZ() + 0.5;

        switch (this.ritualType) {
            case IMBUE -> completeImbue(serverLevel, pos, initiator, cx, cy, cz);
            case BIND -> completeBind(serverLevel, pos, initiator, cx, cy, cz);
            case CLEANSE -> completeCleanse(serverLevel, pos, initiator, cx, cy, cz);
            case INFUSE_ETERNAL -> completeEternalInfusion(serverLevel, pos, initiator, cx, cy, cz);
            case SOUL_LINK, SOUL_LINK_PERMANENT, POSSESSION, SOUL_SWAP, SUMMON, HEX_TRANSFER, SEVER_SOUL_LINK ->
                    completeOccultRitual(serverLevel, pos, initiator, cx, cy, cz);
            default -> {
            }
        }

        resetRitual();
        syncToClients();
    }

    private void completeOccultRitual(
            ServerLevel serverLevel,
            BlockPos pos,
            ServerPlayer initiator,
            double cx,
            double cy,
            double cz
    ) {
        if (initiator != null && !initiator.hasInfiniteMaterials()) {
            if (this.ritualXpCost > 0 && initiator.experienceLevel < this.ritualXpCost) {
                sendActionBar(initiator, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_xp",
                        "You need at least %s XP levels to complete this ritual.",
                        this.ritualXpCost
                ));
                serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.5f);
                return;
            }
            if (this.ritualHealthCost > 0.0f && initiator.getHealth() <= this.ritualHealthCost) {
                sendActionBar(initiator, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_health",
                        "You need more than %s health to perform the blood sacrifice.",
                        formatHealthCost(this.ritualHealthCost)
                ));
                serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.5f);
                return;
            }
            if (this.ritualXpCost > 0) {
                initiator.giveExperienceLevels(-this.ritualXpCost);
            }
            if (this.ritualHealthCost > 0.0f) {
                VoodooDamageHelper.hurt(serverLevel, initiator, serverLevel.damageSources().magic(), this.ritualHealthCost);
            }
        }

        List<BoundTarget> souls = new ArrayList<>(this.offeredSouls);
        int circleTier = this.ritualCircleTier;
        boolean hasVesselDoll = this.pedestalItem.getItem() instanceof VoodooDollItem
                && !VoodooDollItem.isBoundOrRitual(this.pedestalItem);

        switch (this.ritualType) {
            case SOUL_LINK -> {
                if (hasVesselDoll) {
                    UUID groupId = UUID.randomUUID();
                    if (SoulLinkManager.createSoulLink(serverLevel, pos, initiator, souls, false, groupId, true)) {
                        VoodooDollItem.setRitualData(this.pedestalItem,
                                new RitualDollData(RitualDollData.SPELL_SOUL_LINK, souls, Optional.of(groupId)));
                    }
                } else {
                    SoulLinkManager.createSoulLink(serverLevel, pos, initiator, souls, false);
                }
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 28, 0.40, 0.40, 0.40, 0.07);
                serverLevel.sendParticles(ParticleTypes.SOUL, cx, cy, cz, 24, 0.35, 0.35, 0.35, 0.05);
                serverLevel.playSound((Player) null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.95f, 0.90f);
            }
            case SOUL_LINK_PERMANENT -> {
                if (hasVesselDoll) {
                    UUID groupId = UUID.randomUUID();
                    if (SoulLinkManager.createSoulLink(serverLevel, pos, initiator, souls, true, groupId, true)) {
                        VoodooDollItem.setRitualData(this.pedestalItem,
                                new RitualDollData(RitualDollData.SPELL_SOUL_LINK, souls, Optional.of(groupId)));
                        VoodooDollItem.setEternal(this.pedestalItem);
                    }
                } else {
                    SoulLinkManager.createSoulLink(serverLevel, pos, initiator, souls, true);
                }
                spawnCosmeticLightning(serverLevel, cx, pos.getY() + 1.0, cz);
                serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 32, 0.40, 0.45, 0.40, 0.08);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 28, 0.40, 0.40, 0.40, 0.08);
                serverLevel.playSound((Player) null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 1.05f);
            }
            case POSSESSION -> {
                if (hasVesselDoll && !souls.isEmpty()) {
                    VoodooDollItem.setRitualData(this.pedestalItem,
                            new RitualDollData(RitualDollData.SPELL_POSSESSION, List.of(souls.get(0)), Optional.empty()));
                } else if (initiator != null && !souls.isEmpty()) {
                    PossessionManager.startPossession(serverLevel, pos, initiator, souls.get(0), circleTier);
                }
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 30, 0.35, 0.40, 0.35, 0.10);
                serverLevel.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 22, 0.30, 0.35, 0.30, 0.05);
                serverLevel.playSound((Player) null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.BLOCKS, 0.95f, 0.75f);
            }
            case SOUL_SWAP -> {
                if (hasVesselDoll && !souls.isEmpty()) {
                    VoodooDollItem.setRitualData(this.pedestalItem,
                            new RitualDollData(RitualDollData.SPELL_SOUL_SWAP, souls, Optional.empty()));
                } else {
                    OccultRitualEngine.executeSoulSwap(serverLevel, pos, initiator, souls, circleTier);
                }
                serverLevel.sendParticles(ParticleTypes.PORTAL, cx, cy, cz, 30, 0.40, 0.40, 0.40, 0.15);
                serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 18, 0.30, 0.35, 0.30, 0.06);
                serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.85f, 1.15f);
            }
            case SUMMON -> {
                if (!souls.isEmpty()) {
                    OccultRitualEngine.startSummonRitual(serverLevel, pos, initiator, souls.get(0), circleTier);
                }
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 28, 0.35, 0.40, 0.35, 0.10);
                serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 20, 0.30, 0.35, 0.30, 0.05);
                serverLevel.playSound((Player) null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.BLOCKS, 0.95f, 0.85f);
            }
            case HEX_TRANSFER -> {
                if (hasVesselDoll && !souls.isEmpty()) {
                    VoodooDollItem.setRitualData(this.pedestalItem,
                            new RitualDollData(RitualDollData.SPELL_HEX_TRANSFER, List.of(souls.get(0)), Optional.empty()));
                } else if (initiator != null && !souls.isEmpty()) {
                    OccultRitualEngine.executeHexTransfer(serverLevel, pos, initiator, souls.get(0));
                }
                serverLevel.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 28, 0.35, 0.35, 0.35, 0.06);
                serverLevel.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 20, 0.30, 0.30, 0.30, 0.04);
                serverLevel.playSound((Player) null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.90f, 0.85f);
            }
            case SEVER_SOUL_LINK -> {
                if (serverLevel.getServer() != null) {
                    UUID targetUuid = !souls.isEmpty()
                            ? souls.get(0).targetUuid()
                            : (initiator != null ? initiator.getUUID() : null);
                    if (targetUuid != null) {
                        SoulLinkManager.severSoulLinkFor(serverLevel.getServer(), targetUuid, initiator);
                    }
                }
                serverLevel.sendParticles(ParticleTypes.SPLASH, cx, cy, cz, 28, 0.35, 0.30, 0.35, 0.10);
                serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 20, 0.30, 0.35, 0.30, 0.05);
                serverLevel.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.25f);
                serverLevel.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.85f, 1.10f);
            }
            default -> {
            }
        }

        // Return empty Taglock Needles for any needles spent during the ritual
        int emptyNeedlesToReturn = 0;
        for (int i = 0; i < this.offeredSouls.size(); i++) {
            ItemStack spent = getOfferedItem(i);
            if (spent.getItem() instanceof TaglockNeedleItem) {
                emptyNeedlesToReturn++;
            }
        }
        this.offeredSouls.clear();
        this.offeredItems.clear();
        for (int i = 0; i < emptyNeedlesToReturn; i++) {
            ItemStack emptyNeedle = new ItemStack(ModItems.taglockNeedle());
            if (initiator != null && initiator.isAlive() && initiator.getInventory().add(emptyNeedle)) {
                continue;
            }
            Containers.dropItemStack(serverLevel, cx, pos.getY() + 1.0, cz, emptyNeedle);
        }
    }

    private void completeImbue(
            ServerLevel serverLevel,
            BlockPos pos,
            ServerPlayer initiator,
            double cx,
            double cy,
            double cz
    ) {
        if (!(this.pedestalItem.getItem() instanceof RawEffigyItem rawEffigy)) {
            return;
        }
        VoodooTier tier = rawEffigy.getTier();
        VoodooConfig.TierSettings settings = tier.settings();

        if (initiator != null && !initiator.hasInfiniteMaterials()) {
            if (initiator.experienceLevel < settings.ritualXpLevels) {
                sendActionBar(initiator, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_xp",
                        "You need at least %s XP levels to awaken this effigy.",
                        settings.ritualXpLevels
                ));
                serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.5f);
                return;
            }
            if (initiator.getHealth() <= settings.ritualHealthCost) {
                sendActionBar(initiator, Component.translatableWithFallback(
                        "message.voodoocraft.altar.insufficient_health",
                        "You need more than %s health to perform the blood sacrifice.",
                        formatHealthCost(settings.ritualHealthCost)
                ));
                serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.5f);
                return;
            }
            if (settings.ritualXpLevels > 0) {
                initiator.giveExperienceLevels(-settings.ritualXpLevels);
            }
            if (settings.ritualHealthCost > 0.0f) {
                VoodooDamageHelper.hurt(serverLevel, initiator, serverLevel.damageSources().magic(), settings.ritualHealthCost);
            }
        }

        ItemStack imbuedDoll = new ItemStack(ModItems.dollForTier(tier));
        if (settings.durability > 0) {
            imbuedDoll.set(DataComponents.MAX_DAMAGE, settings.durability);
        }
        this.pedestalItem = imbuedDoll;

        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 24, 0.30, 0.35, 0.30, 0.06);
        serverLevel.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 30, 0.45, 0.45, 0.45, 0.40);
        serverLevel.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 16, 0.25, 0.30, 0.25, 0.04);
        serverLevel.playSound((Player) null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.90f, 0.85f);
        serverLevel.playSound((Player) null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.90f);

        if (tier == VoodooTier.ABYSSAL) {
            spawnCosmeticLightning(serverLevel, cx, pos.getY() + 1.0, cz);
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 32, 0.40, 0.50, 0.40, 0.12);
        }

        if (initiator != null) {
            sendActionBar(initiator, Component.translatable("message.voodoocraft.altar.awakened", imbuedDoll.getHoverName()));
            VoodooDamageHelper.awardAdvancement(initiator, "first_doll");
            if (tier == VoodooTier.ABYSSAL) {
                VoodooDamageHelper.awardAdvancement(initiator, "abyssal_doll");
            }
        }
    }

    private void completeBind(
            ServerLevel serverLevel,
            BlockPos pos,
            ServerPlayer initiator,
            double cx,
            double cy,
            double cz
    ) {
        boolean isDoll = this.pedestalItem.getItem() instanceof VoodooDollItem;
        boolean isWard = this.pedestalItem.getItem() instanceof VoodooWardItem;
        if ((!isDoll && !isWard) || this.pendingTarget == null) {
            return;
        }
        BoundTarget stamped = this.initiatorUuid != null
                ? this.pendingTarget.withOwner(this.initiatorUuid)
                : this.pendingTarget;
        if (isDoll) {
            VoodooDollItem.setBoundTarget(this.pedestalItem, stamped);
        } else {
            VoodooWardItem.setBoundTarget(this.pedestalItem, stamped);
        }

        serverLevel.sendParticles(ParticleTypes.SOUL, cx, cy, cz, 20, 0.30, 0.35, 0.30, 0.05);
        serverLevel.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 24, 0.35, 0.35, 0.35, 0.05);
        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 24, 0.30, 0.35, 0.30, 0.08);
        serverLevel.playSound((Player) null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.BLOCKS, 0.95f, 0.80f);
        serverLevel.playSound((Player) null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.80f, 1.10f);

        if (initiator != null) {
            sendActionBar(initiator, Component.translatable(
                    "message.voodoocraft.bind.success",
                    this.pedestalItem.getHoverName(),
                    stamped.targetName()
            ));
            if (isDoll) {
                VoodooDamageHelper.awardAdvancement(initiator, "bind_doll");
            }
        }
    }

    private void completeCleanse(
            ServerLevel serverLevel,
            BlockPos pos,
            ServerPlayer initiator,
            double cx,
            double cy,
            double cz
    ) {
        boolean isDoll = this.pedestalItem.getItem() instanceof VoodooDollItem;
        boolean isWard = this.pedestalItem.getItem() instanceof VoodooWardItem;
        if (!isDoll && !isWard) {
            return;
        }
        if (isDoll) {
            RitualDollData ritualData = VoodooDollItem.getRitualData(this.pedestalItem);
            if (ritualData != null && ritualData.isSoulLink() && ritualData.linkGroupId().isPresent()
                    && serverLevel.getServer() != null) {
                SoulLinkManager.severGroupById(serverLevel.getServer(), ritualData.linkGroupId().get());
            }
            VoodooDollItem.clearBoundTarget(this.pedestalItem);
            VoodooDollItem.clearRitualData(this.pedestalItem);
        } else {
            VoodooWardItem.clearBoundTarget(this.pedestalItem);
        }

        serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 24, 0.35, 0.35, 0.35, 0.06);
        serverLevel.sendParticles(ParticleTypes.SPLASH, cx, cy, cz, 30, 0.35, 0.30, 0.35, 0.12);
        serverLevel.sendParticles(ParticleTypes.GLOW, cx, cy, cz, 16, 0.30, 0.30, 0.30, 0.04);
        serverLevel.playSound((Player) null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.25f);
        serverLevel.playSound((Player) null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.85f, 1.10f);

        if (initiator != null) {
            sendActionBar(initiator, Component.translatable(
                    "message.voodoocraft.cleanse.success",
                    this.pedestalItem.getHoverName()
            ));
            if (isDoll) {
                VoodooDamageHelper.awardAdvancement(initiator, "cleanse_doll");
            }
        }
    }

    private void completeEternalInfusion(
            ServerLevel serverLevel,
            BlockPos pos,
            ServerPlayer initiator,
            double cx,
            double cy,
            double cz
    ) {
        if (!(this.pedestalItem.getItem() instanceof VoodooDollItem)) {
            return;
        }
        VoodooDollItem.setEternal(this.pedestalItem);
        RitualDollData ritualData = VoodooDollItem.getRitualData(this.pedestalItem);
        if (ritualData != null && ritualData.isSoulLink() && ritualData.linkGroupId().isPresent()
                && serverLevel.getServer() != null) {
            SoulLinkManager.markGroupPermanent(serverLevel.getServer(), ritualData.linkGroupId().get());
        }

        spawnCosmeticLightning(serverLevel, cx, pos.getY() + 1.0, cz);
        serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 32, 0.40, 0.45, 0.40, 0.08);
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, 40, 0.35, 0.45, 0.35, 0.25);
        serverLevel.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 28, 0.45, 0.45, 0.45, 0.45);
        serverLevel.playSound((Player) null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 1.10f);
        serverLevel.playSound((Player) null, pos, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.75f, 1.05f);

        if (initiator != null) {
            sendActionBar(initiator, Component.translatable(
                    "message.voodoocraft.altar.eternal_complete",
                    this.pedestalItem.getHoverName()
            ));
        }
    }

    private ServerPlayer findInitiator(ServerLevel serverLevel) {
        if (this.initiatorUuid == null || serverLevel.getServer() == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.initiatorUuid);
    }

    private static void spawnCosmeticLightning(ServerLevel serverLevel, double x, double y, double z) {
        //? if >=26.2 {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(serverLevel, EntitySpawnReason.TRIGGERED);
        //?} else if >=1.21.2 {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel, EntitySpawnReason.TRIGGERED);
        *///?} else {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
        *///?}
        if (bolt != null) {
            bolt.setPos(x, y, z);
            bolt.setVisualOnly(true);
            serverLevel.addFreshEntity(bolt);
        }
    }

    static String formatHealthCost(float healthCost) {
        if (Math.abs(healthCost - Math.round(healthCost)) < 0.001f) {
            return Integer.toString(Math.round(healthCost));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", healthCost);
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        onAltarRemoved(this.level, pos);
    }
    //?}

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.pedestalItem.isEmpty()) {
            output.store("PedestalItem", ItemStack.OPTIONAL_CODEC, this.pedestalItem);
        }
        if (!this.offeredSouls.isEmpty()) {
            output.store("OfferedSouls", BoundTarget.CODEC.listOf(), List.copyOf(this.offeredSouls));
        }
        if (!this.offeredItems.isEmpty()) {
            output.store("OfferedItems", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(this.offeredItems));
        }
        if (this.pendingTarget != null) {
            output.store("PendingTarget", BoundTarget.CODEC, this.pendingTarget);
        }
        output.putString("RitualType", this.ritualType.id());
        output.putInt("RitualTicks", this.ritualTicks);
        output.putInt("RitualTotalTicks", this.ritualTotalTicks);
        output.putInt("RitualCircleTier", this.ritualCircleTier);
        output.putInt("RitualXpCost", this.ritualXpCost);
        output.putFloat("RitualHealthCost", this.ritualHealthCost);
        output.putInt("PreviewCircleTier", this.previewCircleTier);
        if (this.initiatorUuid != null) {
            output.store("InitiatorUuid", UUIDUtil.CODEC, this.initiatorUuid);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.pedestalItem = input.read("PedestalItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.offeredSouls.clear();
        input.read("OfferedSouls", BoundTarget.CODEC.listOf()).ifPresent(this.offeredSouls::addAll);
        this.offeredItems.clear();
        input.read("OfferedItems", ItemStack.OPTIONAL_CODEC.listOf()).ifPresent(this.offeredItems::addAll);
        ensureOfferedItemsAligned();
        this.pendingTarget = input.read("PendingTarget", BoundTarget.CODEC).orElse(null);
        this.ritualType = RitualType.fromId(input.getStringOr("RitualType", "none"));
        this.ritualTicks = input.getIntOr("RitualTicks", 0);
        this.ritualTotalTicks = input.getIntOr("RitualTotalTicks", 0);
        this.ritualCircleTier = input.getIntOr("RitualCircleTier", 0);
        this.ritualXpCost = input.getIntOr("RitualXpCost", 0);
        this.ritualHealthCost = input.getFloatOr("RitualHealthCost", 0.0f);
        this.previewCircleTier = Math.clamp(input.getIntOr("PreviewCircleTier", 0), 0, 3);
        this.initiatorUuid = input.read("InitiatorUuid", UUIDUtil.CODEC).orElse(null);
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.pedestalItem.isEmpty()) {
            tag.put("PedestalItem", this.pedestalItem.saveOptional(registries));
        }
        if (!this.offeredSouls.isEmpty()) {
            ListTag soulList = new ListTag();
            for (BoundTarget soul : this.offeredSouls) {
                BoundTarget.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), soul)
                        .result()
                        .ifPresent(soulList::add);
            }
            tag.put("OfferedSouls", soulList);
        }
        if (!this.offeredItems.isEmpty()) {
            ListTag itemList = new ListTag();
            for (ItemStack item : this.offeredItems) {
                itemList.add(item.saveOptional(registries));
            }
            tag.put("OfferedItems", itemList);
        }
        if (this.pendingTarget != null) {
            BoundTarget.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.pendingTarget)
                    .result()
                    .ifPresent(encoded -> tag.put("PendingTarget", encoded));
        }
        tag.putString("RitualType", this.ritualType.id());
        tag.putInt("RitualTicks", this.ritualTicks);
        tag.putInt("RitualTotalTicks", this.ritualTotalTicks);
        tag.putInt("RitualCircleTier", this.ritualCircleTier);
        tag.putInt("RitualXpCost", this.ritualXpCost);
        tag.putFloat("RitualHealthCost", this.ritualHealthCost);
        tag.putInt("PreviewCircleTier", this.previewCircleTier);
        if (this.initiatorUuid != null) {
            tag.putUUID("InitiatorUuid", this.initiatorUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("PedestalItem", Tag.TAG_COMPOUND)) {
            this.pedestalItem = ItemStack.parseOptional(registries, tag.getCompound("PedestalItem"));
        } else {
            this.pedestalItem = ItemStack.EMPTY;
        }
        this.offeredSouls.clear();
        if (tag.contains("OfferedSouls", Tag.TAG_LIST)) {
            ListTag soulList = tag.getList("OfferedSouls", Tag.TAG_COMPOUND);
            for (int i = 0; i < soulList.size(); i++) {
                BoundTarget.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), soulList.get(i))
                        .result()
                        .ifPresent(this.offeredSouls::add);
            }
        }
        this.offeredItems.clear();
        if (tag.contains("OfferedItems", Tag.TAG_LIST)) {
            ListTag itemList = tag.getList("OfferedItems", Tag.TAG_COMPOUND);
            for (int i = 0; i < itemList.size(); i++) {
                this.offeredItems.add(ItemStack.parseOptional(registries, itemList.getCompound(i)));
            }
        }
        ensureOfferedItemsAligned();
        if (tag.contains("PendingTarget")) {
            this.pendingTarget = BoundTarget.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("PendingTarget"))
                    .result()
                    .orElse(null);
        } else {
            this.pendingTarget = null;
        }
        this.ritualType = RitualType.fromId(tag.getString("RitualType"));
        this.ritualTicks = tag.getInt("RitualTicks");
        this.ritualTotalTicks = tag.getInt("RitualTotalTicks");
        this.ritualCircleTier = tag.getInt("RitualCircleTier");
        this.ritualXpCost = tag.getInt("RitualXpCost");
        this.ritualHealthCost = tag.getFloat("RitualHealthCost");
        this.previewCircleTier = Math.clamp(tag.getInt("PreviewCircleTier"), 0, 3);
        this.initiatorUuid = tag.hasUUID("InitiatorUuid") ? tag.getUUID("InitiatorUuid") : null;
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
