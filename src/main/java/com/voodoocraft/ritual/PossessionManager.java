package com.voodoocraft.ritual;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.engine.VoodooCurseType;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drives server-side Puppet Possession trance sessions.
 * Pins the caster at their Voodoo Altar while forwarding client WASD/jump/sneak/look inputs to the
 * bound victim, syncing victim camera smoothly via {@link ClientboundPlayerLookAtPacket}, and
 * breaking the trance immediately if the caster takes damage, the altar is broken, or time expires.
 */
public final class PossessionManager {

    private enum EndReason {
        NORMAL,
        CASTER_DAMAGED
    }

    private static final class PossessionSession {
        final UUID casterUuid;
        final UUID targetUuid;
        final String targetName;
        final ResourceKey<Level> altarDimension;
        final BlockPos altarPos;
        final Vec3 casterAnchorPos;
        int remainingTicks;
        float lastCasterHealth;
        int tickCounter;

        PossessionSession(UUID casterUuid, UUID targetUuid, String targetName,
                          ResourceKey<Level> altarDimension, BlockPos altarPos,
                          Vec3 casterAnchorPos, int durationTicks, float casterHealth) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.altarDimension = altarDimension;
            this.altarPos = altarPos.immutable();
            this.casterAnchorPos = casterAnchorPos;
            this.remainingTicks = durationTicks;
            this.lastCasterHealth = casterHealth;
        }
    }

    private static final Map<UUID, PossessionSession> ACTIVE_BY_CASTER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> TARGET_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private PossessionManager() {
    }

    /**
     * Initiates a Puppet Possession trance from {@code caster} onto {@code targetSpec}.
     *
     * @return {@code true} if the possession session began successfully.
     */
    public static boolean startPossession(ServerLevel altarLevel, BlockPos altarPos,
                                          ServerPlayer caster, BoundTarget targetSpec, int circleTier) {
        if (caster == null || targetSpec == null) {
            return false;
        }
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enablePossessionRitual) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.altar.ritual_disabled")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        if (ACTIVE_BY_CASTER.containsKey(caster.getUUID())) {
            return false;
        }

        if (targetSpec.targetUuid().equals(caster.getUUID())) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        LivingEntity target = SoulLinkManager.resolveLivingEntity(server, targetSpec.targetUuid());
        if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.curse.target_not_found")
                            .withStyle(ChatFormatting.GRAY));
            return false;
        }

        if (target instanceof Player && !config.allowPvpPlayers) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        if (VoodooDamageHelper.isBoss(target) && !config.allowBossPossession) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.ritual.possession.boss_blocked")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        boolean sameDimension = target.level().dimension().equals(altarLevel.dimension());
        if (!sameDimension && circleTier < 3) {
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.curse.wrong_dimension")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        long now = server.overworld().getGameTime();
        Long cooldownUntil = TARGET_COOLDOWN_UNTIL.get(target.getUUID());
        if (cooldownUntil != null && now < cooldownUntil) {
            long remainingSec = Math.max(1L, (cooldownUntil - now + 19L) / 20L);
            VoodooEffectDispatcher.sendOverlay(caster,
                    Component.translatable("message.voodoocraft.ritual.possession.cooldown", remainingSec)
                            .withStyle(ChatFormatting.YELLOW));
            return false;
        }

        if (VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, target, caster, VoodooCurseType.POSSESSION)) {
            return false;
        }

        int durationTicks = Math.max(40, config.possessionDurationTicks);
        String targetName = target.getName().getString();
        PossessionSession session = new PossessionSession(
                caster.getUUID(),
                target.getUUID(),
                targetName,
                altarLevel.dimension(),
                altarPos,
                caster.position(),
                durationTicks,
                caster.getHealth()
        );
        ACTIVE_BY_CASTER.put(caster.getUUID(), session);

        ModNetworking.sendPuppetState(caster, new PuppetStatePayload(target.getId(), true, durationTicks, targetName));

        altarLevel.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.7f);
        altarLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                24, 0.4, 0.6, 0.4, 0.15);

        if (target.level() instanceof ServerLevel tLevel) {
            tLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9f, 0.65f);
            tLevel.sendParticles(ParticleTypes.WITCH,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    18, 0.35, 0.5, 0.35, 0.05);
        }

        VoodooEffectDispatcher.sendOverlay(caster,
                Component.translatable("message.voodoocraft.ritual.possession.started", targetName)
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        if (target instanceof ServerPlayer victimPlayer) {
            VoodooEffectDispatcher.sendOverlay(victimPlayer,
                    Component.translatable("message.voodoocraft.ritual.possession.victim_warning")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }

        return true;
    }

    /**
     * Handles C2S {@link PuppetControlPayload} packets sent each client tick by the possessing player.
     */
    public static void handleControlInput(ServerPlayer caster, PuppetControlPayload input) {
        if (caster == null || input == null) {
            return;
        }
        PossessionSession session = ACTIVE_BY_CASTER.get(caster.getUUID());
        if (session == null) {
            return;
        }
        MinecraftServer server = caster.level().getServer();
        if (server == null) {
            return;
        }

        if (input.releaseEarly()) {
            endSession(server, session, EndReason.NORMAL);
            return;
        }

        LivingEntity target = SoulLinkManager.resolveLivingEntity(server, session.targetUuid);
        if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
            endSession(server, session, EndReason.NORMAL);
            return;
        }

        float forward = sanitizeUnit(input.forward());
        float strafe = sanitizeUnit(input.strafe());
        float yRot = Float.isFinite(input.yRot()) ? input.yRot() : target.getYRot();
        float xRot = Float.isFinite(input.xRot()) ? Math.max(-90.0f, Math.min(90.0f, input.xRot())) : target.getXRot();

        double yawRad = Math.toRadians(yRot);
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double sx = Math.cos(yawRad);
        double sz = Math.sin(yawRad);

        double moveX = fx * forward + sx * strafe;
        double moveZ = fz * forward + sz * strafe;
        double horizLen = Math.hypot(moveX, moveZ);
        if (horizLen > 1.0) {
            moveX /= horizLen;
            moveZ /= horizLen;
        }

        double speed = input.sneak() ? 0.13 : 0.28;
        Vec3 currentVel = target.getDeltaMovement();
        double vy = (input.jump() && target.onGround()) ? 0.42 : currentVel.y;

        if (horizLen > 0.01 || (input.jump() && target.onGround())) {
            target.setDeltaMovement(moveX * speed, vy, moveZ * speed);
        } else {
            target.setDeltaMovement(currentVel.x * 0.45, vy, currentVel.z * 0.45);
        }
        VoodooEffectDispatcher.syncVelocity(target);

        target.setYRot(yRot);
        target.setYHeadRot(yRot);
        target.setYBodyRot(yRot);
        target.setXRot(xRot);
        target.setShiftKeyDown(input.sneak());

        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        if (target instanceof ServerPlayer victimPlayer
                && victimPlayer.connection != null
                && (session.tickCounter % 2 == 0)) {
            double pitchRad = Math.toRadians(xRot);
            double cosPitch = Math.cos(pitchRad);
            double dx = -Math.sin(yawRad) * cosPitch;
            double dy = -Math.sin(pitchRad);
            double dz = Math.cos(yawRad) * cosPitch;
            victimPlayer.connection.send(new ClientboundPlayerLookAtPacket(
                    EntityAnchorArgument.Anchor.EYES,
                    victimPlayer.getX() + dx * 16.0,
                    victimPlayer.getEyeY() + dy * 16.0,
                    victimPlayer.getZ() + dz * 16.0
            ));
        }
    }

    /**
     * Per-server-tick maintenance of active possession trances.
     */
    public static void tickServer(MinecraftServer server) {
        if (ACTIVE_BY_CASTER.isEmpty()) {
            return;
        }
        for (PossessionSession session : new ArrayList<>(ACTIVE_BY_CASTER.values())) {
            ServerPlayer caster = server.getPlayerList().getPlayer(session.casterUuid);
            if (caster == null || !caster.isAlive() || caster.isDeadOrDying() || caster.isRemoved()) {
                endSession(server, session, EndReason.NORMAL);
                continue;
            }

            LivingEntity target = SoulLinkManager.resolveLivingEntity(server, session.targetUuid);
            if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
                endSession(server, session, EndReason.NORMAL);
                continue;
            }

            if (caster.getHealth() < session.lastCasterHealth - 0.1f) {
                caster.addEffect(new MobEffectInstance(nauseaEffect(), 80, 0));
                endSession(server, session, EndReason.CASTER_DAMAGED);
                continue;
            }
            session.lastCasterHealth = caster.getHealth();

            ServerLevel altarLevel = server.getLevel(session.altarDimension);
            if (altarLevel == null || !altarLevel.getBlockState(session.altarPos).is(ModBlocks.voodooAltar())) {
                endSession(server, session, EndReason.NORMAL);
                continue;
            }

            // Pin caster body at the altar anchor
            Vec3 cVel = caster.getDeltaMovement();
            caster.setDeltaMovement(0.0, Math.min(0.0, cVel.y), 0.0);
            if (caster.position().distanceToSqr(session.casterAnchorPos) > 0.35 * 0.35) {
                caster.teleportTo(session.casterAnchorPos.x, session.casterAnchorPos.y, session.casterAnchorPos.z);
            }
            VoodooEffectDispatcher.syncVelocity(caster);

            session.remainingTicks--;
            session.tickCounter++;

            if (session.remainingTicks <= 0) {
                endSession(server, session, EndReason.NORMAL);
                continue;
            }

            if (session.tickCounter % 4 == 0) {
                double angle = session.tickCounter * 0.45;
                double ox = Math.cos(angle) * 0.7;
                double oz = Math.sin(angle) * 0.7;
                if (caster.level() instanceof ServerLevel cLevel) {
                    cLevel.sendParticles(ParticleTypes.PORTAL,
                            caster.getX() + ox, caster.getY() + 1.0, caster.getZ() + oz,
                            3, 0.08, 0.15, 0.08, 0.03);
                    cLevel.sendParticles(ParticleTypes.WITCH,
                            caster.getX() - ox, caster.getY() + 1.2, caster.getZ() - oz,
                            2, 0.05, 0.1, 0.05, 0.01);
                }
                if (target.level() instanceof ServerLevel tLevel) {
                    tLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                            target.getX() + ox, target.getY() + target.getBbHeight() * 0.6, target.getZ() + oz,
                            3, 0.1, 0.15, 0.1, 0.04);
                }
            }

            if (session.tickCounter % 20 == 0) {
                int secondsLeft = Math.max(1, (session.remainingTicks + 19) / 20);
                VoodooEffectDispatcher.sendOverlay(caster,
                        Component.translatable("message.voodoocraft.ritual.possession.active",
                                        session.targetName, secondsLeft)
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    /**
     * Immediately ends any possession session involving {@code deadEntity} as caster or victim.
     */
    public static void onEntityDeath(@Nullable LivingEntity deadEntity) {
        if (deadEntity == null || ACTIVE_BY_CASTER.isEmpty()) {
            return;
        }
        MinecraftServer server = deadEntity.level().getServer();
        if (server == null) {
            return;
        }
        UUID deadUuid = deadEntity.getUUID();
        for (PossessionSession session : new ArrayList<>(ACTIVE_BY_CASTER.values())) {
            if (deadUuid.equals(session.casterUuid) || deadUuid.equals(session.targetUuid)) {
                endSession(server, session, EndReason.NORMAL);
            }
        }
    }

    /**
     * Immediately ends any possession session anchored to a broken Voodoo Altar.
     */
    public static void onAltarBroken(ServerLevel level, BlockPos altarPos) {
        if (ACTIVE_BY_CASTER.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        ResourceKey<Level> dim = level.dimension();
        for (PossessionSession session : new ArrayList<>(ACTIVE_BY_CASTER.values())) {
            if (dim.equals(session.altarDimension) && altarPos.equals(session.altarPos)) {
                endSession(server, session, EndReason.NORMAL);
            }
        }
    }

    private static void endSession(MinecraftServer server, PossessionSession session, EndReason reason) {
        if (ACTIVE_BY_CASTER.remove(session.casterUuid, session)) {
            int cdTicks = Math.max(0, VoodooCraft.getConfig().possessionCooldownTicks);
            long now = server.overworld().getGameTime();
            if (cdTicks > 0) {
                if (TARGET_COOLDOWN_UNTIL.size() > 512) {
                    TARGET_COOLDOWN_UNTIL.entrySet().removeIf(e -> now >= e.getValue());
                }
                TARGET_COOLDOWN_UNTIL.put(session.targetUuid, now + cdTicks);
            }

            LivingEntity target = SoulLinkManager.resolveLivingEntity(server, session.targetUuid);
            if (target != null && !(target instanceof Player)) {
                target.setShiftKeyDown(false);
            }

            ServerPlayer caster = server.getPlayerList().getPlayer(session.casterUuid);
            if (caster != null) {
                ModNetworking.sendPuppetState(caster, new PuppetStatePayload(-1, false, 0, ""));
                if (caster.level() instanceof ServerLevel cLevel) {
                    cLevel.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                            SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8f, 1.15f);
                }
                Component msg = reason == EndReason.CASTER_DAMAGED
                        ? Component.translatable("message.voodoocraft.ritual.possession.broken_damage")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        : Component.translatable("message.voodoocraft.ritual.possession.ended")
                                .withStyle(ChatFormatting.LIGHT_PURPLE);
                VoodooEffectDispatcher.sendOverlay(caster, msg);
            }
        }
    }

    private static float sanitizeUnit(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(-1.0f, Math.min(1.0f, value));
    }

    private static Holder<MobEffect> nauseaEffect() {
        //? if >=1.21.11 {
        return MobEffects.NAUSEA;
        //?} else {
        /*return MobEffects.CONFUSION;
        *///?}
    }
}
