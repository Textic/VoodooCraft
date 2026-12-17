package com.voodoocraft.ritual;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.engine.VoodooCurseType;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Executes the Occult Circle Rituals for Soul Swap, Summoning (with dramatic countdown warning),
 * and Hex Transfer (harmful status dumping + vitality drain).
 */
public final class OccultRitualEngine {

    private static final class PendingSummon {
        final ResourceKey<Level> altarDimension;
        final BlockPos altarPos;
        @Nullable
        final UUID initiatorUuid;
        final UUID targetUuid;
        final String targetName;
        final int circleTier;
        int remainingTicks;
        int elapsedTicks;

        PendingSummon(ResourceKey<Level> altarDimension, BlockPos altarPos,
                      @Nullable UUID initiatorUuid, UUID targetUuid, String targetName,
                      int circleTier, int warningTicks) {
            this.altarDimension = altarDimension;
            this.altarPos = altarPos.immutable();
            this.initiatorUuid = initiatorUuid;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.circleTier = circleTier;
            this.remainingTicks = warningTicks;
        }
    }

    private static final List<PendingSummon> PENDING_SUMMONS = new CopyOnWriteArrayList<>();

    private OccultRitualEngine() {
    }

    /**
     * Cross-version safe teleport supporting both same-dimension and cross-dimension travel.
     */
    public static boolean teleportEntity(LivingEntity entity, ServerLevel destLevel,
                                         double x, double y, double z, float yRot, float xRot) {
        if (entity == null || destLevel == null) {
            return false;
        }
        if (entity.isPassenger()) {
            entity.stopRiding();
        }
        //? if >=1.21.11 {
        return entity.teleportTo(destLevel, x, y, z, Set.of(), yRot, xRot, false);
        //?} else {
        /*return entity.teleportTo(destLevel, x, y, z, Set.of(), yRot, xRot);
        *///?}
    }

    /**
     * Swaps the exact world position, dimension, and facing of 2 targets:
     * 1 offered soul swaps {@code initiator <-> souls.get(0)};
     * 2 offered souls swap {@code souls.get(0) <-> souls.get(1)}.
     */
    public static boolean executeSoulSwap(ServerLevel altarLevel, BlockPos altarPos,
                                          @Nullable ServerPlayer initiator,
                                          List<BoundTarget> souls, int circleTier) {
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enableSoulSwapRitual) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.altar.ritual_disabled")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        if (souls == null || souls.isEmpty()) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.altar.need_souls", 1)
                                .withStyle(ChatFormatting.YELLOW));
            }
            return false;
        }

        LivingEntity entityA;
        LivingEntity entityB;
        if (souls.size() == 1) {
            if (initiator == null || !initiator.isAlive()) {
                return false;
            }
            entityA = initiator;
            entityB = SoulLinkManager.resolveLivingEntity(server, souls.get(0).targetUuid());
        } else {
            entityA = SoulLinkManager.resolveLivingEntity(server, souls.get(0).targetUuid());
            entityB = SoulLinkManager.resolveLivingEntity(server, souls.get(1).targetUuid());
        }

        if (entityA == null || entityB == null
                || !entityA.isAlive() || entityA.isDeadOrDying() || entityA.isRemoved()
                || !entityB.isAlive() || entityB.isDeadOrDying() || entityB.isRemoved()
                || entityA.getUUID().equals(entityB.getUUID())
                || !(entityA.level() instanceof ServerLevel levelA)
                || !(entityB.level() instanceof ServerLevel levelB)) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.curse.target_not_found")
                                .withStyle(ChatFormatting.GRAY));
            }
            return false;
        }

        if (!config.allowPvpPlayers) {
            boolean aDisallowed = entityA instanceof Player && (initiator == null || !entityA.getUUID().equals(initiator.getUUID()));
            boolean bDisallowed = entityB instanceof Player && (initiator == null || !entityB.getUUID().equals(initiator.getUUID()));
            if (aDisallowed || bDisallowed) {
                if (initiator != null) {
                    VoodooEffectDispatcher.sendOverlay(initiator,
                            Component.translatable("message.voodoocraft.taglock.invalid_target")
                                    .withStyle(ChatFormatting.RED));
                }
                return false;
            }
        }

        if ((VoodooDamageHelper.isBoss(entityA) || VoodooDamageHelper.isBoss(entityB)) && !config.allowBossSwap) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.ritual.swap.boss_blocked")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        boolean crossDim = !levelA.dimension().equals(levelB.dimension())
                || !levelA.dimension().equals(altarLevel.dimension())
                || !levelB.dimension().equals(altarLevel.dimension());
        if (crossDim && circleTier < 3) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.curse.wrong_dimension")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        if ((initiator == null || !entityA.getUUID().equals(initiator.getUUID()))
                && VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, entityA, initiator, VoodooCurseType.SOUL_SWAP)) {
            return false;
        }
        if ((initiator == null || !entityB.getUUID().equals(initiator.getUUID()))
                && VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, entityB, initiator, VoodooCurseType.SOUL_SWAP)) {
            return false;
        }

        Vec3 posA = entityA.position();
        float yRotA = entityA.getYRot();
        float xRotA = entityA.getXRot();
        String nameA = entityA.getName().getString();

        Vec3 posB = entityB.position();
        float yRotB = entityB.getYRot();
        float xRotB = entityB.getXRot();
        String nameB = entityB.getName().getString();

        spawnTeleportBurst(levelA, posA, entityA.getBbHeight());
        spawnTeleportBurst(levelB, posB, entityB.getBbHeight());

        teleportEntity(entityA, levelB, posB.x, posB.y, posB.z, yRotB, xRotB);
        teleportEntity(entityB, levelA, posA.x, posA.y, posA.z, yRotA, xRotA);

        spawnTeleportBurst(levelB, posB, entityA.getBbHeight());
        spawnTeleportBurst(levelA, posA, entityB.getBbHeight());

        Component completeMsg = Component.translatable("message.voodoocraft.ritual.swap.complete", nameA, nameB)
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
        if (entityA instanceof ServerPlayer spA) {
            VoodooEffectDispatcher.sendOverlay(spA, completeMsg);
        }
        if (entityB instanceof ServerPlayer spB) {
            VoodooEffectDispatcher.sendOverlay(spB, completeMsg);
        }
        if (initiator != null
                && !initiator.getUUID().equals(entityA.getUUID())
                && !initiator.getUUID().equals(entityB.getUUID())) {
            VoodooEffectDispatcher.sendOverlay(initiator, completeMsg);
        }

        return true;
    }

    /**
     * Begins a delayed Summoning countdown that warns the target and pulls them onto the Voodoo Altar.
     */
    public static boolean startSummonRitual(ServerLevel altarLevel, BlockPos altarPos,
                                            @Nullable ServerPlayer initiator,
                                            BoundTarget targetSpec, int circleTier) {
        if (targetSpec == null) {
            return false;
        }
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enableSummonRitual) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.altar.ritual_disabled")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        LivingEntity target = SoulLinkManager.resolveLivingEntity(server, targetSpec.targetUuid());
        if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.curse.target_not_found")
                                .withStyle(ChatFormatting.GRAY));
            }
            return false;
        }

        if (target instanceof Player && !config.allowPvpPlayers
                && (initiator == null || !target.getUUID().equals(initiator.getUUID()))) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.taglock.invalid_target")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        if (target instanceof EnderDragon || (VoodooDamageHelper.isBoss(target) && !config.allowBossSwap)) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.ritual.swap.boss_blocked")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        boolean crossDim = !target.level().dimension().equals(altarLevel.dimension());
        if (crossDim && circleTier < 3) {
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator,
                        Component.translatable("message.voodoocraft.curse.wrong_dimension")
                                .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        int warningTicks = Math.max(20, config.summonWarningTicks);
        long warningSeconds = Math.max(1L, (warningTicks + 19L) / 20L);
        String targetName = target.getName().getString();

        PENDING_SUMMONS.add(new PendingSummon(
                altarLevel.dimension(),
                altarPos,
                initiator != null ? initiator.getUUID() : null,
                target.getUUID(),
                targetName,
                circleTier,
                warningTicks
        ));

        if (initiator != null) {
            VoodooEffectDispatcher.sendOverlay(initiator,
                    Component.translatable("message.voodoocraft.ritual.summon.started", targetName, warningSeconds)
                            .withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (target instanceof ServerPlayer victimPlayer) {
            VoodooEffectDispatcher.sendOverlay(victimPlayer,
                    Component.translatable("message.voodoocraft.ritual.summon.victim_warning", warningSeconds)
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            if (victimPlayer.level() instanceof ServerLevel vLevel) {
                vLevel.playSound(null, victimPlayer.getX(), victimPlayer.getY(), victimPlayer.getZ(),
                        SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.85f, 0.8f);
            }
        }
        return true;
    }

    /**
     * Dumps every harmful status effect from {@code initiator} onto {@code targetSpec} and drains
     * magic damage to heal the initiator for 50% of damage dealt.
     */
    public static boolean executeHexTransfer(ServerLevel altarLevel, BlockPos altarPos,
                                             ServerPlayer initiator, BoundTarget targetSpec) {
        if (initiator == null || targetSpec == null) {
            return false;
        }
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enableHexTransferRitual) {
            VoodooEffectDispatcher.sendOverlay(initiator,
                    Component.translatable("message.voodoocraft.altar.ritual_disabled")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        if (targetSpec.targetUuid().equals(initiator.getUUID())) {
            VoodooEffectDispatcher.sendOverlay(initiator,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        LivingEntity target = SoulLinkManager.resolveLivingEntity(server, targetSpec.targetUuid());
        if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()
                || !(target.level() instanceof ServerLevel targetLevel)) {
            VoodooEffectDispatcher.sendOverlay(initiator,
                    Component.translatable("message.voodoocraft.curse.target_not_found")
                            .withStyle(ChatFormatting.GRAY));
            return false;
        }

        if (target instanceof Player && !config.allowPvpPlayers) {
            VoodooEffectDispatcher.sendOverlay(initiator,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        if (VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, target, initiator, VoodooCurseType.HEX_TRANSFER)) {
            return false;
        }

        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance inst : new ArrayList<>(initiator.getActiveEffects())) {
            if (!inst.getEffect().value().isBeneficial()) {
                harmful.add(inst);
            }
        }

        for (MobEffectInstance inst : harmful) {
            target.addEffect(new MobEffectInstance(
                    inst.getEffect(),
                    inst.getDuration(),
                    inst.getAmplifier(),
                    inst.isAmbient(),
                    inst.isVisible(),
                    inst.showIcon()
            ), initiator);
            initiator.removeEffect(inst.getEffect());
        }

        float drainDamage = Math.max(0.0f, config.hexTransferDrainDamage);
        if (VoodooDamageHelper.isBoss(target)) {
            drainDamage *= config.bossDamageMultiplier;
        }
        if (drainDamage > 0.0f) {
            boolean hurt = VoodooDamageHelper.hurt(
                    targetLevel, target, VoodooDamageHelper.magicDamage(targetLevel, initiator), drainDamage);
            if (hurt) {
                initiator.heal(drainDamage * 0.5f);
            }
        }

        targetLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.WITCH_CELEBRATE, SoundSource.PLAYERS, 0.85f, 0.75f);
        targetLevel.sendParticles(ParticleTypes.WITCH,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                20, 0.4, 0.5, 0.4, 0.06);
        targetLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                10, 0.3, 0.4, 0.3, 0.04);

        if (initiator.level() instanceof ServerLevel iLevel) {
            iLevel.playSound(null, initiator.getX(), initiator.getY(), initiator.getZ(),
                    SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.85f, 1.25f);
            iLevel.sendParticles(ParticleTypes.HEART,
                    initiator.getX(), initiator.getY() + 1.2, initiator.getZ(),
                    8, 0.35, 0.3, 0.35, 0.03);
            iLevel.sendParticles(ParticleTypes.WITCH,
                    initiator.getX(), initiator.getY() + 1.0, initiator.getZ(),
                    10, 0.3, 0.4, 0.3, 0.04);
        }

        VoodooEffectDispatcher.sendOverlay(initiator,
                Component.translatable("message.voodoocraft.ritual.hex.complete",
                                harmful.size(), target.getName().getString())
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        if (target instanceof ServerPlayer victimPlayer) {
            VoodooEffectDispatcher.sendOverlay(victimPlayer,
                    Component.translatable("message.voodoocraft.ritual.hex.victim")
                            .withStyle(ChatFormatting.DARK_RED));
        }

        return true;
    }

    /**
     * Ticks pending Summoning rituals each server tick.
     */
    public static void tickServer(MinecraftServer server) {
        if (PENDING_SUMMONS.isEmpty()) {
            return;
        }
        Iterator<PendingSummon> it = PENDING_SUMMONS.iterator();
        while (it.hasNext()) {
            PendingSummon summon = it.next();
            ServerLevel altarLevel = server.getLevel(summon.altarDimension);
            if (altarLevel == null || !altarLevel.getBlockState(summon.altarPos).is(ModBlocks.voodooAltar())) {
                PENDING_SUMMONS.remove(summon);
                continue;
            }

            LivingEntity target = SoulLinkManager.resolveLivingEntity(server, summon.targetUuid);
            if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
                PENDING_SUMMONS.remove(summon);
                continue;
            }

            summon.remainingTicks--;
            summon.elapsedTicks++;

            if (summon.elapsedTicks % 4 == 0) {
                double angle = summon.elapsedTicks * 0.5;
                double radius = 0.85;
                double ox = Math.cos(angle) * radius;
                double oz = Math.sin(angle) * radius;
                double rise = (summon.elapsedTicks % 24) * 0.08;

                altarLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        summon.altarPos.getX() + 0.5 + ox,
                        summon.altarPos.getY() + 1.0 + rise,
                        summon.altarPos.getZ() + 0.5 + oz,
                        4, 0.08, 0.1, 0.08, 0.05);
                altarLevel.sendParticles(ParticleTypes.FLAME,
                        summon.altarPos.getX() + 0.5 - ox,
                        summon.altarPos.getY() + 1.0 + rise,
                        summon.altarPos.getZ() + 0.5 - oz,
                        2, 0.05, 0.08, 0.05, 0.01);

                if (target.level() instanceof ServerLevel tLevel) {
                    tLevel.sendParticles(ParticleTypes.PORTAL,
                            target.getX() + ox, target.getY() + 0.5 + rise, target.getZ() + oz,
                            5, 0.12, 0.15, 0.12, 0.08);
                    tLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                            target.getX() - ox, target.getY() + 0.5 + rise, target.getZ() - oz,
                            4, 0.1, 0.15, 0.1, 0.06);
                }
            }

            if (summon.remainingTicks > 0) {
                continue;
            }

            PENDING_SUMMONS.remove(summon);

            ServerPlayer initiator = summon.initiatorUuid != null
                    ? server.getPlayerList().getPlayer(summon.initiatorUuid)
                    : null;

            boolean crossDim = !target.level().dimension().equals(altarLevel.dimension());
            if (crossDim && summon.circleTier < 3) {
                continue;
            }
            if ((initiator == null || !target.getUUID().equals(initiator.getUUID()))
                    && VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, target, initiator, VoodooCurseType.SUMMON)) {
                continue;
            }

            if (target.level() instanceof ServerLevel originLevel) {
                spawnTeleportBurst(originLevel, target.position(), target.getBbHeight());
            }

            double destX = summon.altarPos.getX() + 0.5;
            double destY = summon.altarPos.getY() + 1.05;
            double destZ = summon.altarPos.getZ() + 0.5;
            teleportEntity(target, altarLevel, destX, destY, destZ, target.getYRot(), target.getXRot());

            spawnCosmeticLightning(altarLevel, destX, destY, destZ);
            spawnTeleportBurst(altarLevel, new Vec3(destX, destY, destZ), target.getBbHeight());

            Component doneMsg = Component.translatable("message.voodoocraft.ritual.summon.complete", summon.targetName)
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
            if (initiator != null) {
                VoodooEffectDispatcher.sendOverlay(initiator, doneMsg);
            }
            if (target instanceof ServerPlayer victimPlayer
                    && (initiator == null || !victimPlayer.getUUID().equals(initiator.getUUID()))) {
                VoodooEffectDispatcher.sendOverlay(victimPlayer, doneMsg);
            }
        }
    }

    /**
     * Cancels any pending Summoning rituals anchored to a broken Voodoo Altar.
     */
    public static void onAltarBroken(ServerLevel level, BlockPos altarPos) {
        if (PENDING_SUMMONS.isEmpty()) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        PENDING_SUMMONS.removeIf(s -> dim.equals(s.altarDimension) && altarPos.equals(s.altarPos));
    }

    private static void spawnTeleportBurst(ServerLevel level, Vec3 pos, float height) {
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.9f);
        level.sendParticles(ParticleTypes.PORTAL,
                pos.x, pos.y + height * 0.5, pos.z,
                26, 0.4, 0.5, 0.4, 0.25);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                pos.x, pos.y + height * 0.5, pos.z,
                18, 0.35, 0.45, 0.35, 0.15);
    }

    private static void spawnCosmeticLightning(ServerLevel level, double x, double y, double z) {
        //? if >=26.2 {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        //?} else if >=1.21.11 {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        *///?} else {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        *///?}
        if (bolt != null) {
            bolt.setPos(x, y, z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }
}
