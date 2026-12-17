package com.voodoocraft.engine;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.ritual.SoulLinkManager;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
//? if <1.21.11 {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Drives all in-world environmental interactions for dropped bound {@link VoodooDollItem} entities:
 * thrown/impulsed velocity sympathy, height-based fall damage sympathy, Nether and End portal
 * teleportation, water/cauldron drowning, fire/lava scorching, void suspension and Abyssal Void
 * Return, cactus/dripstone/berry pricking, powder snow freezing, falling anvil crushing, lingering
 * potion clouds, and splash potion impact transfer.
 */
public final class VoodooWorldEngine {
    private static final int NON_ABYSSAL_VOID_MAX_TICKS = 60;
    private static final double SPLASH_DOLL_RADIUS = 3.0;

    private enum ReturnReason {
        KILL_FROM_LAVA_OR_VOID,
        KILL_ON_GROUND,
        VOID_TIMEOUT,
        WARD_SHATTERED
    }

    private static final Set<ItemEntity> TRACKED_DROPPED_DOLLS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private VoodooWorldEngine() {
    }

    public static boolean isBoundDoll(ItemStack stack) {
        return stack.getItem() instanceof VoodooDollItem && VoodooDollItem.isCurseActiveDoll(stack);
    }

    /**
     * Checks whether a Soul-Link Voodoo Doll for {@code groupId} is currently dropped as an active
     * world {@link ItemEntity} (e.g., thrown into lava/water/air) and applies 5s vessel durability wear.
     */
    public static SoulLinkManager.VesselCheckResult tickDroppedSoulLinkDoll(UUID groupId, boolean permanent) {
        if (groupId == null) {
            return SoulLinkManager.VesselCheckResult.MISSING;
        }
        for (ItemEntity tracked : new ArrayList<>(TRACKED_DROPPED_DOLLS)) {
            if (tracked == null || tracked.isRemoved()) {
                TRACKED_DROPPED_DOLLS.remove(tracked);
                continue;
            }
            ItemStack stack = tracked.getItem();
            if (!SoulLinkManager.matchesSoulLinkDoll(stack, groupId)) {
                continue;
            }
            if (permanent || VoodooDollItem.isEternal(stack)) {
                return SoulLinkManager.VesselCheckResult.ALIVE;
            }
            if (tracked.level() instanceof ServerLevel level) {
                VoodooItemEntityAccess access = (VoodooItemEntityAccess) tracked;
                ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(
                        level, access.voodoocraft$getOwnerUuid(), VoodooDollItem.getBoundTarget(stack));
                VoodooDollItem.syncMaxDurability(stack);
                int max = Math.max(1, stack.getMaxDamage());
                if (stack.getDamageValue() + 1 >= max) {
                    shatterDroppedDoll(level, tracked, owner, stack);
                    return SoulLinkManager.VesselCheckResult.SHATTERED;
                }
                stack.setDamageValue(stack.getDamageValue() + 1);
                tracked.setItem(stack);
            }
            return SoulLinkManager.VesselCheckResult.ALIVE;
        }
        return SoulLinkManager.VesselCheckResult.MISSING;
    }

    /**
     * Strips stale Soul-Link {@link RitualDollData} from any tracked dropped {@link ItemEntity}
     * matching {@code groupId} when that Soul Link ends.
     */
    public static void scrubDroppedSoulLinkDolls(UUID groupId) {
        if (groupId == null) {
            return;
        }
        for (ItemEntity tracked : new ArrayList<>(TRACKED_DROPPED_DOLLS)) {
            if (tracked == null || tracked.isRemoved()) {
                TRACKED_DROPPED_DOLLS.remove(tracked);
                continue;
            }
            ItemStack stack = tracked.getItem();
            if (SoulLinkManager.matchesSoulLinkDoll(stack, groupId)) {
                VoodooDollItem.clearRitualData(stack);
                tracked.setItem(stack);
                TRACKED_DROPPED_DOLLS.remove(tracked);
            }
        }
    }

    /**
     * Registers an active server-side dropped bound doll {@link ItemEntity} for death-event tracking.
     */
    public static void trackDroppedDoll(@Nullable ItemEntity entity) {
        if (entity != null && !entity.isRemoved() && !entity.level().isClientSide() && isBoundDoll(entity.getItem())) {
            TRACKED_DROPPED_DOLLS.add(entity);
        }
    }

    /**
     * Called by {@code PlayerDropMixin} when a player drops a Voodoo Doll.
     * Applies a visible shared cooldown across all 3 doll tiers on standing Q-throws (preventing
     * multi-doll drop-pickup spam juggling), while allowing Sneak + Q gentle drops without cooldown.
     */
    public static void onDollDropped(ServerPlayer player, ItemEntity entity, boolean gentleDrop) {
        trackDroppedDoll(entity);
        ItemStack stack = entity.getItem();
        if (gentleDrop || !(stack.getItem() instanceof VoodooDollItem doll) || !VoodooDollItem.isCurseActiveDoll(stack)) {
            return;
        }
        VoodooItemEntityAccess access = (VoodooItemEntityAccess) entity;
        if (VoodooEffectDispatcher.isOnCooldown(player, stack)) {
            access.voodoocraft$setProcessedThrow(true);
            return;
        }
        int cd = Math.max(25, doll.getTier().settings().cooldownTicks);
        VoodooEffectDispatcher.addSharedDollCooldown(player, cd);
    }

    /**
     * Plays the eerie soul-release cue and displays the unbind actionbar message to the doll's holder.
     */
    public static void notifyDollAutoUnbound(ServerPlayer player, ItemStack stack) {
        if (player.level() instanceof ServerLevel playerLevel) {
            playerLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9f, 1.25f);
            playerLevel.sendParticles(ParticleTypes.SOUL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    10, 0.3, 0.4, 0.3, 0.04);
            playerLevel.sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    14, 0.35, 0.45, 0.35, 0.15);
        }
        VoodooEffectDispatcher.sendOverlay(player,
                Component.translatable("message.voodoocraft.unbind.target_died", stack.getHoverName())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Called when any {@link LivingEntity} (or {@link ServerPlayer}) dies on the server.
     * Auto-unbinds matching held dolls (when {@code unbindOnTargetDeath} is enabled) and returns or
     * unbinds matching dropped dolls.
     */
    public static void onLivingEntityDeath(ServerLevel level, LivingEntity deadEntity) {
        if (deadEntity == null || level.getServer() == null) {
            return;
        }
        UUID deadUuid = deadEntity.getUUID();

        // A) Scan all online players' inventories, offhand, and carried cursor stack
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            ItemStack unboundSample = ItemStack.EMPTY;
            Inventory inventory = player.getInventory();
            int size = inventory.getContainerSize();
            for (int i = 0; i < size; i++) {
                ItemStack candidate = inventory.getItem(i);
                if (tryAutoUnbindStack(candidate, deadUuid) && unboundSample.isEmpty()) {
                    unboundSample = candidate;
                }
            }
            ItemStack offhand = player.getOffhandItem();
            if (tryAutoUnbindStack(offhand, deadUuid) && unboundSample.isEmpty()) {
                unboundSample = offhand;
            }
            if (player.containerMenu != null) {
                ItemStack carried = player.containerMenu.getCarried();
                if (tryAutoUnbindStack(carried, deadUuid) && unboundSample.isEmpty()) {
                    unboundSample = carried;
                }
            }
            if (!unboundSample.isEmpty()) {
                notifyDollAutoUnbound(player, unboundSample);
            }
        }

        // B) Scan tracked dropped ItemEntity dolls (pruning removed or unbound entries)
        List<ItemEntity> snapshot = new ArrayList<>();
        Iterator<ItemEntity> iterator = TRACKED_DROPPED_DOLLS.iterator();
        while (iterator.hasNext()) {
            ItemEntity tracked = iterator.next();
            if (tracked == null || tracked.isRemoved() || !isBoundDoll(tracked.getItem())) {
                iterator.remove();
                continue;
            }
            snapshot.add(tracked);
        }

        for (ItemEntity itemEntity : snapshot) {
            if (itemEntity.isRemoved() || !(itemEntity.level() instanceof ServerLevel itemLevel)) {
                TRACKED_DROPPED_DOLLS.remove(itemEntity);
                continue;
            }
            ItemStack stack = itemEntity.getItem();
            if (!(stack.getItem() instanceof VoodooDollItem doll)) {
                TRACKED_DROPPED_DOLLS.remove(itemEntity);
                continue;
            }
            BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
            if (bound == null || !deadUuid.equals(bound.targetUuid())) {
                continue;
            }

            VoodooTier tier = doll.getTier();
            VoodooItemEntityAccess access = (VoodooItemEntityAccess) itemEntity;
            ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(itemLevel, access.voodoocraft$getOwnerUuid(), bound);
            boolean inLavaOrVoid = access.voodoocraft$isInVoidCurse()
                    || itemEntity.isInLava()
                    || itemLevel.getBlockState(itemEntity.blockPosition()).is(Blocks.LAVA_CAULDRON);

            if (tier.settings().returnsFromLavaAndVoid) {
                returnAbyssalDollToOwner(itemLevel, itemEntity, owner, stack, tier,
                        inLavaOrVoid ? ReturnReason.KILL_FROM_LAVA_OR_VOID : ReturnReason.KILL_ON_GROUND);
            } else if (access.voodoocraft$isInVoidCurse()) {
                shatterDroppedDoll(itemLevel, itemEntity, owner, stack);
            } else if (tier.settings().unbindOnTargetDeath) {
                VoodooDollItem.clearBoundTarget(stack);
                itemEntity.setItem(stack);
                TRACKED_DROPPED_DOLLS.remove(itemEntity);
                itemLevel.playSound(null, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(),
                        SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 0.85f, 1.25f);
                itemLevel.sendParticles(ParticleTypes.SOUL,
                        itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                        10, 0.2, 0.2, 0.2, 0.03);
                if (owner != null) {
                    VoodooEffectDispatcher.sendOverlay(owner,
                            Component.translatable("message.voodoocraft.unbind.target_died", stack.getHoverName())
                                    .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
        }
    }

    private static boolean tryAutoUnbindStack(ItemStack stack, UUID deadUuid) {
        if (stack.isEmpty() || !(stack.getItem() instanceof VoodooDollItem doll)) {
            return false;
        }
        BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
        if (bound == null || !deadUuid.equals(bound.targetUuid())) {
            return false;
        }
        if (!doll.getTier().settings().unbindOnTargetDeath) {
            return false;
        }
        VoodooDollItem.clearBoundTarget(stack);
        return true;
    }

    /**
     * Handles incoming damage on a dropped bound Voodoo Doll {@link ItemEntity}.
     *
     * @return {@code true} if the damage was intercepted by the voodoo engine (canceling vanilla deletion).
     */
    public static boolean onDollHurt(ItemEntity entity, ServerLevel level, DamageSource source, float amount) {
        ItemStack stack = entity.getItem();
        if (!isBoundDoll(stack)) {
            return false;
        }

        VoodooDollItem.syncMaxDurability(stack);
        VoodooDollItem doll = (VoodooDollItem) stack.getItem();
        VoodooTier tier = doll.getTier();
        BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
        VoodooItemEntityAccess access = (VoodooItemEntityAccess) entity;
        ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(level, access.voodoocraft$getOwnerUuid(), bound);

        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            handleBelowWorld(entity);
            return true;
        }

        if (source.is(DamageTypes.LAVA)) {
            if (access.voodoocraft$getHazardTickCooldown() <= 0) {
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyLava(
                        level, entity.position(), owner, stack, tier);
                if (entity.isRemoved()) {
                    return true;
                }
                access.voodoocraft$setHazardTickCooldown(Math.max(1, VoodooCraft.getConfig().worldHazardTickInterval));
                if (handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, true)) {
                    return true;
                }
                if (result.targetDied() && tier.settings().returnsFromLavaAndVoid) {
                    returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.KILL_FROM_LAVA_OR_VOID);
                    return true;
                }
                if (!tier.settings().returnsFromLavaAndVoid) {
                    damageDroppedDoll(level, entity, owner, stack, 3);
                }
            }
            return true;
        }

        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)) {
            if (access.voodoocraft$getHazardTickCooldown() <= 0) {
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyBurn(
                        level, entity.position(), owner, stack, tier, false);
                access.voodoocraft$setHazardTickCooldown(Math.max(1, VoodooCraft.getConfig().worldHazardTickInterval));
                if (handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false)) {
                    return true;
                }
                if (!tier.settings().returnsFromLavaAndVoid) {
                    damageDroppedDoll(level, entity, owner, stack, 1);
                }
            }
            return true;
        }

        if (source.is(DamageTypes.CACTUS)) {
            if (access.voodoocraft$getHazardTickCooldown() <= 0) {
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyPrick(
                        level, entity.position(), owner, stack, tier);
                access.voodoocraft$setHazardTickCooldown(Math.max(1, VoodooCraft.getConfig().worldHazardTickInterval));
                handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                damageDroppedDoll(level, entity, owner, stack, 1);
            }
            return true;
        }

        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyExplosion(
                    level, entity.position(), owner, stack, tier, amount);
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            damageDroppedDoll(level, entity, owner, stack, 4);
            return true;
        }

        if (source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.LIGHTNING_BOLT)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyLightning(
                    level, entity.position(), owner, stack, tier);
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            damageDroppedDoll(level, entity, owner, stack, 4);
            return true;
        }

        if (source.is(DamageTypes.FALLING_ANVIL)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyAnvil(
                    level, entity.position(), owner, stack, tier);
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            damageDroppedDoll(level, entity, owner, stack, 3);
            return true;
        }

        // Prevent arbitrary non-curse hits from vaporizing a bound doll in 1 tick.
        damageDroppedDoll(level, entity, owner, stack, 1);
        return true;
    }

    /**
     * Intercepts void-deletion for dropped bound Voodoo Dolls, holding them suspended at the void
     * threshold while the void curse ticks.
     *
     * @return {@code true} if the entity is a bound doll and vanilla {@code discard()} should be canceled.
     */
    public static boolean handleBelowWorld(ItemEntity entity) {
        ItemStack stack = entity.getItem();
        if (!isBoundDoll(stack)) {
            return false;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }

        VoodooItemEntityAccess access = (VoodooItemEntityAccess) entity;
        access.voodoocraft$setInVoidCurse(true);

        int minY = VoodooDamageHelper.getMinY(level);
        double safeFloorY = minY - 58.0;
        if (entity.getY() < safeFloorY) {
            entity.setPos(entity.getX(), safeFloorY, entity.getZ());
        }
        Vec3 vel = entity.getDeltaMovement();
        entity.setDeltaMovement(vel.x * 0.4, 0.0, vel.z * 0.4);
        entity.setNoGravity(true);
        return true;
    }

    /**
     * Pre-tick guard called at HEAD of {@code ItemEntity.tick()} to keep void-suspended dolls safely
     * above Minecraft's {@code minY - 64} automatic discard threshold, and to intercept Nether/End
     * portal entry before vanilla {@code Entity.handlePortal()} teleports the item away.
     */
    public static void preTickDollEntity(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!entity.isAlive() || entity.isRemoved()) {
            return;
        }
        ItemStack stack = entity.getItem();
        if (!isBoundDoll(stack)) {
            return;
        }

        int minY = VoodooDamageHelper.getMinY(level);
        VoodooItemEntityAccess access = (VoodooItemEntityAccess) entity;

        int portalCd = access.voodoocraft$getPortalCurseCooldown();
        if (portalCd > 0) {
            access.voodoocraft$setPortalCurseCooldown(portalCd - 1);
        }

        if (access.voodoocraft$isInVoidCurse() || entity.getY() < minY - 2.0) {
            access.voodoocraft$setInVoidCurse(true);
            entity.setNoGravity(true);
            double clampY = Math.max(entity.getY(), minY - 58.0);
            if (entity.getY() < minY - 58.0) {
                entity.setPos(entity.getX(), clampY, entity.getZ());
            }
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(vel.x * 0.5, 0.0, vel.z * 0.5);
            return;
        }

        if (VoodooCraft.getConfig().enablePortalTeleport
                && !entity.isOnPortalCooldown()
                && access.voodoocraft$getPortalCurseCooldown() <= 0) {
            BlockPos portalPos = findIntersectingPortal(level, entity);
            if (portalPos != null) {
                BlockState portalState = level.getBlockState(portalPos);
                if (portalState.getBlock() instanceof Portal portal) {
                    VoodooDollItem doll = (VoodooDollItem) stack.getItem();
                    VoodooTier tier = doll.getTier();
                    BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
                    ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(
                            level, access.voodoocraft$getOwnerUuid(), bound);

                    access.voodoocraft$setPortalCurseCooldown(40);
                    access.voodoocraft$setAirborne(false);
                    access.voodoocraft$setAirPeakY(entity.getY());
                    access.voodoocraft$setProcessedThrow(true);

                    VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyPortalTeleport(
                            level, entity, owner, stack, tier, portal, portalPos, portalState.is(Blocks.END_PORTAL));
                    handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                    if (result.triggered() && !result.blockedByWard() && !entity.isRemoved()) {
                        damageDroppedDoll(level, entity, owner, stack, 4);
                    }
                }
            }
        }
    }

    /**
     * Main per-tick simulation for a dropped bound Voodoo Doll {@link ItemEntity}.
     */
    public static void tickDollEntity(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!entity.isAlive() || entity.isRemoved()) {
            return;
        }
        ItemStack stack = entity.getItem();
        if (!isBoundDoll(stack)) {
            return;
        }
        if (VoodooDollItem.isSoulLinkDoll(stack)) {
            RitualDollData ritual = VoodooDollItem.getRitualData(stack);
            if (ritual == null || ritual.linkGroupId().isEmpty()
                    || !SoulLinkManager.isGroupActive(level.getServer(), ritual.linkGroupId().get())) {
                VoodooDollItem.clearRitualData(stack);
                entity.setItem(stack);
                TRACKED_DROPPED_DOLLS.remove(entity);
                return;
            }
        }
        trackDroppedDoll(entity);

        VoodooDollItem.syncMaxDurability(stack);
        VoodooDollItem doll = (VoodooDollItem) stack.getItem();
        VoodooTier tier = doll.getTier();
        BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
        VoodooConfig config = VoodooCraft.getConfig();
        VoodooItemEntityAccess access = (VoodooItemEntityAccess) entity;
        ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(level, access.voodoocraft$getOwnerUuid(), bound);

        int aliveTicks = access.voodoocraft$getTicksAliveInWorld() + 1;
        access.voodoocraft$setTicksAliveInWorld(aliveTicks);

        int hazardCd = access.voodoocraft$getHazardTickCooldown();
        if (hazardCd > 0) {
            access.voodoocraft$setHazardTickCooldown(hazardCd - 1);
        }

        int pushCd = access.voodoocraft$getPushCooldown();
        if (pushCd > 0) {
            access.voodoocraft$setPushCooldown(pushCd - 1);
        }

        int interval = Math.max(1, config.worldHazardTickInterval);

        // 1. Void curse state machine
        int minY = VoodooDamageHelper.getMinY(level);
        if (access.voodoocraft$isInVoidCurse() || entity.getY() < minY - 2.0) {
            tickVoidCurse(level, entity, access, owner, stack, tier, config, interval);
            return;
        }

        // 1b. Height-based fall damage sympathy
        tickFallSympathy(level, entity, access, owner, stack, tier, config);
        if (entity.isRemoved()) {
            return;
        }

        // 2. Thrown / impulsed velocity sympathy (piston, explosion, wind charge, throw, fast water)
        tickVelocitySympathy(level, entity, access, owner, stack, tier, aliveTicks);
        if (entity.isRemoved()) {
            return;
        }

        // 3. Falling Anvil overhead collision check (every tick so fast anvils are never skipped)
        if (access.voodoocraft$getHazardTickCooldown() <= 0) {
            AABB anvilBox = entity.getBoundingBox().inflate(0.35, 0.75, 0.35);
            List<FallingBlockEntity> anvils = level.getEntitiesOfClass(
                    FallingBlockEntity.class,
                    anvilBox,
                    falling -> falling.getBlockState().is(BlockTags.ANVIL)
            );
            if (!anvils.isEmpty()) {
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyAnvil(
                        level, entity.position(), owner, stack, tier);
                access.voodoocraft$setHazardTickCooldown(Math.max(10, interval));
                handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                damageDroppedDoll(level, entity, owner, stack, 3);
                return;
            }
        }

        // 3b. Smooth per-tick water / water cauldron drowning suppression (runs every tick so HUD oxygen never flickers)
        BlockPos pos = entity.blockPosition();
        BlockState atState = level.getBlockState(pos);
        if (entity.isInWater() || atState.is(Blocks.WATER_CAULDRON)) {
            VoodooEffectDispatcher.CurseResult drownResult = VoodooEffectDispatcher.tickSubmergedDrown(
                    level, entity.position(), owner, stack, tier);
            if (level.getGameTime() % 5 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE_POP,
                        entity.getX(), entity.getY() + 0.25, entity.getZ(),
                        4, 0.15, 0.1, 0.15, 0.02);
                level.sendParticles(ParticleTypes.SPLASH,
                        entity.getX(), entity.getY() + 0.25, entity.getZ(),
                        3, 0.15, 0.1, 0.15, 0.03);
            }
            if (drownResult.triggered() && !entity.isRemoved()) {
                handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, drownResult, false);
                damageDroppedDoll(level, entity, owner, stack, 1);
            }
            return;
        }

        // 4. Periodic block & cloud hazards
        if (access.voodoocraft$getHazardTickCooldown() > 0) {
            return;
        }

        BlockState belowState = level.getBlockState(pos.below());

        // 4a. Lava / Lava Cauldron
        if (entity.isInLava() || atState.is(Blocks.LAVA_CAULDRON)) {
            if (tier.settings().returnsFromLavaAndVoid) {
                Vec3 vel = entity.getDeltaMovement();
                if (vel.y < 0.05) {
                    entity.setDeltaMovement(vel.x * 0.75, 0.06, vel.z * 0.75);
                }
                entity.setExtendedLifetime();
            }
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyLava(
                    level, entity.position(), owner, stack, tier);
            if (entity.isRemoved()) {
                return;
            }
            access.voodoocraft$setHazardTickCooldown(interval);

            if (handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, true)) {
                return;
            }
            if (result.targetDied() && tier.settings().returnsFromLavaAndVoid) {
                returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.KILL_FROM_LAVA_OR_VOID);
                return;
            }
            if (!tier.settings().returnsFromLavaAndVoid) {
                damageDroppedDoll(level, entity, owner, stack, 4);
            }
            return;
        }

        // 4b. Fire / Soul Fire / Campfire / Magma Block
        if (atState.is(BlockTags.FIRE) || atState.is(BlockTags.CAMPFIRES)
                || atState.is(Blocks.MAGMA_BLOCK) || belowState.is(Blocks.MAGMA_BLOCK)
                || belowState.is(BlockTags.CAMPFIRES)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyBurn(
                    level, entity.position(), owner, stack, tier, false);
            access.voodoocraft$setHazardTickCooldown(interval);
            if (handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false)) {
                return;
            }
            if (!tier.settings().returnsFromLavaAndVoid) {
                damageDroppedDoll(level, entity, owner, stack, 2);
            }
            return;
        }

        // 4c. Powder Snow / Powder Snow Cauldron
        if (entity.isInPowderSnow || atState.is(Blocks.POWDER_SNOW) || atState.is(Blocks.POWDER_SNOW_CAULDRON)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyFreeze(
                    level, entity.position(), owner, stack, tier, false);
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    entity.getX(), entity.getY() + 0.25, entity.getZ(),
                    4, 0.15, 0.1, 0.15, 0.02);
            access.voodoocraft$setHazardTickCooldown(interval);
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            if ((level.getGameTime() / interval) % 2 == 0) {
                damageDroppedDoll(level, entity, owner, stack, 1);
            }
            return;
        }

        // 4e. Cactus / Sweet Berry Bush / Pointed Dripstone
        if (atState.is(Blocks.CACTUS) || atState.is(Blocks.SWEET_BERRY_BUSH) || atState.is(Blocks.POINTED_DRIPSTONE)
                || belowState.is(Blocks.CACTUS) || belowState.is(Blocks.POINTED_DRIPSTONE)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyPrick(
                    level, entity.position(), owner, stack, tier);
            access.voodoocraft$setHazardTickCooldown(interval);
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            damageDroppedDoll(level, entity, owner, stack, 1);
            return;
        }

        // 4f. Lingering Potion (AreaEffectCloud)
        List<AreaEffectCloud> clouds = level.getEntitiesOfClass(
                AreaEffectCloud.class,
                entity.getBoundingBox().inflate(0.5),
                cloud -> !cloud.isWaiting() && cloud.isAlive()
        );
        for (AreaEffectCloud cloud : clouds) {
            double radius = cloud.getRadius();
            double dx = entity.getX() - cloud.getX();
            double dz = entity.getZ() - cloud.getZ();
            if (dx * dx + dz * dz > radius * radius) {
                continue;
            }
            PotionContents contents = extractCloudPotionContents(level, cloud);
            if (contents != null && contents.hasEffects()) {
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyPotionEffects(
                        level, entity.position(), owner, stack, tier, contents.getAllEffects(), cloud);
                access.voodoocraft$setHazardTickCooldown(Math.max(20, interval * 2));
                handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                damageDroppedDoll(level, entity, owner, stack, 1);
                return;
            }
        }
    }

    /**
     * Called by {@code SplashPotionMixin} when a splash potion impacts the world.
     * Transfers its potion effects to the bound target of every dropped Voodoo Doll within 3 blocks.
     */
    public static void onSplashPotionImpact(ServerLevel level, Vec3 impactPos,
                                            Iterable<MobEffectInstance> effects,
                                            @Nullable Entity potionEntity) {
        AABB searchBox = new AABB(impactPos, impactPos).inflate(SPLASH_DOLL_RADIUS);
        List<ItemEntity> nearbyItems = level.getEntitiesOfClass(
                ItemEntity.class,
                searchBox,
                item -> item.isAlive() && isBoundDoll(item.getItem())
                        && item.position().distanceToSqr(impactPos) <= SPLASH_DOLL_RADIUS * SPLASH_DOLL_RADIUS
        );

        for (ItemEntity dollEntity : nearbyItems) {
            ItemStack stack = dollEntity.getItem();
            VoodooDollItem doll = (VoodooDollItem) stack.getItem();
            BoundTarget bound = VoodooDollItem.getBoundTarget(stack);
            VoodooItemEntityAccess access = (VoodooItemEntityAccess) dollEntity;
            ServerPlayer owner = VoodooEffectDispatcher.findOwnerPlayer(level, access.voodoocraft$getOwnerUuid(), bound);

            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyPotionEffects(
                    level, dollEntity.position(), owner, stack, doll.getTier(), effects, potionEntity);
            if (result.triggered()) {
                level.sendParticles(ParticleTypes.WITCH,
                        dollEntity.getX(), dollEntity.getY() + 0.3, dollEntity.getZ(),
                        8, 0.2, 0.2, 0.2, 0.04);
                handleWardShatterOnDroppedDoll(level, dollEntity, owner, stack, doll.getTier(), result, false);
                damageDroppedDoll(level, dollEntity, owner, stack, 1);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Internal Simulation Helpers
    // -------------------------------------------------------------------------

    @Nullable
    private static BlockPos findIntersectingPortal(ServerLevel level, ItemEntity entity) {
        BlockPos center = entity.blockPosition();
        BlockState centerState = level.getBlockState(center);
        if (centerState.is(Blocks.NETHER_PORTAL) || centerState.is(Blocks.END_PORTAL)) {
            return center;
        }
        AABB box = entity.getBoundingBox().inflate(0.05);
        BlockPos minPos = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos maxPos = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos cursor : BlockPos.betweenClosed(minPos, maxPos)) {
            BlockState state = level.getBlockState(cursor);
            if (state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL)) {
                return cursor.immutable();
            }
        }
        return null;
    }

    private static void tickFallSympathy(ServerLevel level, ItemEntity entity, VoodooItemEntityAccess access,
                                         @Nullable ServerPlayer owner, ItemStack stack, VoodooTier tier,
                                         VoodooConfig config) {
        BlockPos pos = entity.blockPosition();
        BlockState atState = level.getBlockState(pos);
        BlockState belowState = level.getBlockState(pos.below());

        if (entity.isInWater() || entity.isInLava() || entity.isInPowderSnow
                || atState.is(Blocks.COBWEB)
                || atState.is(Blocks.WATER_CAULDRON) || atState.is(Blocks.LAVA_CAULDRON)
                || atState.is(Blocks.POWDER_SNOW) || atState.is(Blocks.POWDER_SNOW_CAULDRON)
                || atState.is(Blocks.NETHER_PORTAL) || atState.is(Blocks.END_PORTAL)) {
            access.voodoocraft$setAirborne(false);
            access.voodoocraft$setAirPeakY(entity.getY());
            return;
        }

        if (!entity.onGround()) {
            if (!access.voodoocraft$isAirborne()) {
                access.voodoocraft$setAirborne(true);
                access.voodoocraft$setAirPeakY(entity.getY());
            } else if (entity.getY() > access.voodoocraft$getAirPeakY()) {
                access.voodoocraft$setAirPeakY(entity.getY());
            }
            return;
        }

        if (!access.voodoocraft$isAirborne()) {
            return;
        }

        double fallHeight = access.voodoocraft$getAirPeakY() - entity.getY();
        access.voodoocraft$setAirborne(false);
        access.voodoocraft$setAirPeakY(entity.getY());

        if (atState.is(Blocks.SLIME_BLOCK) || belowState.is(Blocks.SLIME_BLOCK)
                || belowState.is(Blocks.WATER_CAULDRON) || belowState.is(Blocks.LAVA_CAULDRON)
                || belowState.is(Blocks.POWDER_SNOW_CAULDRON) || belowState.is(Blocks.COBWEB)) {
            return;
        }

        if (!config.enableFallDamageSympathy || fallHeight <= config.minFallDamageBlocks) {
            return;
        }

        float fallMultiplier = (atState.is(Blocks.HAY_BLOCK) || belowState.is(Blocks.HAY_BLOCK)) ? 0.2f : 1.0f;
        VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyFallDamage(
                level, entity.position(), owner, stack, tier, (float) fallHeight, fallMultiplier);
        if (result.triggered() && !entity.isRemoved()) {
            handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
            if (!entity.isRemoved()) {
                int durabilityCost = fallHeight >= 20.0 ? 3 : (fallHeight >= 10.0 ? 2 : 1);
                damageDroppedDoll(level, entity, owner, stack, durabilityCost);
            }
        }
    }

    private static void tickVoidCurse(ServerLevel level, ItemEntity entity, VoodooItemEntityAccess access,
                                      @Nullable ServerPlayer owner, ItemStack stack, VoodooTier tier,
                                      VoodooConfig config, int interval) {
        access.voodoocraft$setInVoidCurse(true);
        entity.setNoGravity(true);

        int minY = VoodooDamageHelper.getMinY(level);
        if (entity.getY() < minY - 58.0) {
            entity.setPos(entity.getX(), minY - 58.0, entity.getZ());
        }
        Vec3 vel = entity.getDeltaMovement();
        entity.setDeltaMovement(vel.x * 0.5, 0.0, vel.z * 0.5);

        int voidTicks = access.voodoocraft$getVoidCurseTicks() + 1;
        access.voodoocraft$setVoidCurseTicks(voidTicks);

        if (voidTicks % 4 == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    entity.getX(), entity.getY() + 0.2, entity.getZ(),
                    6, 0.2, 0.2, 0.2, 0.08);
        }

        if (voidTicks == 1 || voidTicks % interval == 0) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyVoid(
                    level, entity.position(), owner, stack, tier);
            if (entity.isRemoved()) {
                return;
            }
            if (result.blockedByWard()) {
                // Void consumes at most 1 whole Ward: immediately end the void sequence so no 2nd Ward is ever drained.
                if (tier.settings().returnsFromLavaAndVoid) {
                    returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.WARD_SHATTERED);
                } else {
                    shatterDroppedDoll(level, entity, owner, stack);
                }
                return;
            }
            if (result.targetDied()) {
                if (tier.settings().returnsFromLavaAndVoid) {
                    returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.KILL_FROM_LAVA_OR_VOID);
                } else {
                    shatterDroppedDoll(level, entity, owner, stack);
                }
                return;
            }
        }

        if (tier.settings().returnsFromLavaAndVoid) {
            int maxVoidTicks = Math.max(20, config.voidCurseMaxTicks);
            if (voidTicks >= maxVoidTicks) {
                returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.VOID_TIMEOUT);
            }
        } else if (voidTicks >= NON_ABYSSAL_VOID_MAX_TICKS) {
            shatterDroppedDoll(level, entity, owner, stack);
        }
    }

    private static void tickVelocitySympathy(ServerLevel level, ItemEntity entity, VoodooItemEntityAccess access,
                                             @Nullable ServerPlayer owner, ItemStack stack, VoodooTier tier,
                                             int aliveTicks) {
        Vec3 currentVel = entity.getDeltaMovement();
        Vec3 lastVel = access.voodoocraft$getLastVelocity();

        if (!access.voodoocraft$hasProcessedThrow() && aliveTicks >= 2) {
            access.voodoocraft$setProcessedThrow(true);
            double currHoriz = Math.hypot(currentVel.x, currentVel.z);
            if (!access.voodoocraft$isGentleDrop() && !entity.onGround() && currHoriz > 0.12) {
                Vec3 impulse = new Vec3(currentVel.x * 0.95, Math.max(0.14, currentVel.y * 0.65 + 0.06), currentVel.z * 0.95);
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyVelocityPush(
                        level, entity.position(), owner, stack, tier, impulse);
                if (result.triggered()) {
                    access.voodoocraft$setPushCooldown(15);
                    handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                    damageDroppedDoll(level, entity, owner, stack, 1);
                }
            }
        } else if (lastVel != null && access.voodoocraft$getPushCooldown() <= 0) {
            double currHoriz = Math.hypot(currentVel.x, currentVel.z);
            double lastHoriz = Math.hypot(lastVel.x, lastVel.z);
            boolean horizAccel = currHoriz > lastHoriz + 0.20 && currHoriz > 0.24;
            boolean vertAccel = !entity.onGround() && currentVel.y > 0.22 && (currentVel.y - lastVel.y) > 0.24;
            if (horizAccel || vertAccel) {
                Vec3 impulse = new Vec3(currentVel.x * 0.95, Math.max(0.14, currentVel.y * 0.85), currentVel.z * 0.95);
                VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyVelocityPush(
                        level, entity.position(), owner, stack, tier, impulse);
                if (result.triggered()) {
                    access.voodoocraft$setPushCooldown(12);
                    handleWardShatterOnDroppedDoll(level, entity, owner, stack, tier, result, false);
                    damageDroppedDoll(level, entity, owner, stack, 1);
                }
            }
        }

        access.voodoocraft$setLastVelocity(currentVel);
    }

    private static boolean handleWardShatterOnDroppedDoll(ServerLevel level, ItemEntity entity,
                                                          @Nullable ServerPlayer owner, ItemStack stack,
                                                          VoodooTier tier, VoodooEffectDispatcher.CurseResult result,
                                                          boolean inLavaOrVoid) {
        if (!result.blockedByWard() || VoodooDollItem.isCurseActiveDoll(stack)) {
            return false;
        }
        entity.setItem(stack);
        TRACKED_DROPPED_DOLLS.remove(entity);
        if (inLavaOrVoid && tier.settings().returnsFromLavaAndVoid) {
            returnAbyssalDollToOwner(level, entity, owner, stack, tier, ReturnReason.WARD_SHATTERED);
        }
        return true;
    }

    private static void returnAbyssalDollToOwner(ServerLevel sourceLevel, ItemEntity dollEntity,
                                                 @Nullable ServerPlayer owner, ItemStack dollStack,
                                                 VoodooTier tier, ReturnReason reason) {
        if (dollEntity.isRemoved()) {
            return;
        }
        TRACKED_DROPPED_DOLLS.remove(dollEntity);

        ItemStack returned = dollStack.copy();
        BoundTarget previousTarget = VoodooDollItem.getBoundTarget(returned);

        boolean shouldUnbind = switch (reason) {
            case KILL_FROM_LAVA_OR_VOID, KILL_ON_GROUND ->
                    tier.settings().unbindOnVoidReturnKill || tier.settings().unbindOnTargetDeath;
            case VOID_TIMEOUT -> tier.settings().unbindOnVoidTimeout;
            case WARD_SHATTERED -> VoodooCraft.getConfig().unbindOnWardShatter || !VoodooDollItem.isBound(returned);
        };
        if (shouldUnbind) {
            VoodooDollItem.clearBoundTarget(returned);
            if (VoodooDollItem.isSoulLinkDoll(returned)) {
                RitualDollData ritual = VoodooDollItem.getRitualData(returned);
                if (ritual != null && ritual.linkGroupId().isPresent()) {
                    SoulLinkManager.severGroupById(sourceLevel.getServer(), ritual.linkGroupId().get());
                }
                VoodooDollItem.clearRitualData(returned);
            }
        }

        sourceLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                dollEntity.getX(), dollEntity.getY() + 0.25, dollEntity.getZ(),
                24, 0.35, 0.35, 0.35, 0.2);

        if (owner != null && owner.isAlive() && !owner.isRemoved()) {
            boolean inserted = owner.getInventory().add(returned);
            if (!inserted && owner.level() instanceof ServerLevel ownerLevel) {
                ItemEntity drop = new ItemEntity(ownerLevel, owner.getX(), owner.getY() + 0.2, owner.getZ(), returned);
                drop.setNoPickUpDelay();
                ownerLevel.addFreshEntity(drop);
            }

            if (owner.level() instanceof ServerLevel ownerLevel) {
                ownerLevel.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.15f);
                ownerLevel.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.25f);
                ownerLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        owner.getX(), owner.getY() + 1.0, owner.getZ(),
                        24, 0.4, 0.6, 0.4, 0.2);
                ownerLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        owner.getX(), owner.getY() + 1.0, owner.getZ(),
                        16, 0.35, 0.5, 0.35, 0.15);
            }

            switch (reason) {
                case KILL_FROM_LAVA_OR_VOID -> {
                    if (shouldUnbind) {
                        if (previousTarget != null) {
                            VoodooEffectDispatcher.sendOverlay(owner,
                                    Component.translatable("message.voodoocraft.return.activated", previousTarget.targetName())
                                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                        } else {
                            VoodooEffectDispatcher.sendOverlay(owner,
                                    Component.translatable("message.voodoocraft.return.triggered")
                                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                        }
                    } else {
                        VoodooEffectDispatcher.sendOverlay(owner,
                                Component.translatable("message.voodoocraft.return.claimed_bound", returned.getHoverName())
                                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    }
                    VoodooDamageHelper.awardAdvancement(owner, "void_return");
                }
                case KILL_ON_GROUND -> {
                    if (shouldUnbind) {
                        VoodooEffectDispatcher.sendOverlay(owner,
                                Component.translatable("message.voodoocraft.unbind.target_died", returned.getHoverName())
                                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                    } else {
                        VoodooEffectDispatcher.sendOverlay(owner,
                                Component.translatable("message.voodoocraft.return.claimed_bound", returned.getHoverName())
                                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    }
                }
                case VOID_TIMEOUT -> VoodooEffectDispatcher.sendOverlay(owner,
                        Component.translatable("message.voodoocraft.return.triggered")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                case WARD_SHATTERED -> {
                    // Keep the "message.voodoocraft.ward.bond_shattered" overlay visible on the owner's HUD.
                }
            }
        }

        dollEntity.discard();
    }

    private static boolean damageDroppedDoll(ServerLevel level, ItemEntity entity, @Nullable ServerPlayer owner,
                                             ItemStack stack, int amount) {
        if (amount <= 0) {
            return false;
        }
        if (VoodooDollItem.isEternal(stack)) {
            VoodooDollItem.syncMaxDurability(stack);
            return false;
        }
        VoodooDollItem.syncMaxDurability(stack);
        int max = Math.max(1, stack.getMaxDamage());
        int nextDamage = stack.getDamageValue() + amount;
        if (nextDamage >= max) {
            shatterDroppedDoll(level, entity, owner, stack);
            return true;
        }
        stack.setDamageValue(nextDamage);
        entity.setItem(stack);
        return false;
    }

    private static void shatterDroppedDoll(ServerLevel level, ItemEntity entity, @Nullable ServerPlayer owner,
                                           ItemStack stack) {
        TRACKED_DROPPED_DOLLS.remove(entity);
        Component dollName = stack.getHoverName().copy();
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 0.9f, 0.6f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE,
                entity.getX(), entity.getY() + 0.2, entity.getZ(),
                12, 0.2, 0.2, 0.2, 0.04);
        level.sendParticles(ParticleTypes.SOUL,
                entity.getX(), entity.getY() + 0.2, entity.getZ(),
                8, 0.2, 0.2, 0.2, 0.03);
        if (owner != null) {
            VoodooEffectDispatcher.sendOverlay(owner,
                    Component.translatable("message.voodoocraft.curse.doll_shattered", dollName)
                            .withStyle(ChatFormatting.DARK_RED));
        }
        entity.discard();
    }

    @Nullable
    private static PotionContents extractCloudPotionContents(ServerLevel level, AreaEffectCloud cloud) {
        //? if >=1.21.11 {
        return cloud.get(DataComponents.POTION_CONTENTS);
        //?} else {
        /*CompoundTag tag = new CompoundTag();
        cloud.saveWithoutId(tag);
        if (!tag.contains("potion_contents")) {
            return null;
        }
        return PotionContents.CODEC
                .parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("potion_contents"))
                .result()
                .orElse(null);
        *///?}
    }
}
