package com.voodoocraft.ritual;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.block.WardTableBlockEntity;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.data.SoulLinkSavedData;
import com.voodoocraft.data.SoulLinkSavedData.SoulLinkGroup;
import com.voodoocraft.data.SoulLinkSavedData.SoulMember;
import com.voodoocraft.engine.VoodooCurseType;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.engine.VoodooWorldEngine;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.util.IdUtil;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages server-wide Soul Link groups persisted in {@link SoulLinkSavedData}.
 * Shares maximum health (elevating peers to the highest member's natural max health via a
 * permanent {@link AttributeModifier} on {@link Attributes#MAX_HEALTH}), performs recursion-free
 * delta health synchronization, enforces unloaded-source anti-exploit damping, and propagates
 * shared death (allowing Totems of Undying to defy death and shatter the link).
 */
public final class SoulLinkManager {

    //? if >=1.21.11 {
    private static final Identifier SOUL_LINK_MODIFIER_ID = IdUtil.of("soul_link_health");
    private static final Identifier SOUL_LINK_ABSORPTION_MODIFIER_ID = IdUtil.of("soul_link_absorption");
    //?} else {
    /*private static final ResourceLocation SOUL_LINK_MODIFIER_ID = IdUtil.of("soul_link_health");
    private static final ResourceLocation SOUL_LINK_ABSORPTION_MODIFIER_ID = IdUtil.of("soul_link_absorption");
    *///?}

    public enum VesselCheckResult {
        ALIVE,
        SHATTERED,
        MISSING
    }

    private record BlockVesselRef(ResourceKey<Level> dimension, BlockPos pos) {
    }

    private static final Set<UUID> PROPAGATING_GROUPS = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> DORMANT_UNLOADED_GROUPS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, BlockVesselRef> BLOCK_VESSELS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> MISSING_VESSEL_STRIKES = new ConcurrentHashMap<>();
    private static final long VESSEL_DRAIN_INTERVAL_TICKS = 100L; // 1 durability every 5s

    private SoulLinkManager() {
    }

    public static boolean isGroupActive(@Nullable MinecraftServer server, @Nullable UUID groupId) {
        if (server == null || groupId == null) {
            return false;
        }
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        for (SoulLinkGroup group : data.getGroups()) {
            if (groupId.equals(group.groupId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Suppresses per-tick Soul-Link HP mirroring for {@code groupId} while a Soul-Link Voodoo Doll
     * dispatches a curse across all linked souls simultaneously (preventing N-times damage stacking).
     */
    public static void runBatchWithoutMirroring(@Nullable UUID groupId, Runnable action) {
        if (groupId == null) {
            action.run();
            return;
        }
        boolean added = PROPAGATING_GROUPS.add(groupId);
        try {
            action.run();
        } finally {
            if (added) {
                PROPAGATING_GROUPS.remove(groupId);
            }
        }
    }

    /**
     * Re-anchors a Soul-Link group's shared HP after a multi-target Soul-Link Doll curse batch,
     * immediately propagating shared death if any linked member died or syncing to the lowest
     * surviving HP without multiplying damage.
     */
    public static void reanchorGroupAfterBatch(@Nullable MinecraftServer server, @Nullable UUID groupId) {
        if (server == null || groupId == null) {
            return;
        }
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        SoulLinkGroup group = null;
        for (SoulLinkGroup g : data.getGroups()) {
            if (groupId.equals(g.groupId)) {
                group = g;
                break;
            }
        }
        if (group == null) {
            return;
        }
        List<LivingEntity> loadedAlive = new ArrayList<>();
        LivingEntity dead = null;
        for (SoulMember member : group.members) {
            LivingEntity entity = resolveLivingEntity(server, member.entityUuid());
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            if (!entity.isAlive() || entity.isDeadOrDying()) {
                dead = entity;
                break;
            }
            loadedAlive.add(entity);
        }
        if (dead != null) {
            propagateSharedDeath(server, data, group, dead);
            return;
        }
        if (loadedAlive.isEmpty()) {
            return;
        }
        float lowestHp = Float.MAX_VALUE;
        for (LivingEntity entity : loadedAlive) {
            lowestHp = Math.min(lowestHp, entity.getHealth());
        }
        if (lowestHp <= 0.0f) {
            propagateSharedDeath(server, data, group, loadedAlive.get(0));
            return;
        }
        group.lastSyncedHealth = lowestHp;
        data.markDirty();
        for (LivingEntity entity : loadedAlive) {
            float clamped = Math.min(entity.getMaxHealth(), lowestHp);
            if (Math.abs(entity.getHealth() - clamped) > 0.005f) {
                entity.setHealth(clamped);
            }
        }
    }

    /**
     * Immediately strips stale Soul-Link {@link RitualDollData} from any matching Voodoo Doll across
     * online player inventories/cursors, tracked Ward Tables &amp; Altars, and dropped world items.
     */
    public static void scrubSoulLinkDolls(@Nullable MinecraftServer server, @Nullable UUID groupId) {
        if (server == null || groupId == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean modified = false;
            Inventory inv = player.getInventory();
            int size = inv.getContainerSize();
            for (int i = 0; i < size; i++) {
                ItemStack stack = inv.getItem(i);
                if (matchesSoulLinkDoll(stack, groupId)) {
                    VoodooDollItem.clearRitualData(stack);
                    modified = true;
                }
            }
            ItemStack offhand = player.getOffhandItem();
            if (matchesSoulLinkDoll(offhand, groupId)) {
                VoodooDollItem.clearRitualData(offhand);
                modified = true;
            }
            if (player.containerMenu != null) {
                ItemStack carried = player.containerMenu.getCarried();
                if (matchesSoulLinkDoll(carried, groupId)) {
                    VoodooDollItem.clearRitualData(carried);
                    modified = true;
                }
            }
            if (modified) {
                inv.setChanged();
                player.inventoryMenu.broadcastChanges();
            }
        }

        BlockVesselRef ref = BLOCK_VESSELS.get(groupId);
        if (ref != null) {
            ServerLevel vesselLevel = server.getLevel(ref.dimension());
            if (vesselLevel != null && vesselLevel.isLoaded(ref.pos())) {
                BlockEntity be = vesselLevel.getBlockEntity(ref.pos());
                if (be instanceof WardTableBlockEntity table) {
                    table.clearSoulLinkDoll(groupId);
                } else if (be instanceof VoodooAltarBlockEntity altar) {
                    altar.clearPedestalSoulLinkDoll(groupId);
                }
            }
        }

        VoodooWorldEngine.scrubDroppedSoulLinkDolls(groupId);
    }

    public static void reportBlockVessel(@Nullable UUID groupId, @Nullable ResourceKey<Level> dimension,
                                         @Nullable BlockPos pos) {
        if (groupId != null && dimension != null && pos != null) {
            BLOCK_VESSELS.put(groupId, new BlockVesselRef(dimension, pos.immutable()));
        }
    }

    public static void markGroupPermanent(@Nullable MinecraftServer server, @Nullable UUID groupId) {
        if (server == null || groupId == null) {
            return;
        }
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        for (SoulLinkGroup group : data.getGroups()) {
            if (groupId.equals(group.groupId)) {
                group.permanent = true;
                group.expiresAtGameTime = -1L;
                data.markDirty();
                return;
            }
        }
    }

    public static boolean severGroupById(@Nullable MinecraftServer server, @Nullable UUID groupId) {
        if (server == null || groupId == null) {
            return false;
        }
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        for (SoulLinkGroup group : data.getGroups()) {
            if (groupId.equals(group.groupId)) {
                dissolveGroupGracefully(server, data, group, null, null);
                return true;
            }
        }
        return false;
    }

    /**
     * Resolves a {@link LivingEntity} by UUID across online players and all loaded dimensions.
     */
    @Nullable
    public static LivingEntity resolveLivingEntity(@Nullable MinecraftServer server, @Nullable UUID entityUuid) {
        if (server == null || entityUuid == null) {
            return null;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(entityUuid);
        if (player != null) {
            return player;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entityUuid);
            if (entity instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    /**
     * Returns {@code true} if {@code entityUuid} currently belongs to any active Soul Link group.
     */
    public static boolean hasActiveSoulLink(@Nullable MinecraftServer server, @Nullable UUID entityUuid) {
        if (server == null || entityUuid == null) {
            return false;
        }
        return SoulLinkSavedData.get(server).findGroupContaining(entityUuid) != null;
    }

    /**
     * Forges a new Soul Link across 2 or more distinct alive targets.
     *
     * @return {@code true} if the Soul Link was successfully created.
     */
    public static boolean createSoulLink(ServerLevel altarLevel, BlockPos altarPos,
                                         @Nullable ServerPlayer initiator,
                                         List<BoundTarget> souls, boolean permanent) {
        return createSoulLink(altarLevel, altarPos, initiator, souls, permanent, null, false);
    }

    /**
     * Forges a new Soul Link across 2 or more distinct alive targets, optionally bound to a
     * physical Soul-Link Voodoo Doll identified by {@code explicitGroupId}.
     */
    public static boolean createSoulLink(ServerLevel altarLevel, BlockPos altarPos,
                                         @Nullable ServerPlayer initiator,
                                         List<BoundTarget> souls, boolean permanent,
                                         @Nullable UUID explicitGroupId, boolean vesselBound) {
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enableSoulLink) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.altar.ritual_disabled")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        if (souls == null || souls.size() < 2) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.altar.need_souls", 2)
                                .withStyle(ChatFormatting.YELLOW));
            }
            return false;
        }

        Map<UUID, LivingEntity> resolved = new LinkedHashMap<>();
        int maxSouls = Math.max(2, config.soulLinkMaxSouls);
        for (BoundTarget spec : souls) {
            if (spec == null || resolved.size() >= maxSouls) {
                continue;
            }
            if (resolved.containsKey(spec.targetUuid())) {
                continue;
            }
            LivingEntity entity = resolveLivingEntity(server, spec.targetUuid());
            if (entity == null || !entity.isAlive() || entity.isDeadOrDying() || entity.isRemoved()) {
                continue;
            }
            if (entity instanceof Player && !config.allowPvpPlayers
                    && (initiator == null || !entity.getUUID().equals(initiator.getUUID()))) {
                if (initiator != null) {
                    VoodooEffectDispatcher.sendOverlay(initiator,
                            Component.translatable("message.voodoocraft.taglock.invalid_target")
                                    .withStyle(ChatFormatting.RED));
                }
                return false;
            }
            resolved.put(entity.getUUID(), entity);
        }

        if (resolved.size() < 2) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.curse.target_not_found")
                                .withStyle(ChatFormatting.GRAY));
            }
            return false;
        }

        // Ward deflection check on every target except the initiator themselves
        for (LivingEntity target : resolved.values()) {
            if (initiator != null && target.getUUID().equals(initiator.getUUID())) {
                continue;
            }
            if (VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, target, initiator, VoodooCurseType.SOUL_LINK)) {
                return false;
            }
        }

        // Detach any prior Soul Link membership cleanly before measuring natural max health
        for (UUID uuid : resolved.keySet()) {
            detachEntityFromExistingGroup(server, uuid);
        }

        List<SoulMember> members = new ArrayList<>(resolved.size());
        double highestBaseMax = 1.0;
        LivingEntity sourceContributor = null;
        boolean containsBoss = false;

        for (LivingEntity target : resolved.values()) {
            removeHealthModifier(target);
            double naturalMax = Math.max(1.0, target.getMaxHealth());
            boolean isPlayer = target instanceof Player;
            boolean isBoss = VoodooDamageHelper.isBoss(target);
            if (isBoss) {
                containsBoss = true;
            }
            members.add(new SoulMember(
                    target.getUUID(),
                    target.getName().getString(),
                    isPlayer,
                    isBoss,
                    naturalMax
            ));
            if (sourceContributor == null || naturalMax > highestBaseMax) {
                highestBaseMax = naturalMax;
                sourceContributor = target;
            }
        }

        double sharedMax = config.maxSoulLinkHealthCap > 0.0f
                ? Math.min(highestBaseMax, config.maxSoulLinkHealthCap)
                : highestBaseMax;
        sharedMax = Math.max(1.0, sharedMax);

        for (LivingEntity target : resolved.values()) {
            ensureHealthModifier(target, sharedMax);
        }

        float contributorHp = sourceContributor != null ? sourceContributor.getHealth() : (float) sharedMax;
        float initialSharedHealth = Math.max(1.0f, Math.min((float) sharedMax, contributorHp));
        float initialSharedAbsorption = 0.0f;
        for (LivingEntity target : resolved.values()) {
            initialSharedAbsorption = Math.max(initialSharedAbsorption, Math.max(0.0f, target.getAbsorptionAmount()));
        }
        for (LivingEntity target : resolved.values()) {
            float clamped = Math.min(target.getMaxHealth(), initialSharedHealth);
            target.setHealth(Math.max(1.0f, clamped));
            if (initialSharedAbsorption > 0.0f) {
                ensureAbsorptionCapacity(target, initialSharedAbsorption);
                target.setAbsorptionAmount(initialSharedAbsorption);
            }
        }

        boolean isPermanent = permanent && config.allowNetherStarPermanentSoulLink;
        long now = server.overworld().getGameTime();
        long durationTicks = containsBoss ? config.soulLinkBossDurationTicks : config.soulLinkDurationTicks;
        // Vessel-bound Soul-Link dolls live as long as the doll retains durability (or forever if Eternal)
        long expiresAt = (isPermanent || vesselBound) ? -1L : (now + durationTicks);

        UUID groupId = explicitGroupId != null ? explicitGroupId : UUID.randomUUID();
        SoulLinkGroup group = new SoulLinkGroup(
                groupId,
                members,
                sharedMax,
                initialSharedHealth,
                initialSharedAbsorption,
                expiresAt,
                isPermanent,
                containsBoss,
                vesselBound,
                sourceContributor != null ? sourceContributor.getUUID() : null
        );
        SoulLinkSavedData.get(server).addGroup(group);
        if (vesselBound) {
            reportBlockVessel(groupId, altarLevel.dimension(), altarPos);
            MISSING_VESSEL_STRIKES.remove(groupId);
        }

        // Altar VFX & SFX
        altarLevel.playSound(null, altarPos.getX() + 0.5, altarPos.getY() + 0.5, altarPos.getZ() + 0.5,
                SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 0.9f);
        altarLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                altarPos.getX() + 0.5, altarPos.getY() + 1.1, altarPos.getZ() + 0.5,
                28, 0.5, 0.6, 0.5, 0.05);
        altarLevel.sendParticles(ParticleTypes.END_ROD,
                altarPos.getX() + 0.5, altarPos.getY() + 1.1, altarPos.getZ() + 0.5,
                20, 0.45, 0.6, 0.45, 0.08);

        String maxHpText = formatHealthValue(sharedMax);
        long durationSeconds = Math.max(1L, durationTicks / 20L);
        Component createdMessage = isPermanent
                ? Component.translatable("message.voodoocraft.ritual.soul_link.created_permanent",
                        members.size(), maxHpText)
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                : Component.translatable("message.voodoocraft.ritual.soul_link.created",
                        members.size(), maxHpText, durationSeconds)
                        .withStyle(ChatFormatting.AQUA);

        Set<UUID> notified = new HashSet<>();
        for (LivingEntity target : resolved.values()) {
            if (target.level() instanceof ServerLevel tLevel) {
                tLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9f, 1.1f);
                tLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        18, 0.35, 0.5, 0.35, 0.05);
                tLevel.sendParticles(ParticleTypes.SOUL,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        12, 0.3, 0.4, 0.3, 0.03);
            }
            if (target instanceof ServerPlayer sp) {
                VoodooEffectDispatcher.sendOverlay(sp, createdMessage);
                notified.add(sp.getUUID());
            }
        }
        if (initiator != null && !notified.contains(initiator.getUUID())) {
            VoodooEffectDispatcher.sendOverlay(initiator, createdMessage);
        }

        return true;
    }

    /**
     * Severs the active Soul Link containing {@code entityUuid}, restoring natural max health
     * for all loaded members.
     *
     * @return {@code true} if an active Soul Link was found and severed.
     */
    public static boolean severSoulLinkFor(MinecraftServer server, UUID entityUuid, @Nullable ServerPlayer initiator) {
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        SoulLinkGroup group = data.findGroupContaining(entityUuid);
        if (group == null) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.ritual.soul_link.none_active")
                                .withStyle(ChatFormatting.GRAY));
            }
            return false;
        }

        dissolveGroupGracefully(server, data, group,
                Component.translatable("message.voodoocraft.ritual.soul_link.severed")
                        .withStyle(ChatFormatting.AQUA),
                initiator);
        return true;
    }

    /**
     * Per-server-tick update driving expiration, unloaded-source anti-exploit checks,
     * delta health synchronization, and ambient soul link particles.
     */
    public static void tickServer(MinecraftServer server) {
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        List<SoulLinkGroup> groups = data.getGroups();
        if (groups.isEmpty()) {
            return;
        }

        VoodooConfig config = VoodooCraft.getConfig();
        long now = server.overworld().getGameTime();

        for (SoulLinkGroup group : groups) {
            if (PROPAGATING_GROUPS.contains(group.groupId)) {
                continue;
            }
            if (group.members.size() < 2) {
                dissolveGroupGracefully(server, data, group, null, null);
                continue;
            }

            // 1. Expiration check (non-vessel timed links) & Soul-Link Doll durability drain every 5s
            if (!group.permanent && !group.vesselBound && group.expiresAtGameTime > 0L && now >= group.expiresAtGameTime) {
                dissolveGroupGracefully(server, data, group,
                        Component.translatable("message.voodoocraft.ritual.soul_link.expired")
                                .withStyle(ChatFormatting.YELLOW),
                        null);
                continue;
            }
            if (group.vesselBound && now % VESSEL_DRAIN_INTERVAL_TICKS == 0L) {
                VesselCheckResult vesselResult = tickSoulLinkVessel(server, group);
                if (vesselResult == VesselCheckResult.SHATTERED) {
                    dissolveGroupGracefully(server, data, group, null, null);
                    continue;
                }
                if (vesselResult == VesselCheckResult.MISSING) {
                    int strikes = MISSING_VESSEL_STRIKES.merge(group.groupId, 1, Integer::sum);
                    if (strikes >= 2) {
                        dissolveGroupGracefully(server, data, group, null, null);
                        continue;
                    }
                } else {
                    MISSING_VESSEL_STRIKES.remove(group.groupId);
                }
            }

            // 2. Resolve currently loaded members
            Map<UUID, LivingEntity> loadedAlive = new LinkedHashMap<>();
            LivingEntity alreadyDead = null;
            for (SoulMember member : group.members) {
                LivingEntity entity = resolveLivingEntity(server, member.entityUuid());
                if (entity == null || entity.isRemoved()) {
                    continue;
                }
                if (!entity.isAlive() || entity.isDeadOrDying()) {
                    alreadyDead = entity;
                    break;
                }
                loadedAlive.put(member.entityUuid(), entity);
            }

            if (alreadyDead != null) {
                propagateSharedDeath(server, data, group, alreadyDead);
                continue;
            }
            if (loadedAlive.isEmpty()) {
                continue;
            }

            double effectiveMax = config.maxSoulLinkHealthCap > 0.0f
                    ? Math.min(group.sharedMaxHealth, config.maxSoulLinkHealthCap)
                    : group.sharedMaxHealth;
            effectiveMax = Math.max(1.0, effectiveMax);

            // 3. Anti-exploit: if the highest-HP mob contributor is unloaded, suspend bonus max health
            SoulMember sourceMember = group.findMember(group.sourceContributorUuid);
            boolean sourceUnloaded = config.soulLinkRequireSourceLoaded
                    && sourceMember != null
                    && !sourceMember.isPlayer()
                    && !loadedAlive.containsKey(sourceMember.entityUuid());

            if (sourceUnloaded) {
                for (LivingEntity peer : loadedAlive.values()) {
                    removeHealthModifierAndClamp(peer);
                }
                if (DORMANT_UNLOADED_GROUPS.add(group.groupId)) {
                    Component msg = Component.translatable("message.voodoocraft.ritual.soul_link.source_unloaded")
                            .withStyle(ChatFormatting.YELLOW);
                    for (LivingEntity peer : loadedAlive.values()) {
                        if (peer instanceof ServerPlayer sp) {
                            VoodooEffectDispatcher.sendOverlay(sp, msg);
                        }
                    }
                }
                continue;
            }

            // If source mob just reloaded after being dormant, restore modifiers & re-anchor synced HP
            if (DORMANT_UNLOADED_GROUPS.remove(group.groupId)) {
                for (LivingEntity member : loadedAlive.values()) {
                    ensureHealthModifier(member, effectiveMax);
                }
                LivingEntity sourceEntity = sourceMember != null ? loadedAlive.get(sourceMember.entityUuid()) : null;
                float anchorHp = sourceEntity != null
                        ? Math.max(1.0f, Math.min((float) effectiveMax, sourceEntity.getHealth()))
                        : Math.max(1.0f, Math.min((float) effectiveMax, group.lastSyncedHealth));
                group.lastSyncedHealth = anchorHp;
                data.markDirty();
                for (LivingEntity member : loadedAlive.values()) {
                    member.setHealth(Math.min(member.getMaxHealth(), anchorHp));
                }
                continue;
            }

            // 4. Ensure modifier presence & compute delta health + absorption sync (zero recursion)
            for (LivingEntity member : loadedAlive.values()) {
                ensureHealthModifier(member, effectiveMax);
            }

            float prev = Math.min((float) effectiveMax, group.lastSyncedHealth);
            float totalDelta = 0.0f;
            UUID primaryChanger = null;
            float largestAbsDelta = 0.0f;

            for (Map.Entry<UUID, LivingEntity> entry : loadedAlive.entrySet()) {
                float currentHp = entry.getValue().getHealth();
                float diff = currentHp - prev;
                if (Math.abs(diff) > 0.005f) {
                    totalDelta += diff;
                    if (Math.abs(diff) > largestAbsDelta) {
                        largestAbsDelta = Math.abs(diff);
                        primaryChanger = entry.getKey();
                    }
                }
            }

            float prevAbs = Math.max(0.0f, group.lastSyncedAbsorption);
            float totalAbsorptionDelta = 0.0f;
            UUID absorptionChanger = null;
            float largestAbsChange = 0.0f;
            for (Map.Entry<UUID, LivingEntity> entry : loadedAlive.entrySet()) {
                float currentAbs = Math.max(0.0f, entry.getValue().getAbsorptionAmount());
                float absDiff = currentAbs - prevAbs;
                if (Math.abs(absDiff) > 0.005f) {
                    totalAbsorptionDelta += absDiff;
                    if (Math.abs(absDiff) > largestAbsChange) {
                        largestAbsChange = Math.abs(absDiff);
                        absorptionChanger = entry.getKey();
                    }
                }
            }

            boolean hpChanged = Math.abs(totalDelta) > 0.005f;
            boolean absChanged = Math.abs(totalAbsorptionDelta) > 0.005f;
            UUID hurtOriginUuid = primaryChanger != null ? primaryChanger : absorptionChanger;
            boolean anyDamageMirrored = totalDelta < -0.05f || totalAbsorptionDelta < -0.05f;

            if (hpChanged) {
                float nextHealth = Math.max(0.0f, Math.min((float) effectiveMax, prev + totalDelta));
                if (nextHealth <= 0.0f) {
                    LivingEntity triggerEntity = primaryChanger != null
                            ? loadedAlive.get(primaryChanger)
                            : loadedAlive.values().iterator().next();
                    propagateSharedDeath(server, data, group, triggerEntity);
                    continue;
                }

                group.lastSyncedHealth = nextHealth;
                data.markDirty();

                for (Map.Entry<UUID, LivingEntity> entry : loadedAlive.entrySet()) {
                    LivingEntity member = entry.getValue();
                    float targetHp = Math.min(member.getMaxHealth(), nextHealth);
                    if (Math.abs(member.getHealth() - targetHp) > 0.005f) {
                        member.setHealth(targetHp);
                    }
                }
            }

            if (absChanged) {
                float nextAbs = Math.max(0.0f, prevAbs + totalAbsorptionDelta);
                group.lastSyncedAbsorption = nextAbs;
                data.markDirty();

                for (LivingEntity member : loadedAlive.values()) {
                    if (nextAbs > 0.0f) {
                        ensureAbsorptionCapacity(member, nextAbs);
                    } else {
                        removeAbsorptionModifier(member);
                    }
                    if (Math.abs(member.getAbsorptionAmount() - nextAbs) > 0.005f) {
                        member.setAbsorptionAmount(nextAbs);
                    }
                }
            }

            if (hpChanged || absChanged) {
                for (Map.Entry<UUID, LivingEntity> entry : loadedAlive.entrySet()) {
                    if (entry.getKey().equals(hurtOriginUuid)) {
                        continue;
                    }
                    LivingEntity member = entry.getValue();
                    if (!(member.level() instanceof ServerLevel mLevel)) {
                        continue;
                    }
                    if (anyDamageMirrored) {
                        // Broadcast real vanilla damage event so clients get red flash, screen shake & hurt sound!
                        mLevel.broadcastDamageEvent(member, VoodooDamageHelper.magicDamage(mLevel));
                        mLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                member.getX(), member.getY() + member.getBbHeight() * 0.6, member.getZ(),
                                3, 0.25, 0.25, 0.25, 0.04);
                        mLevel.sendParticles(ParticleTypes.SOUL,
                                member.getX(), member.getY() + member.getBbHeight() * 0.5, member.getZ(),
                                4, 0.25, 0.3, 0.25, 0.03);
                    } else if (totalDelta > 0.05f || totalAbsorptionDelta > 0.05f) {
                        mLevel.sendParticles(ParticleTypes.HEART,
                                member.getX(), member.getY() + member.getBbHeight() * 0.8, member.getZ(),
                                3, 0.3, 0.2, 0.3, 0.02);
                    }
                }
            }

            // 5. Ambient soul particles every 40 ticks
            if (now % 40L == 0L) {
                for (LivingEntity member : loadedAlive.values()) {
                    if (member.level() instanceof ServerLevel mLevel) {
                        mLevel.sendParticles(ParticleTypes.SOUL,
                                member.getX(), member.getY() + member.getBbHeight() * 0.6, member.getZ(),
                                3, 0.25, 0.3, 0.25, 0.02);
                        mLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                                member.getX(), member.getY() + member.getBbHeight() * 0.4, member.getZ(),
                                2, 0.25, 0.25, 0.25, 0.01);
                        if (group.containsBoss) {
                            mLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                                    member.getX(), member.getY() + member.getBbHeight() * 0.5, member.getZ(),
                                    4, 0.3, 0.4, 0.3, 0.05);
                        }
                    }
                }
            }
        }
    }

    /**
     * Called from {@code LivingEntityDeathMixin} and {@code PlayerDropMixin} when any living entity dies.
     */
    public static void onLivingEntityDeath(ServerLevel level, LivingEntity deadEntity) {
        if (deadEntity == null || level.getServer() == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        SoulLinkGroup group = data.findGroupContaining(deadEntity.getUUID());
        if (group == null) {
            return;
        }
        propagateSharedDeath(server, data, group, deadEntity);
    }

    private static void propagateSharedDeath(MinecraftServer server, SoulLinkSavedData data,
                                             SoulLinkGroup group, @Nullable LivingEntity primaryDead) {
        if (!PROPAGATING_GROUPS.add(group.groupId)) {
            return;
        }
        try {
            data.removeGroup(group.groupId);
            DORMANT_UNLOADED_GROUPS.remove(group.groupId);
            scrubSoulLinkDolls(server, group.groupId);
            BLOCK_VESSELS.remove(group.groupId);
            MISSING_VESSEL_STRIKES.remove(group.groupId);

            UUID primaryUuid = primaryDead != null ? primaryDead.getUUID() : null;
            if (primaryDead != null) {
                removeHealthModifier(primaryDead);
            }

            Component sharedDeathMsg = Component.translatable("message.voodoocraft.ritual.soul_link.death_shared")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);

            for (SoulMember member : List.copyOf(group.members)) {
                if (member.entityUuid().equals(primaryUuid)) {
                    continue;
                }
                LivingEntity peer = resolveLivingEntity(server, member.entityUuid());
                if (peer == null || peer.isRemoved()) {
                    continue;
                }
                removeHealthModifier(peer);
                if (!peer.isAlive() || peer.isDeadOrDying()) {
                    continue;
                }
                if (peer.level() instanceof ServerLevel peerLevel) {
                    peerLevel.playSound(null, peer.getX(), peer.getY(), peer.getZ(),
                            SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.6f);
                    peerLevel.sendParticles(ParticleTypes.SOUL,
                            peer.getX(), peer.getY() + peer.getBbHeight() * 0.5, peer.getZ(),
                            16, 0.4, 0.5, 0.4, 0.05);
                    if (peer instanceof ServerPlayer sp) {
                        VoodooEffectDispatcher.sendOverlay(sp, sharedDeathMsg);
                    }
                    boolean died = VoodooDamageHelper.killEntityForSoulLink(peerLevel, peer);

                    if (!died && peer.isAlive() && !peer.isDeadOrDying()) {
                        // Survived lethal shared death (e.g., Totem of Undying popped)
                        if (peer.getHealth() > peer.getMaxHealth()) {
                            peer.setHealth(peer.getMaxHealth());
                        }
                        if (peer instanceof ServerPlayer sp) {
                            VoodooEffectDispatcher.sendOverlay(sp,
                                    Component.translatable("message.voodoocraft.ritual.soul_link.totem_saved")
                                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        }
                    }
                }
            }
        } finally {
            PROPAGATING_GROUPS.remove(group.groupId);
        }
    }

    private static void detachEntityFromExistingGroup(MinecraftServer server, UUID entityUuid) {
        SoulLinkSavedData data = SoulLinkSavedData.get(server);
        SoulLinkGroup existing = data.findGroupContaining(entityUuid);
        if (existing == null) {
            return;
        }
        LivingEntity entity = resolveLivingEntity(server, entityUuid);
        if (entity != null) {
            removeHealthModifierAndClamp(entity);
        }
        existing.removeMember(entityUuid);
        if (existing.members.size() < 2) {
            dissolveGroupGracefully(server, data, existing,
                    Component.translatable("message.voodoocraft.ritual.soul_link.severed")
                            .withStyle(ChatFormatting.YELLOW),
                    null);
        } else {
            data.markDirty();
        }
    }

    private static void dissolveGroupGracefully(MinecraftServer server, SoulLinkSavedData data,
                                                SoulLinkGroup group, @Nullable Component message,
                                                @Nullable ServerPlayer extraRecipient) {
        data.removeGroup(group.groupId);
        DORMANT_UNLOADED_GROUPS.remove(group.groupId);
        scrubSoulLinkDolls(server, group.groupId);
        BLOCK_VESSELS.remove(group.groupId);
        MISSING_VESSEL_STRIKES.remove(group.groupId);

        Set<UUID> notified = new HashSet<>();
        for (SoulMember member : group.members) {
            LivingEntity entity = resolveLivingEntity(server, member.entityUuid());
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            removeHealthModifierAndClamp(entity);
            if (entity.level() instanceof ServerLevel mLevel) {
                mLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.1f);
                mLevel.sendParticles(ParticleTypes.END_ROD,
                        entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                        10, 0.3, 0.4, 0.3, 0.04);
            }
            if (message != null && entity instanceof ServerPlayer sp) {
                VoodooEffectDispatcher.sendOverlay(sp, message);
                notified.add(sp.getUUID());
            }
        }
        if (message != null && extraRecipient != null && !notified.contains(extraRecipient.getUUID())) {
            VoodooEffectDispatcher.sendOverlay(extraRecipient, message);
        }
    }

    private static VesselCheckResult tickSoulLinkVessel(MinecraftServer server, SoulLinkGroup group) {
        UUID groupId = group.groupId;

        // 1. Check all online players' inventories (main + offhand)
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Inventory inv = player.getInventory();
            int size = inv.getContainerSize();
            for (int i = 0; i < size; i++) {
                ItemStack stack = inv.getItem(i);
                if (matchesSoulLinkDoll(stack, groupId)) {
                    if (group.permanent || VoodooDollItem.isEternal(stack)) {
                        return VesselCheckResult.ALIVE;
                    }
                    boolean shattered = VoodooDollItem.damageDoll(stack, 1, player, null);
                    return shattered ? VesselCheckResult.SHATTERED : VesselCheckResult.ALIVE;
                }
            }
        }

        // 2. Check tracked Ward Table or Voodoo Altar block entity
        BlockVesselRef ref = BLOCK_VESSELS.get(groupId);
        if (ref != null) {
            ServerLevel vesselLevel = server.getLevel(ref.dimension());
            if (vesselLevel != null) {
                if (!vesselLevel.isLoaded(ref.pos())) {
                    // Unloaded Ward Table chunk keeps remote Soul Link active until chunk reloads
                    return VesselCheckResult.ALIVE;
                }
                BlockEntity be = vesselLevel.getBlockEntity(ref.pos());
                if (be instanceof WardTableBlockEntity table) {
                    VesselCheckResult res = table.tickSoulLinkDoll(groupId, group.permanent);
                    if (res != VesselCheckResult.MISSING) {
                        return res;
                    }
                } else if (be instanceof VoodooAltarBlockEntity altar) {
                    VesselCheckResult res = altar.tickPedestalSoulLinkDoll(groupId, group.permanent);
                    if (res != VesselCheckResult.MISSING) {
                        return res;
                    }
                }
            }
        }

        // 3. Check dropped Soul-Link Doll item entities in the world (e.g. tossed into lava/water/air!)
        VesselCheckResult droppedResult = VoodooWorldEngine.tickDroppedSoulLinkDoll(groupId, group.permanent);
        if (droppedResult != VesselCheckResult.MISSING) {
            return droppedResult;
        }

        return VesselCheckResult.MISSING;
    }

    public static boolean matchesSoulLinkDoll(ItemStack stack, UUID groupId) {
        if (stack.isEmpty() || !(stack.getItem() instanceof VoodooDollItem)) {
            return false;
        }
        RitualDollData data = VoodooDollItem.getRitualData(stack);
        return data != null && data.isSoulLink()
                && data.linkGroupId().isPresent()
                && groupId.equals(data.linkGroupId().get());
    }

    private static void ensureHealthModifier(LivingEntity entity, double sharedMaxHealth) {
        AttributeInstance attr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) {
            return;
        }
        AttributeModifier existing = attr.getModifier(SOUL_LINK_MODIFIER_ID);
        double currentMax = attr.getValue();
        if (existing == null && currentMax >= sharedMaxHealth - 0.05) {
            return;
        }
        if (existing != null && Math.abs(currentMax - sharedMaxHealth) <= 0.05) {
            return;
        }

        if (existing != null) {
            attr.removeModifier(SOUL_LINK_MODIFIER_ID);
        }
        double naturalMax = Math.max(1.0, attr.getValue());
        double bonus = sharedMaxHealth - naturalMax;
        if (bonus > 0.01) {
            attr.addOrReplacePermanentModifier(new AttributeModifier(
                    SOUL_LINK_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void ensureAbsorptionCapacity(LivingEntity entity, double neededAbsorption) {
        AttributeInstance attr = entity.getAttribute(Attributes.MAX_ABSORPTION);
        if (attr == null) {
            return;
        }
        AttributeModifier existing = attr.getModifier(SOUL_LINK_ABSORPTION_MODIFIER_ID);
        if (attr.getValue() >= neededAbsorption - 0.05) {
            return;
        }
        if (existing != null) {
            attr.removeModifier(SOUL_LINK_ABSORPTION_MODIFIER_ID);
        }
        double naturalMax = Math.max(0.0, attr.getValue());
        double bonus = neededAbsorption - naturalMax;
        if (bonus > 0.01) {
            attr.addOrReplacePermanentModifier(new AttributeModifier(
                    SOUL_LINK_ABSORPTION_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeAbsorptionModifier(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attributes.MAX_ABSORPTION);
        if (attr != null && attr.getModifier(SOUL_LINK_ABSORPTION_MODIFIER_ID) != null) {
            attr.removeModifier(SOUL_LINK_ABSORPTION_MODIFIER_ID);
        }
    }

    private static void removeHealthModifier(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null && attr.getModifier(SOUL_LINK_MODIFIER_ID) != null) {
            attr.removeModifier(SOUL_LINK_MODIFIER_ID);
        }
        removeAbsorptionModifier(entity);
    }

    private static void removeHealthModifierAndClamp(LivingEntity entity) {
        removeHealthModifier(entity);
        float naturalMax = entity.getMaxHealth();
        if (entity.getHealth() > naturalMax) {
            entity.setHealth(naturalMax);
        }
        float naturalMaxAbs = entity.getMaxAbsorption();
        if (entity.getAbsorptionAmount() > naturalMaxAbs) {
            entity.setAbsorptionAmount(naturalMaxAbs);
        }
    }

    private static String formatHealthValue(double hp) {
        if (Math.abs(hp - Math.rint(hp)) < 0.05) {
            return String.valueOf((long) Math.rint(hp));
        }
        return String.format(Locale.ROOT, "%.1f", hp);
    }
}
