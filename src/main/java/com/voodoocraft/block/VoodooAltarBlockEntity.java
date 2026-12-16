package com.voodoocraft.block;

import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.item.RawEffigyItem;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.util.VoodooDamageHelper;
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
/*import net.minecraft.nbt.NbtOps;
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
//? if >=1.21.5 {
import net.minecraft.world.Containers;
//?}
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
 * Holds a single pedestal offering and drives in-world Imbuement, Binding, Cleansing,
 * and Eternal Nether Star Infusion rituals.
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
        NONE("none"),
        IMBUE("imbue"),
        BIND("bind"),
        CLEANSE("cleanse"),
        INFUSE_ETERNAL("infuse_eternal");

        private final String id;

        RitualType(String id) {
            this.id = id;
        }

        public String id() {
            return this.id;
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
    private BoundTarget pendingTarget;
    private RitualType ritualType = RitualType.NONE;
    private int ritualTicks;
    private int ritualTotalTicks;
    private UUID initiatorUuid;
    private int clientBobTicks;

    public VoodooAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.voodooAltar(), pos, state);
    }

    public static boolean isBossEntityType(String entityTypeId) {
        return entityTypeId != null && BOSS_ENTITY_IDS.contains(entityTypeId);
    }

    public static void sendActionBar(Player player, Component message) {
        //? if >=26.1 {
        player.sendOverlayMessage(message);
        //?} else {
        /*player.displayClientMessage(message, true);
        *///?}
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

    public ItemStack takePedestalItem() {
        ItemStack taken = this.pedestalItem.copy();
        this.pedestalItem = ItemStack.EMPTY;
        resetRitual();
        syncToClients();
        return taken;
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
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    public void startBindRitual(Player initiator, BoundTarget target) {
        this.ritualType = RitualType.BIND;
        this.ritualTicks = 0;
        this.ritualTotalTicks = BIND_TICKS;
        this.initiatorUuid = initiator.getUUID();
        this.pendingTarget = target.withOwner(initiator.getUUID());
        syncToClients();
    }

    public void startCleanseRitual(Player initiator) {
        this.ritualType = RitualType.CLEANSE;
        this.ritualTicks = 0;
        this.ritualTotalTicks = CLEANSE_TICKS;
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
        this.initiatorUuid = player.getUUID();
        this.pendingTarget = null;
        syncToClients();
    }

    private void resetRitual() {
        this.ritualType = RitualType.NONE;
        this.ritualTicks = 0;
        this.ritualTotalTicks = 0;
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

    public static void clientTick(Level level, BlockPos pos, BlockState state, VoodooAltarBlockEntity altar) {
        altar.clientBobTicks++;
        if (altar.isRitualActive()) {
            altar.ritualTicks = Math.min(altar.ritualTicks + 1, altar.ritualTotalTicks);
            spawnClientRitualParticles(level, pos, altar);
        } else if (altar.hasPedestalItem() && altar.clientBobTicks % 18 == 0) {
            double cx = pos.getX() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.35;
            double cy = pos.getY() + 1.05 + level.getRandom().nextDouble() * 0.15;
            double cz = pos.getZ() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.35;
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 0.0, 0.015, 0.0);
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
        if (!(level instanceof ServerLevel serverLevel) || !altar.isRitualActive()) {
            return;
        }
        if (altar.pedestalItem.isEmpty()) {
            altar.resetRitual();
            altar.syncToClients();
            return;
        }

        altar.ritualTicks++;
        if (altar.ritualTicks % 10 == 0 && altar.ritualTicks < altar.ritualTotalTicks) {
            float progress = altar.getRitualProgress(0.0f);
            float pitch = 0.70f + progress * 0.65f;
            if (altar.ritualType == RitualType.INFUSE_ETERNAL) {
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
            default -> {
            }
        }

        resetRitual();
        syncToClients();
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
            VoodooDollItem.clearBoundTarget(this.pedestalItem);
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
        if (this.level != null && !this.pedestalItem.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.pedestalItem.copy());
            this.pedestalItem = ItemStack.EMPTY;
        }
    }
    //?}

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.pedestalItem.isEmpty()) {
            output.store("PedestalItem", ItemStack.OPTIONAL_CODEC, this.pedestalItem);
        }
        if (this.pendingTarget != null) {
            output.store("PendingTarget", BoundTarget.CODEC, this.pendingTarget);
        }
        output.putString("RitualType", this.ritualType.id());
        output.putInt("RitualTicks", this.ritualTicks);
        output.putInt("RitualTotalTicks", this.ritualTotalTicks);
        if (this.initiatorUuid != null) {
            output.store("InitiatorUuid", UUIDUtil.CODEC, this.initiatorUuid);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.pedestalItem = input.read("PedestalItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.pendingTarget = input.read("PendingTarget", BoundTarget.CODEC).orElse(null);
        this.ritualType = RitualType.fromId(input.getStringOr("RitualType", "none"));
        this.ritualTicks = input.getIntOr("RitualTicks", 0);
        this.ritualTotalTicks = input.getIntOr("RitualTotalTicks", 0);
        this.initiatorUuid = input.read("InitiatorUuid", UUIDUtil.CODEC).orElse(null);
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.pedestalItem.isEmpty()) {
            tag.put("PedestalItem", this.pedestalItem.saveOptional(registries));
        }
        if (this.pendingTarget != null) {
            BoundTarget.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.pendingTarget)
                    .result()
                    .ifPresent(encoded -> tag.put("PendingTarget", encoded));
        }
        tag.putString("RitualType", this.ritualType.id());
        tag.putInt("RitualTicks", this.ritualTicks);
        tag.putInt("RitualTotalTicks", this.ritualTotalTicks);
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
