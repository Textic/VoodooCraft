package com.voodoocraft.engine;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.data.WardTableSavedData;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.ritual.SoulLinkManager;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
//? if >=1.21.11 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import net.minecraft.world.entity.EntityType;
*///?}
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.portal.PortalShape;
//? if >=1.21.11 {
import net.minecraft.world.level.portal.TeleportTransition;
//?} else {
/*import net.minecraft.world.level.portal.DimensionTransition;
*///?}
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Central sympathetic voodoo curse pipeline.
 * Resolves bound targets (including cross-dimensionally for Abyssal dolls), validates range/boss/PvP
 * rules, intercepts incoming curses with {@link VoodooWardItem}, applies curse effects, provides
 * atmospheric feedback, and reports target mortality back to callers.
 */
public final class VoodooEffectDispatcher {
    private static final Map<UUID, Long> LAST_VELOCITY_PUSH_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_PORTAL_TELEPORT_TICK = new ConcurrentHashMap<>();
    private static final ThreadLocal<BoundTarget> TARGET_OVERRIDE = new ThreadLocal<>();

    private static CurseResult dispatchAcrossTargets(ServerLevel sourceLevel, ItemStack dollStack,
                                                     Supplier<CurseResult> singleAction) {
        if (TARGET_OVERRIDE.get() != null || !VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return singleAction.get();
        }
        RitualDollData ritual = VoodooDollItem.getRitualData(dollStack);
        if (ritual == null || ritual.souls().isEmpty() || ritual.linkGroupId().isEmpty()) {
            VoodooDollItem.clearRitualData(dollStack);
            return CurseResult.FAILED;
        }
        UUID groupId = ritual.linkGroupId().get();
        MinecraftServer server = sourceLevel.getServer();
        if (!SoulLinkManager.isGroupActive(server, groupId)) {
            VoodooDollItem.clearRitualData(dollStack);
            return CurseResult.FAILED;
        }

        final boolean[] anyTriggered = {false};
        final boolean[] anyUnblocked = {false};
        final boolean[] anyDied = {false};
        final boolean[] anyWardShattered = {false};
        final LivingEntity[] sampleTarget = {null};

        SoulLinkManager.runBatchWithoutMirroring(groupId, () -> {
            for (BoundTarget soul : ritual.souls()) {
                if (!VoodooDollItem.isSoulLinkDoll(dollStack)) {
                    break;
                }
                TARGET_OVERRIDE.set(soul);
                try {
                    CurseResult single = singleAction.get();
                    if (single.triggered()) {
                        anyTriggered[0] = true;
                        if (!single.blockedByWard()) {
                            anyUnblocked[0] = true;
                        }
                        if (single.targetDied()) {
                            anyDied[0] = true;
                        }
                        if (single.wardShattered()) {
                            anyWardShattered[0] = true;
                        }
                        if (single.target() != null && sampleTarget[0] == null) {
                            sampleTarget[0] = single.target();
                        }
                    }
                } finally {
                    TARGET_OVERRIDE.remove();
                }
            }
        });

        if (anyTriggered[0]) {
            SoulLinkManager.reanchorGroupAfterBatch(server, groupId);
        }
        if (!anyTriggered[0]) {
            return CurseResult.FAILED;
        }
        boolean blockedByWard = !anyUnblocked[0];
        return new CurseResult(true, blockedByWard, anyDied[0], sampleTarget[0], anyWardShattered[0]);
    }

    private VoodooEffectDispatcher() {
    }

    private static boolean isOnTargetPushCooldown(UUID targetUuid, long now, long minTicks) {
        Long lastTick = LAST_VELOCITY_PUSH_TICK.get(targetUuid);
        return lastTick != null && now >= lastTick && (now - lastTick) < minTicks;
    }

    private static void recordTargetPush(UUID targetUuid, long now) {
        if (LAST_VELOCITY_PUSH_TICK.size() > 512) {
            LAST_VELOCITY_PUSH_TICK.entrySet().removeIf(e -> now < e.getValue() || (now - e.getValue()) > 1200L);
        }
        LAST_VELOCITY_PUSH_TICK.put(targetUuid, now);
    }

    private static boolean isOnTargetPortalCooldown(UUID targetUuid, long now, long minTicks) {
        Long lastTick = LAST_PORTAL_TELEPORT_TICK.get(targetUuid);
        return lastTick != null && now >= lastTick && (now - lastTick) < minTicks;
    }

    private static void recordTargetPortal(UUID targetUuid, long now) {
        if (LAST_PORTAL_TELEPORT_TICK.size() > 512) {
            LAST_PORTAL_TELEPORT_TICK.entrySet().removeIf(e -> now < e.getValue() || (now - e.getValue()) > 1200L);
        }
        LAST_PORTAL_TELEPORT_TICK.put(targetUuid, now);
    }

    /**
     * Pure fall-damage calculation matching vanilla Minecraft's {@code (blocks - 3.0) * multiplier}
     * curve above the configured minimum drop threshold. Kept free of Minecraft bootstrap lookups
     * so unit tests can verify thresholds and Hay Bale attenuation directly.
     */
    public static float calculateRawFallDamage(double fallBlocks, float fallMultiplier, double minFallBlocks) {
        if (!Double.isFinite(fallBlocks) || !Double.isFinite(minFallBlocks)
                || !Float.isFinite(fallMultiplier) || fallBlocks <= minFallBlocks || fallMultiplier <= 0.0f) {
            return 0.0f;
        }
        return Math.max(1.0f, (float) ((fallBlocks - 3.0) * fallMultiplier));
    }

    public record CurseResult(boolean triggered, boolean blockedByWard, boolean targetDied,
                              @Nullable LivingEntity target, boolean wardShattered) {
        public static final CurseResult FAILED = new CurseResult(false, false, false, null, false);
        public static final CurseResult BLOCKED = new CurseResult(true, true, false, null, false);
        public static final CurseResult BLOCKED_SHATTERED = new CurseResult(true, true, false, null, true);

        public static CurseResult success(LivingEntity target) {
            boolean died = !target.isAlive() || target.isDeadOrDying();
            return new CurseResult(true, false, died, target, false);
        }
    }

    private record ResolvedContext(ServerLevel targetLevel, LivingEntity target, @Nullable ServerPlayer owner,
                                   BoundTarget bound) {
    }

    // -------------------------------------------------------------------------
    // Cross-version utility helpers shared by Items & Engine
    // -------------------------------------------------------------------------

    /**
     * General status overlays are intentionally silenced so gameplay stays clean and relies on
     * audio/particle feedback. Only Altar tier transitions and active possession timers use
     * {@link #sendPriorityOverlay(Player, Component)}.
     */
    public static void sendOverlay(Player player, Component message) {
        // Silenced by design.
    }

    /**
     * Sends an essential bottom-screen overlay message (used strictly for Altar tier updates
     * and active Puppet Possession countdown timers).
     */
    public static void sendPriorityOverlay(Player player, Component message) {
        if (player == null || message == null) {
            return;
        }
        //? if >=26.1 {
        player.sendOverlayMessage(message);
        //?} else {
        /*player.displayClientMessage(message, true);
        *///?}
    }

    public static void addCooldown(Player player, ItemStack stack, int ticks) {
        if (ticks <= 0) {
            return;
        }
        //? if >=1.21.11 {
        player.getCooldowns().addCooldown(stack, ticks);
        //?} else {
        /*player.getCooldowns().addCooldown(stack.getItem(), ticks);
        *///?}
    }

    public static void addSharedDollCooldown(Player player, int ticks) {
        if (ticks <= 0) {
            return;
        }
        addCooldown(player, new ItemStack(ModItems.strawVoodooDoll()), ticks);
        addCooldown(player, new ItemStack(ModItems.soulVoodooDoll()), ticks);
        addCooldown(player, new ItemStack(ModItems.abyssalVoodooDoll()), ticks);
    }

    public static boolean isOnCooldown(Player player, ItemStack stack) {
        //? if >=1.21.11 {
        return player.getCooldowns().isOnCooldown(stack);
        //?} else {
        /*return player.getCooldowns().isOnCooldown(stack.getItem());
        *///?}
    }

    public static void syncVelocity(Entity entity) {
        //? if >=26.3 {
        entity.needsSync = true;
        entity.syncVelocity = true;
        //?} else {
        /*entity.hurtMarked = true;
        *///?}
        if (entity instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }
    }

    private static Holder<MobEffect> slownessEffect() {
        //? if >=1.21.11 {
        return MobEffects.SLOWNESS;
        //?} else {
        /*return MobEffects.MOVEMENT_SLOWDOWN;
        *///?}
    }

    private static Holder<MobEffect> nauseaEffect() {
        //? if >=1.21.11 {
        return MobEffects.NAUSEA;
        //?} else {
        /*return MobEffects.CONFUSION;
        *///?}
    }

    // -------------------------------------------------------------------------
    // Public Curse Dispatch Entrypoints
    // -------------------------------------------------------------------------

    public static CurseResult applyStab(ServerLevel sourceLevel, @Nullable ServerPlayer owner,
                                        ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyStab(sourceLevel, owner, dollStack, tier));
        }
        Vec3 origin = owner != null ? owner.position() : Vec3.ZERO;
        ResolvedContext ctx = resolveAndValidate(sourceLevel, origin, owner, dollStack, tier, true);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.STAB, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        DamageSource source = magicOrIndirect(targetLevel, ctx.owner());
        float damage = scaleDamage(3.0f, tier, target);

        VoodooDamageHelper.hurt(targetLevel, target, source, damage);
        targetLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                4, 0.2, 0.2, 0.2, 0.04);
        targetLevel.sendParticles(ParticleTypes.WITCH,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                8, 0.3, 0.3, 0.3, 0.03);

        if (ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.pin", ctx.bound().targetName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyLaunch(ServerLevel sourceLevel, ServerPlayer owner,
                                          ItemStack dollStack, VoodooTier tier, float charge) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyLaunch(sourceLevel, owner, dollStack, tier, charge));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, owner.position(), owner, dollStack, tier, true);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        long now = targetLevel.getGameTime();
        long minTicks = Math.max(12L, tier.settings().cooldownTicks);
        if (isOnTargetPushCooldown(target.getUUID(), now, minTicks)) {
            long remainingTicks = minTicks - (now - LAST_VELOCITY_PUSH_TICK.getOrDefault(target.getUUID(), now));
            String remainingSeconds = String.format(Locale.ROOT, "%.1f", Math.max(0.1, remainingTicks / 20.0));
            sendOverlay(owner,
                    Component.translatable("message.voodoocraft.curse.cooldown", remainingSeconds)
                            .withStyle(ChatFormatting.YELLOW));
            return CurseResult.FAILED;
        }

        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.LAUNCH, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        Vec3 look = owner.getLookAngle().normalize();
        float clampedCharge = Math.max(0.0f, Math.min(1.0f, charge));
        float scale = tier.settings().launchPower;
        float power = (0.28f + 0.20f * clampedCharge) * scale;
        double minLift = Math.min(0.35, 0.18 + 0.055 * scale);

        double vx = look.x * power;
        double vy = Math.max(minLift, look.y * power + minLift);
        double vz = look.z * power;

        target.setDeltaMovement(vx, vy, vz);
        syncVelocity(target);
        recordTargetPush(target.getUUID(), now);

        targetLevel.sendParticles(ParticleTypes.PORTAL,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                18, 0.35, 0.35, 0.35, 0.25);

        sendOverlay(owner,
                Component.translatable("message.voodoocraft.curse.launch", ctx.bound().targetName())
                        .withStyle(ChatFormatting.DARK_PURPLE));

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyVelocityPush(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                                ItemStack dollStack, VoodooTier tier, Vec3 impulse) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyVelocityPush(sourceLevel, originPos, owner, dollStack, tier, impulse));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        long now = targetLevel.getGameTime();
        long minTicks = Math.max(25L, tier.settings().cooldownTicks);
        if (isOnTargetPushCooldown(target.getUUID(), now, minTicks)) {
            return CurseResult.FAILED;
        }

        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.LAUNCH, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        double scale = tier.settings().launchPower;
        double minLift = Math.min(0.32, 0.12 + 0.06 * scale);
        double vx = clamp(impulse.x * scale, -1.65, 1.65);
        double vy = clamp(Math.max(minLift, impulse.y * scale), -1.1, 1.1);
        double vz = clamp(impulse.z * scale, -1.65, 1.65);

        Vec3 current = target.getDeltaMovement();
        double finalY = Math.min(1.1, Math.max(current.y, vy));
        target.setDeltaMovement(
                clamp(current.x * 0.25 + vx, -1.9, 1.9),
                finalY,
                clamp(current.z * 0.25 + vz, -1.9, 1.9)
        );
        syncVelocity(target);
        recordTargetPush(target.getUUID(), now);

        targetLevel.sendParticles(ParticleTypes.PORTAL,
                target.getX(), target.getY() + 0.6, target.getZ(),
                8, 0.25, 0.25, 0.25, 0.12);

        if (ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.push", ctx.bound().targetName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        finalizeCurse(ctx, dollStack, tier, false);
        return CurseResult.success(target);
    }

    public static CurseResult applyBurn(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                        ItemStack dollStack, VoodooTier tier, boolean fromHandCombo) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyBurn(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.BURN, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        target.igniteForSeconds(fromHandCombo ? 5.0f : 3.0f);
        float damage = scaleDamage(fromHandCombo ? 2.5f : 1.5f, tier, target);
        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().onFire(), damage);

        targetLevel.sendParticles(ParticleTypes.FLAME,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                10, 0.3, 0.35, 0.3, 0.04);

        if (fromHandCombo && ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.fire", ctx.bound().targetName())
                            .withStyle(ChatFormatting.GOLD));
        }

        finalizeCurse(ctx, dollStack, tier, fromHandCombo);
        return CurseResult.success(target);
    }

    public static CurseResult applyLava(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                        ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyLava(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.LAVA, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        target.igniteForSeconds(6.0f);

        float lavaDamage = scaleDamage(4.0f, tier, target);
        boolean hurt = VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().lava(), lavaDamage);

        VoodooConfig config = VoodooCraft.getConfig();
        if (tier == VoodooTier.ABYSSAL && config.tier3LavaPiercesFireResistance
                && (!hurt || target.fireImmune() || target.hasEffect(MobEffects.FIRE_RESISTANCE))) {
            float pierceDamage = scaleDamage(3.5f, tier, target);
            VoodooDamageHelper.hurt(targetLevel, target, magicOrIndirect(targetLevel, ctx.owner()), pierceDamage);
            targetLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    14, 0.35, 0.4, 0.35, 0.05);
        } else {
            targetLevel.sendParticles(ParticleTypes.LAVA,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.3, 0.3, 0.3, 0.05);
        }

        finalizeCurse(ctx, dollStack, tier, false);
        return CurseResult.success(target);
    }

    public static CurseResult applyDrown(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                         ItemStack dollStack, VoodooTier tier, boolean fromHandCombo) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyDrown(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.DROWN, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        int airDrain = fromHandCombo ? 100 : 55;
        int nextAir = Math.max(-20, target.getAirSupply() - airDrain);
        target.setAirSupply(nextAir);

        targetLevel.sendParticles(ParticleTypes.BUBBLE_POP,
                target.getX(), target.getEyeY(), target.getZ(),
                8, 0.3, 0.2, 0.3, 0.03);
        targetLevel.sendParticles(ParticleTypes.SPLASH,
                target.getX(), target.getEyeY(), target.getZ(),
                8, 0.25, 0.2, 0.25, 0.05);
        targetLevel.sendParticles(ParticleTypes.FALLING_WATER,
                target.getX(), target.getEyeY(), target.getZ(),
                5, 0.25, 0.2, 0.25, 0.02);

        if (nextAir <= 0) {
            float drownDamage = scaleDamage(fromHandCombo ? 3.0f : 2.0f, tier, target);
            VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().drown(), drownDamage);
        }

        if (fromHandCombo && ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.drown", ctx.bound().targetName())
                            .withStyle(ChatFormatting.AQUA));
        }

        finalizeCurse(ctx, dollStack, tier, fromHandCombo);
        return CurseResult.success(target);
    }

    /**
     * Smooth per-tick oxygen drain while a bound Voodoo Doll sits submerged in water or a water cauldron.
     * Drains 6 air/tick to overcome vanilla's +4/tick dry-land air recovery (net -2 air/tick), preventing
     * HUD bubble flickering, and only triggers Ward deflection or drowning damage when oxygen hits -20.
     *
     * @return {@link CurseResult#FAILED} while smoothly draining air, or a triggered result when a
     *         drowning hurt or Ward deflection occurs.
     */
    public static CurseResult tickSubmergedDrown(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                                 ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> tickSubmergedDrown(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();

        int nextAir = Math.max(-20, target.getAirSupply() - 6);
        target.setAirSupply(nextAir);

        if (targetLevel.getGameTime() % 5 == 0) {
            targetLevel.sendParticles(ParticleTypes.BUBBLE_POP,
                    target.getX(), target.getEyeY(), target.getZ(),
                    6, 0.3, 0.2, 0.3, 0.03);
            targetLevel.sendParticles(ParticleTypes.SPLASH,
                    target.getX(), target.getEyeY(), target.getZ(),
                    5, 0.25, 0.2, 0.25, 0.05);
            targetLevel.sendParticles(ParticleTypes.FALLING_WATER,
                    target.getX(), target.getEyeY(), target.getZ(),
                    4, 0.25, 0.2, 0.25, 0.02);
        }

        if (nextAir > -20) {
            return CurseResult.FAILED;
        }

        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.DROWN, dollStack, tier);
        if (wardBlock != null) {
            target.setAirSupply(150);
            return wardBlock;
        }

        target.setAirSupply(0);
        float drownDamage = scaleDamage(2.0f, tier, target);
        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().drown(), drownDamage);

        finalizeCurse(ctx, dollStack, tier, false);
        return CurseResult.success(target);
    }

    public static CurseResult applyVoid(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                        ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyVoid(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.VOID, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();

        Vec3 vel = target.getDeltaMovement();
        target.setDeltaMovement(vel.x * 0.5, Math.min(vel.y - 0.35, -0.45), vel.z * 0.5);
        syncVelocity(target);

        float voidDamage = scaleDamage(6.0f, tier, target);
        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().fellOutOfWorld(), voidDamage);

        targetLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                18, 0.4, 0.5, 0.4, 0.15);
        targetLevel.sendParticles(ParticleTypes.SOUL,
                target.getX(), target.getY() + 0.5, target.getZ(),
                6, 0.3, 0.3, 0.3, 0.04);

        finalizeCurse(ctx, dollStack, tier, false);
        return CurseResult.success(target);
    }

    public static CurseResult applyPrick(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                         ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyPrick(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.PRICK, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        float damage = scaleDamage(1.5f, tier, target);
        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().cactus(), damage);

        targetLevel.sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                6, 0.25, 0.25, 0.25, 0.05);

        finalizeCurse(ctx, dollStack, tier, false);
        return CurseResult.success(target);
    }

    public static CurseResult applyFreeze(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                          ItemStack dollStack, VoodooTier tier, boolean fromHandCombo) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyFreeze(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.FREEZE, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();

        int interval = Math.max(1, VoodooCraft.getConfig().worldHazardTickInterval);
        int required = Math.max(20, target.getTicksRequiredToFreeze());
        int maxFreeze = required + 80;
        int decayCompensation = interval * 2;
        int addedFreeze = fromHandCombo ? 70 : (decayCompensation + 12);
        int nextFrozen = Math.min(maxFreeze, target.getTicksFrozen() + addedFreeze);
        target.setTicksFrozen(nextFrozen);

        boolean fullyFrozen = nextFrozen >= required;
        int slownessDuration = fromHandCombo ? 80 : (interval + 25);
        int slownessAmplifier = fullyFrozen ? 1 : 0;
        target.addEffect(new MobEffectInstance(slownessEffect(), slownessDuration, slownessAmplifier));

        if (fullyFrozen && (fromHandCombo || (targetLevel.getGameTime() / interval) % 2 == 0)) {
            float damage = scaleDamage(fromHandCombo ? 2.5f : 1.5f, tier, target);
            VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().freeze(), damage);
        }

        targetLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                fullyFrozen ? 14 : 8, 0.35, 0.35, 0.35, 0.04);

        finalizeCurse(ctx, dollStack, tier, fromHandCombo);
        return CurseResult.success(target);
    }

    public static CurseResult applyAnvil(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                         ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyAnvil(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.ANVIL, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        Entity attacker = ctx.owner() != null ? ctx.owner() : target;
        float damage = scaleDamage(6.0f, tier, target);

        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().anvil(attacker), damage);
        target.addEffect(new MobEffectInstance(slownessEffect(), 100, 1));
        target.addEffect(new MobEffectInstance(nauseaEffect(), 100, 0));

        targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9f, 0.85f);
        targetLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                target.getX(), target.getY() + target.getBbHeight(), target.getZ(),
                12, 0.35, 0.25, 0.35, 0.05);

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyExplosion(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                             ItemStack dollStack, VoodooTier tier, float sourceDamage) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyExplosion(sourceLevel, originPos, owner, dollStack, tier, sourceDamage));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.EXPLOSION, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        float baseDamage = Math.max(4.0f, Math.min(12.0f, sourceDamage));
        float damage = scaleDamage(baseDamage, tier, target);

        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().explosion(ctx.owner(), ctx.owner()), damage);
        Vec3 knock = new Vec3(
                (targetLevel.getRandom().nextDouble() - 0.5) * 0.9,
                0.55,
                (targetLevel.getRandom().nextDouble() - 0.5) * 0.9
        );
        target.setDeltaMovement(target.getDeltaMovement().add(knock));
        syncVelocity(target);

        targetLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                16, 0.45, 0.45, 0.45, 0.08);
        targetLevel.sendParticles(ParticleTypes.FLAME,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                10, 0.35, 0.35, 0.35, 0.06);

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyLightning(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                             ItemStack dollStack, VoodooTier tier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyLightning(sourceLevel, originPos, owner, dollStack, tier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.LIGHTNING, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();

        //? if >=26.2 {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(targetLevel, EntitySpawnReason.TRIGGERED);
        //?} else if >=1.21.11 {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(targetLevel, EntitySpawnReason.TRIGGERED);
        *///?} else {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(targetLevel);
        *///?}
        if (bolt != null) {
            bolt.setPos(target.getX(), target.getY(), target.getZ());
            bolt.setVisualOnly(true);
            if (ctx.owner() != null) {
                bolt.setCause(ctx.owner());
            }
            targetLevel.addFreshEntity(bolt);
        }

        target.igniteForSeconds(4.0f);
        float damage = scaleDamage(6.0f, tier, target);
        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().lightningBolt(), damage);

        targetLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                18, 0.4, 0.6, 0.4, 0.15);

        if (ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.lightning", ctx.bound().targetName())
                            .withStyle(ChatFormatting.YELLOW));
        }

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyPotionEffects(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                                 ItemStack dollStack, VoodooTier tier,
                                                 Iterable<MobEffectInstance> effects, @Nullable Entity potionSource) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyPotionEffects(sourceLevel, originPos, owner, dollStack, tier, effects, potionSource));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.POTION, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        boolean appliedAny = false;

        for (MobEffectInstance instance : effects) {
            MobEffect effect = instance.getEffect().value();
            //? if >=26.2 {
            if (effect.isInstantaneous()) {
                effect.applyInstantaneousEffect(targetLevel, potionSource, ctx.owner(), target,
                        instance.getAmplifier(), 1.0);
                appliedAny = true;
            } else {
                int scaledDuration = Math.max(20, (int) (instance.getDuration() * Math.min(1.5f, tier.settings().damageMultiplier)));
                target.addEffect(new MobEffectInstance(
                        instance.getEffect(),
                        scaledDuration,
                        instance.getAmplifier(),
                        instance.isAmbient(),
                        instance.isVisible(),
                        instance.showIcon()
                ), ctx.owner());
                appliedAny = true;
            }
            //?} else if >=1.21.11 {
            /*if (effect.isInstantenous()) {
                effect.applyInstantenousEffect(targetLevel, potionSource, ctx.owner(), target,
                        instance.getAmplifier(), 1.0);
                appliedAny = true;
            } else {
                int scaledDuration = Math.max(20, (int) (instance.getDuration() * Math.min(1.5f, tier.settings().damageMultiplier)));
                target.addEffect(new MobEffectInstance(
                        instance.getEffect(),
                        scaledDuration,
                        instance.getAmplifier(),
                        instance.isAmbient(),
                        instance.isVisible(),
                        instance.showIcon()
                ), ctx.owner());
                appliedAny = true;
            }
            *///?} else {
            /*if (effect.isInstantenous()) {
                effect.applyInstantenousEffect(potionSource, ctx.owner(), target,
                        instance.getAmplifier(), 1.0);
                appliedAny = true;
            } else {
                int scaledDuration = Math.max(20, (int) (instance.getDuration() * Math.min(1.5f, tier.settings().damageMultiplier)));
                target.addEffect(new MobEffectInstance(
                        instance.getEffect(),
                        scaledDuration,
                        instance.getAmplifier(),
                        instance.isAmbient(),
                        instance.isVisible(),
                        instance.showIcon()
                ), ctx.owner());
                appliedAny = true;
            }
            *///?}
        }

        if (!appliedAny) {
            return CurseResult.FAILED;
        }

        targetLevel.sendParticles(ParticleTypes.WITCH,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                12, 0.35, 0.4, 0.35, 0.04);

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyFallDamage(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                              ItemStack dollStack, VoodooTier tier,
                                              float fallBlocks, float fallMultiplier) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyFallDamage(sourceLevel, originPos, owner, dollStack, tier, fallBlocks, fallMultiplier));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        float rawFall = calculateRawFallDamage(fallBlocks, fallMultiplier, VoodooCraft.getConfig().minFallDamageBlocks);
        if (rawFall <= 0.0f) {
            return CurseResult.FAILED;
        }

        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.FALL, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        float damage = scaleDamage(rawFall, tier, target);

        VoodooDamageHelper.hurt(targetLevel, target, targetLevel.damageSources().fall(), damage);
        targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                fallBlocks >= 8.0f ? SoundEvents.PLAYER_BIG_FALL : SoundEvents.PLAYER_SMALL_FALL,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        targetLevel.sendParticles(ParticleTypes.CLOUD,
                target.getX(), target.getY() + 0.1, target.getZ(),
                12, 0.35, 0.1, 0.35, 0.04);
        targetLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                Math.min(12, Math.max(3, (int) Math.ceil(damage / 2.0f))), 0.25, 0.25, 0.25, 0.05);

        if (ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            String formattedBlocks = String.format(Locale.ROOT, "%.1f", fallBlocks);
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.curse.fall", formattedBlocks, ctx.bound().targetName())
                            .withStyle(ChatFormatting.GOLD));
        }

        finalizeCurse(ctx, dollStack, tier, true);
        return CurseResult.success(target);
    }

    public static CurseResult applyPortalTeleport(ServerLevel sourceLevel, ItemEntity dollEntity,
                                                  @Nullable ServerPlayer owner, ItemStack dollStack,
                                                  VoodooTier tier, Portal portal, BlockPos portalPos,
                                                  boolean isEndPortal) {
        if (TARGET_OVERRIDE.get() == null && VoodooDollItem.isSoulLinkDoll(dollStack)) {
            return dispatchAcrossTargets(sourceLevel, dollStack, () -> applyPortalTeleport(sourceLevel, dollEntity, owner, dollStack, tier, portal, portalPos, isEndPortal));
        }
        ResolvedContext ctx = resolveAndValidate(sourceLevel, dollEntity.position(), owner, dollStack, tier, true);
        if (ctx == null) {
            return CurseResult.FAILED;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        long now = sourceLevel.getServer().overworld().getGameTime();
        if (isOnTargetPortalCooldown(target.getUUID(), now, 60L)) {
            return CurseResult.FAILED;
        }

        if (!target.canUsePortal(false)) {
            if (ctx.owner() != null) {
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.curse.portal_immune", ctx.bound().targetName())
                                .withStyle(ChatFormatting.RED));
            }
            return CurseResult.FAILED;
        }

        ResourceKey<Level> expectedDest;
        if (isEndPortal) {
            expectedDest = sourceLevel.dimension().equals(Level.END) ? Level.OVERWORLD : Level.END;
        } else {
            expectedDest = sourceLevel.dimension().equals(Level.NETHER) ? Level.OVERWORLD : Level.NETHER;
        }
        if (sourceLevel.getServer().getLevel(expectedDest) == null) {
            return CurseResult.FAILED;
        }
        if (expectedDest.equals(targetLevel.dimension())) {
            if (ctx.owner() != null) {
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.curse.portal_same_dimension", ctx.bound().targetName())
                                .withStyle(ChatFormatting.YELLOW));
            }
            return CurseResult.FAILED;
        }

        CurseResult wardBlock = checkAndConsumeWard(ctx, VoodooCurseType.PORTAL, dollStack, tier);
        if (wardBlock != null) {
            return wardBlock;
        }

        //? if >=1.21.11 {
        TeleportTransition rawTransition = portal.getPortalDestination(
                sourceLevel, isEndPortal ? target : dollEntity, portalPos);
        if (rawTransition == null || rawTransition.newLevel() == null) {
            return CurseResult.FAILED;
        }
        ServerLevel destLevel = rawTransition.newLevel();
        if (destLevel.dimension().equals(targetLevel.dimension())) {
            if (ctx.owner() != null) {
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.curse.portal_same_dimension", ctx.bound().targetName())
                                .withStyle(ChatFormatting.YELLOW));
            }
            return CurseResult.FAILED;
        }
        TeleportTransition transition = rawTransition;
        if (!isEndPortal) {
            Vec3 safePos = PortalShape.findCollisionFreePosition(
                    rawTransition.position(), destLevel, target, target.getDimensions(target.getPose()));
            transition = new TeleportTransition(
                    destLevel,
                    safePos,
                    Vec3.ZERO,
                    target.getYRot(),
                    target.getXRot(),
                    TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
            );
        }
        //?} else {
        /*DimensionTransition rawTransition = portal.getPortalDestination(
                sourceLevel, isEndPortal ? target : dollEntity, portalPos);
        if (rawTransition == null || rawTransition.newLevel() == null) {
            return CurseResult.FAILED;
        }
        ServerLevel destLevel = rawTransition.newLevel();
        if (destLevel.dimension().equals(targetLevel.dimension())) {
            if (ctx.owner() != null) {
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.curse.portal_same_dimension", ctx.bound().targetName())
                                .withStyle(ChatFormatting.YELLOW));
            }
            return CurseResult.FAILED;
        }
        DimensionTransition transition = rawTransition;
        if (!isEndPortal) {
            Vec3 safePos = PortalShape.findCollisionFreePosition(
                    rawTransition.pos(), destLevel, target, target.getDimensions(target.getPose()));
            transition = new DimensionTransition(
                    destLevel,
                    safePos,
                    Vec3.ZERO,
                    target.getYRot(),
                    target.getXRot(),
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET)
            );
        }
        *///?}

        if (target.isPassenger()) {
            target.stopRiding();
        }

        targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.75f, 1.0f);
        targetLevel.sendParticles(ParticleTypes.PORTAL,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                24, 0.4, 0.5, 0.4, 0.25);
        targetLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                16, 0.35, 0.45, 0.35, 0.15);

        //? if >=1.21.11 {
        Entity moved = target.teleport(transition);
        //?} else {
        /*Entity moved = target.changeDimension(transition);
        *///?}
        if (moved == null) {
            return CurseResult.FAILED;
        }

        moved.setPortalCooldown();
        recordTargetPortal(target.getUUID(), now);

        ServerLevel arrivedLevel = moved.level() instanceof ServerLevel sl ? sl : destLevel;
        arrivedLevel.playSound(null, moved.getX(), moved.getY(), moved.getZ(),
                SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.75f, 1.0f);
        arrivedLevel.sendParticles(ParticleTypes.PORTAL,
                moved.getX(), moved.getY() + moved.getBbHeight() * 0.5, moved.getZ(),
                24, 0.4, 0.5, 0.4, 0.25);
        arrivedLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                moved.getX(), moved.getY() + moved.getBbHeight() * 0.5, moved.getZ(),
                16, 0.35, 0.45, 0.35, 0.15);

        if (ctx.owner() != null && VoodooDollItem.isBound(dollStack)) {
            ResourceKey<Level> arrivedDim = arrivedLevel.dimension();
            String msgKey;
            ChatFormatting color;
            if (arrivedDim.equals(Level.NETHER)) {
                msgKey = "message.voodoocraft.curse.portal_nether";
                color = ChatFormatting.GOLD;
            } else if (arrivedDim.equals(Level.END)) {
                msgKey = "message.voodoocraft.curse.portal_end";
                color = ChatFormatting.DARK_PURPLE;
            } else {
                msgKey = "message.voodoocraft.curse.portal_overworld";
                color = ChatFormatting.AQUA;
            }
            sendOverlay(ctx.owner(),
                    Component.translatable(msgKey, ctx.bound().targetName()).withStyle(color));
        }

        LivingEntity finalTarget = moved instanceof LivingEntity movedLiving ? movedLiving : target;
        ResolvedContext postCtx = new ResolvedContext(arrivedLevel, finalTarget, ctx.owner(), ctx.bound());
        finalizeCurse(postCtx, dollStack, tier, true);
        return CurseResult.success(finalTarget);
    }

    /**
     * Checks whether an Occult Circle Ritual targeting {@code target} is blocked by a bound
     * Voodoo Ward (carried in inventory or stored in a Voodoo Ward Table), consuming charges
     * and triggering the Ward's audio/visual/Totem animation if absorbed.
     *
     * @return {@code true} if a Voodoo Ward absorbed and blocked the ritual.
     */
    public static boolean tryBlockRitualWithWard(ServerLevel altarLevel, LivingEntity target,
                                                 @Nullable ServerPlayer initiator, VoodooCurseType curseType) {
        if (target == null || !(target.level() instanceof ServerLevel targetLevel)) {
            return false;
        }
        BoundTarget synthetic = new BoundTarget(
                target.getUUID(),
                target.getName().getString(),
                target instanceof Player,
                "",
                initiator != null ? Optional.of(initiator.getUUID()) : Optional.empty()
        );
        ResolvedContext ctx = new ResolvedContext(targetLevel, target, initiator, synthetic);
        CurseResult result = checkAndConsumeWard(ctx, curseType, ItemStack.EMPTY, VoodooTier.ABYSSAL);
        return result != null && result.blockedByWard();
    }

    // -------------------------------------------------------------------------
    // Core Target Resolution, Validation, Ward Deflection & Feedback
    // -------------------------------------------------------------------------

    @Nullable
    private static ResolvedContext resolveAndValidate(ServerLevel sourceLevel, Vec3 originPos,
                                                      @Nullable ServerPlayer explicitOwner,
                                                      ItemStack dollStack, VoodooTier tier,
                                                      boolean notifyErrors) {
        BoundTarget override = TARGET_OVERRIDE.get();
        boolean isSoulLinkOverride = override != null;
        BoundTarget bound = isSoulLinkOverride ? override : VoodooDollItem.getBoundTarget(dollStack);
        if (bound == null) {
            if (notifyErrors && explicitOwner != null) {
                sendOverlay(explicitOwner,
                        Component.translatable("message.voodoocraft.curse.unbound").withStyle(ChatFormatting.GRAY));
            }
            return null;
        }

        MinecraftServer server = sourceLevel.getServer();
        ServerPlayer owner = explicitOwner;
        if (owner == null && bound.ownerUuid().isPresent()) {
            owner = server.getPlayerList().getPlayer(bound.ownerUuid().get());
        }

        ServerLevel targetLevel = null;
        LivingEntity target = null;

        Entity localEntity = sourceLevel.getEntity(bound.targetUuid());
        if (localEntity instanceof LivingEntity living) {
            targetLevel = sourceLevel;
            target = living;
        }

        if (target == null) {
            for (ServerLevel otherLevel : server.getAllLevels()) {
                if (otherLevel == sourceLevel) {
                    continue;
                }
                Entity found = otherLevel.getEntity(bound.targetUuid());
                if (found instanceof LivingEntity living) {
                    if (!tier.settings().crossDimensional) {
                        if (notifyErrors && owner != null) {
                            sendOverlay(owner,
                                    Component.translatable("message.voodoocraft.curse.wrong_dimension")
                                            .withStyle(ChatFormatting.RED));
                        }
                        return null;
                    }
                    targetLevel = otherLevel;
                    target = living;
                    break;
                }
            }
        }

        if (target == null && bound.isPlayer()) {
            ServerPlayer onlineTarget = server.getPlayerList().getPlayer(bound.targetUuid());
            if (onlineTarget != null && onlineTarget.level() instanceof ServerLevel onlineLevel) {
                if (onlineLevel != sourceLevel && !tier.settings().crossDimensional) {
                    if (notifyErrors && owner != null) {
                        sendOverlay(owner,
                                Component.translatable("message.voodoocraft.curse.wrong_dimension")
                                        .withStyle(ChatFormatting.RED));
                    }
                    return null;
                }
                targetLevel = onlineLevel;
                target = onlineTarget;
            }
        }

        if (target != null && (!target.isAlive() || target.isDeadOrDying() || target.isRemoved())) {
            if (!isSoulLinkOverride && tier.settings().unbindOnTargetDeath) {
                VoodooDollItem.clearBoundTarget(dollStack);
                if (owner != null) {
                    VoodooWorldEngine.notifyDollAutoUnbound(owner, dollStack);
                }
                return null;
            }
            if (notifyErrors && owner != null) {
                sendOverlay(owner,
                        Component.translatable("message.voodoocraft.curse.target_not_found")
                                .withStyle(ChatFormatting.GRAY));
            }
            return null;
        }

        if (target == null || targetLevel == null) {
            if (!isSoulLinkOverride && explicitOwner != null && tier.settings().unbindOnTargetDeath && !bound.isPlayer()) {
                VoodooDollItem.clearBoundTarget(dollStack);
                VoodooWorldEngine.notifyDollAutoUnbound(explicitOwner, dollStack);
                return null;
            }
            if (notifyErrors && owner != null) {
                sendOverlay(owner,
                        Component.translatable("message.voodoocraft.curse.target_not_found")
                                .withStyle(ChatFormatting.GRAY));
            }
            return null;
        }

        VoodooConfig config = VoodooCraft.getConfig();
        if (target instanceof Player && !config.allowPvpPlayers) {
            if (notifyErrors && owner != null) {
                sendOverlay(owner,
                        Component.translatable("message.voodoocraft.taglock.invalid_target")
                                .withStyle(ChatFormatting.RED));
            }
            return null;
        }

        if (!isSoulLinkOverride && VoodooDamageHelper.isBoss(target) && !tier.settings().canBindBosses) {
            if (notifyErrors && owner != null) {
                sendOverlay(owner,
                        Component.translatable("message.voodoocraft.taglock.invalid_target")
                                .withStyle(ChatFormatting.RED));
            }
            return null;
        }

        VoodooConfig.TierSettings settings = tier.settings();
        if (targetLevel == sourceLevel && settings.maxRange >= 0.0) {
            double maxDistSqr = settings.maxRange * settings.maxRange;
            if (originPos.distanceToSqr(target.position()) > maxDistSqr) {
                if (notifyErrors && owner != null) {
                    sendOverlay(owner,
                            Component.translatable("message.voodoocraft.curse.out_of_range")
                                    .withStyle(ChatFormatting.RED));
                }
                return null;
            }
        }

        return new ResolvedContext(targetLevel, target, owner, bound);
    }

    @Nullable
    private static CurseResult checkAndConsumeWard(ResolvedContext ctx, VoodooCurseType curseType,
                                                   ItemStack dollStack, VoodooTier tier) {
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableVoodooWard) {
            return null;
        }

        LivingEntity target = ctx.target();
        UUID targetUuid = target.getUUID();
        ServerLevel targetLevel = ctx.targetLevel();
        MinecraftServer server = targetLevel.getServer();

        // Void curses shatter at most 1 whole Ward (never spilling into a second Ward).
        int cost = curseType == VoodooCurseType.VOID ? Integer.MAX_VALUE : curseType.wardChargeCost();

        // Priority 1A: target player's own offhand & inventory (must be bound to targetUuid).
        ItemStack wardStack = ItemStack.EMPTY;
        ServerPlayer wardCarrier = null;
        if (target instanceof ServerPlayer victimSp) {
            wardStack = findBoundWardInInventory(victimSp, targetUuid);
            if (!wardStack.isEmpty()) {
                wardCarrier = victimSp;
            }
        }

        // Priority 1B: any online player carrying a Ward bound to target (e.g. protecting a pet mob or friend).
        if (wardStack.isEmpty()) {
            for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                if (online == target) {
                    continue;
                }
                if (!config.wardTableCrossDimensional && online.level() != targetLevel) {
                    continue;
                }
                ItemStack candidate = findBoundWardInInventory(online, targetUuid);
                if (!candidate.isEmpty()) {
                    wardStack = candidate;
                    wardCarrier = online;
                    break;
                }
            }
        }

        if (!wardStack.isEmpty()) {
            boolean shattered = VoodooWardItem.consumeCharges(wardStack, cost);

            targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    shattered ? SoundEvents.TOTEM_USE : SoundEvents.BELL_RESONATE,
                    SoundSource.PLAYERS, 0.85f, shattered ? 0.9f : 1.4f);
            targetLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    shattered ? 28 : 14, 0.4, 0.5, 0.4, 0.16);
            targetLevel.sendParticles(ParticleTypes.ENCHANT,
                    target.getX(), target.getY() + 1.0, target.getZ(),
                    12, 0.35, 0.4, 0.35, 0.2);

            if (target instanceof ServerPlayer victimSp) {
                sendOverlay(victimSp,
                        Component.translatable(shattered
                                        ? "message.voodoocraft.ward.broken"
                                        : "message.voodoocraft.ward.blocked_victim")
                                .withStyle(shattered ? ChatFormatting.GOLD : ChatFormatting.AQUA));
                VoodooDamageHelper.awardAdvancement(victimSp, "ward_protection");
                if (shattered) {
                    ModNetworking.sendWardActivation(victimSp);
                }
            } else if (wardCarrier != null) {
                sendOverlay(wardCarrier,
                        Component.translatable(shattered
                                        ? "message.voodoocraft.ward.broken"
                                        : "message.voodoocraft.ward.blocked_victim")
                                .withStyle(shattered ? ChatFormatting.GOLD : ChatFormatting.AQUA));
                VoodooDamageHelper.awardAdvancement(wardCarrier, "ward_protection");
                if (shattered) {
                    ModNetworking.sendWardActivation(wardCarrier);
                }
            }

            if (shattered) {
                handleWardShatterUnbind(ctx, dollStack, target);
                return CurseResult.BLOCKED_SHATTERED;
            }

            if (ctx.owner() != null && ctx.owner() != target) {
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.ward.blocked_attacker", target.getDisplayName())
                                .withStyle(ChatFormatting.RED));
            }

            return CurseResult.BLOCKED;
        }

        // Priority 2: any Voodoo Ward Table holding a Ward bound to targetUuid (players AND mobs).
        if (config.enableWardTable) {
            WardTableSavedData.RemoteWardConsumeResult tableResult = WardTableSavedData.get(server)
                    .tryConsumeWardForTarget(
                            server,
                            target,
                            cost,
                            config.wardTableCrossDimensional,
                            config.wardTableWorksUnloaded
                    );
            if (tableResult.absorbed()) {
                boolean shattered = tableResult.wardShattered();
                targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                        shattered ? SoundEvents.TOTEM_USE : SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.9f, shattered ? 0.95f : 1.35f);
                targetLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        14, 0.45, 0.5, 0.45, 0.05);
                targetLevel.sendParticles(ParticleTypes.END_ROD,
                        target.getX(), target.getY() + 1.0, target.getZ(),
                        10, 0.35, 0.45, 0.35, 0.04);
                targetLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        shattered ? 28 : 8, 0.4, 0.5, 0.4, 0.16);

                if (target instanceof ServerPlayer victimSp) {
                    VoodooDamageHelper.awardAdvancement(victimSp, "ward_protection");
                    if (shattered) {
                        ModNetworking.sendWardActivation(victimSp);
                        sendOverlay(victimSp,
                                Component.translatable("message.voodoocraft.ward.table_shattered",
                                                tableResult.remainingTableWards())
                                        .withStyle(ChatFormatting.GOLD));
                    } else {
                        sendOverlay(victimSp,
                                Component.translatable("message.voodoocraft.ward.table_absorbed",
                                                tableResult.remainingTableCharges())
                                        .withStyle(ChatFormatting.AQUA));
                    }
                }

                if (shattered) {
                    handleWardShatterUnbind(ctx, dollStack, target);
                    return CurseResult.BLOCKED_SHATTERED;
                }

                if (ctx.owner() != null && ctx.owner() != target) {
                    sendOverlay(ctx.owner(),
                            Component.translatable("message.voodoocraft.ward.blocked_attacker",
                                            target.getDisplayName())
                                    .withStyle(ChatFormatting.RED));
                }

                return CurseResult.BLOCKED;
            }
        }

        return null;
    }

    private static void handleWardShatterUnbind(ResolvedContext ctx, ItemStack dollStack, LivingEntity victim) {
        if (!dollStack.isEmpty() && dollStack.getItem() instanceof VoodooDollItem
                && VoodooCraft.getConfig().unbindOnWardShatter) {
            Component dollName = dollStack.getHoverName().copy();
            RitualDollData ritual = VoodooDollItem.getRitualData(dollStack);
            if (ritual != null && ritual.isSoulLink()) {
                ritual.linkGroupId().ifPresent(gid -> SoulLinkManager.severGroupById(ctx.targetLevel().getServer(), gid));
                VoodooDollItem.clearRitualData(dollStack);
            } else {
                VoodooDollItem.clearBoundTarget(dollStack);
            }
            if (ctx.owner() != null) {
                if (ctx.owner().level() instanceof ServerLevel ownerLevel) {
                    ownerLevel.playSound(null, ctx.owner().getX(), ctx.owner().getY(), ctx.owner().getZ(),
                            SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9f, 0.85f);
                }
                sendOverlay(ctx.owner(),
                        Component.translatable("message.voodoocraft.ward.bond_shattered",
                                        victim.getDisplayName(), dollName)
                                .withStyle(ChatFormatting.RED));
            }
        } else if (ctx.owner() != null && ctx.owner() != victim) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.ward.blocked_attacker", victim.getDisplayName())
                            .withStyle(ChatFormatting.RED));
        }
    }

    private static ItemStack findBoundWardInInventory(Player player, UUID targetUuid) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof VoodooWardItem && VoodooWardItem.isBoundTo(offhand, targetUuid)) {
            return offhand;
        }
        Inventory inventory = player.getInventory();
        int size = inventory.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate.getItem() instanceof VoodooWardItem && VoodooWardItem.isBoundTo(candidate, targetUuid)) {
                return candidate;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void finalizeCurse(ResolvedContext ctx, ItemStack dollStack, VoodooTier tier,
                                      boolean sendVictimAlert) {
        if (VoodooCraft.getConfig().enableVictimFeedback) {
            LivingEntity target = ctx.target();
            ServerLevel targetLevel = ctx.targetLevel();
            targetLevel.sendParticles(ParticleTypes.PORTAL,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.3, 0.35, 0.3, 0.12);
            targetLevel.sendParticles(ParticleTypes.SOUL,
                    target.getX(), target.getY() + target.getBbHeight() * 0.4, target.getZ(),
                    4, 0.25, 0.25, 0.25, 0.02);
            targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.SOUL_ESCAPE.value(), SoundSource.AMBIENT, 0.45f, 0.85f);

            if (sendVictimAlert && target instanceof ServerPlayer victimPlayer) {
                sendOverlay(victimPlayer,
                        Component.translatable("message.voodoocraft.curse.victim_felt")
                                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            }
        }

        if (ctx.owner() != null) {
            VoodooDamageHelper.awardAdvancement(ctx.owner(), "first_curse");
        }

        LivingEntity target = ctx.target();
        if ((!target.isAlive() || target.isDeadOrDying())
                && tier.settings().unbindOnTargetDeath
                && VoodooDollItem.isBound(dollStack)) {
            VoodooDollItem.clearBoundTarget(dollStack);
            if (ctx.owner() != null) {
                VoodooWorldEngine.notifyDollAutoUnbound(ctx.owner(), dollStack);
            }
        }
    }

    private static float scaleDamage(float baseDamage, VoodooTier tier, LivingEntity target) {
        float scaled = baseDamage * tier.settings().damageMultiplier;
        if (VoodooDamageHelper.isBoss(target)) {
            scaled *= VoodooCraft.getConfig().bossDamageMultiplier;
        }
        return Math.max(0.5f, scaled);
    }

    private static DamageSource magicOrIndirect(ServerLevel level, @Nullable Entity attacker) {
        DamageSources sources = level.damageSources();
        return attacker != null ? sources.indirectMagic(attacker, attacker) : sources.magic();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Nullable
    public static ServerPlayer findOwnerPlayer(ServerLevel level, @Nullable UUID ownerUuid,
                                               @Nullable BoundTarget bound) {
        MinecraftServer server = level.getServer();
        if (ownerUuid != null) {
            ServerPlayer player = server.getPlayerList().getPlayer(ownerUuid);
            if (player != null) {
                return player;
            }
        }
        if (bound != null && bound.ownerUuid().isPresent()) {
            return server.getPlayerList().getPlayer(bound.ownerUuid().get());
        }
        return null;
    }
}
