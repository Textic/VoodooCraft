package com.voodoocraft.ritual;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.engine.VoodooCurseType;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.menu.PuppetInventoryMenu;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.network.PuppetControlPayload;
import com.voodoocraft.network.PuppetHotbarPayload;
import com.voodoocraft.network.PuppetStatePayload;
import com.voodoocraft.network.PuppetVictimControlPayload;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
//? if >=1.21.11 {
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
//?} else {
/*import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
*///?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.entity.projectile.EvokerFangs;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
//?} else {
/*import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.WitherSkull;
*///?}
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=26.3 {
import net.minecraft.world.item.component.SwingAnimation;
//?}
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drives server-side Puppet Possession trance sessions.
 * <ul>
 *     <li>For controlled players: forwards live inputs directly to the victim's client via
 *         {@link PuppetVictimControlPayload} so movement runs natively with zero rubberbanding.</li>
 *     <li>For controlled mobs: suppresses autonomous AI via {@code MobAiSuppressionMixin} and
 *         supports caster-triggered Left-Click melee attacks and Right-Click mob special abilities
 *         (Skeleton bow, Enderman teleport, Creeper ignite, Blaze/Ghast/Dragon fireballs,
 *         Wither skull, Warden sonic boom, Spider leap, Evoker fangs, Snow Golem snowball, etc.).</li>
 * </ul>
 */
public final class PossessionManager {

    private static final Set<String> FLYING_MOB_IDS = Set.of(
            "minecraft:ghast",
            "minecraft:blaze",
            "minecraft:wither",
            "minecraft:ender_dragon",
            "minecraft:phantom",
            "minecraft:bee",
            "minecraft:bat",
            "minecraft:parrot",
            "minecraft:vex",
            "minecraft:allay",
            "minecraft:breeze"
    );

    private enum EndReason {
        NORMAL,
        CASTER_DAMAGED
    }

    private static final class PossessionSession {
        final UUID casterUuid;
        final String casterName;
        final UUID targetUuid;
        final String targetName;
        final ResourceKey<Level> altarDimension;
        @Nullable
        final BlockPos altarPos;
        final Vec3 casterAnchorPos;
        int remainingTicks;
        float lastCasterHealth;
        int tickCounter;
        int attackCooldown;
        int abilityCooldown;
        @Nullable
        BlockPos miningPos;
        float miningProgress;
        int miningCooldown;
        int miningSwingTicks;

        PossessionSession(UUID casterUuid, String casterName, UUID targetUuid, String targetName,
                          ResourceKey<Level> altarDimension, @Nullable BlockPos altarPos,
                          Vec3 casterAnchorPos, int durationTicks, float casterHealth) {
            this.casterUuid = casterUuid;
            this.casterName = casterName;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.altarDimension = altarDimension;
            this.altarPos = altarPos != null ? altarPos.immutable() : null;
            this.casterAnchorPos = casterAnchorPos;
            this.remainingTicks = durationTicks;
            this.lastCasterHealth = casterHealth;
            // 0.5s (10-tick) startup grace cooldown so casting the Possession Doll via Right-Click
            // never immediately triggers a Creeper explosion or mob special ability on tick 1
            this.abilityCooldown = 10;
            this.attackCooldown = 6;
        }
    }

    private static final Map<UUID, PossessionSession> ACTIVE_BY_CASTER = new ConcurrentHashMap<>();
    private static final Map<UUID, PossessionSession> ACTIVE_BY_TARGET = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> TARGET_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private PossessionManager() {
    }

    public static boolean isPossessedEntity(@Nullable Entity entity) {
        return entity != null && ACTIVE_BY_TARGET.containsKey(entity.getUUID());
    }

    public static boolean isCaster(@Nullable UUID playerUuid) {
        return playerUuid != null && ACTIVE_BY_CASTER.containsKey(playerUuid);
    }

    public static boolean isVictim(@Nullable UUID playerUuid) {
        return playerUuid != null && ACTIVE_BY_TARGET.containsKey(playerUuid);
    }

    public static boolean isPossessing(@Nullable UUID casterUuid, @Nullable UUID targetUuid) {
        if (casterUuid == null || targetUuid == null) {
            return false;
        }
        PossessionSession session = ACTIVE_BY_CASTER.get(casterUuid);
        return session != null && targetUuid.equals(session.targetUuid);
    }

    /**
     * Relays server-side distance-filtered packets (such as {@code ClientboundSoundPacket},
     * {@code ClientboundSoundEntityPacket}, and {@code ClientboundLevelEventPacket}) emitted near
     * a possessed puppet to its controlling caster when the caster's real body is out of range.
     */
    public static void forwardBroadcastToCasters(
            @Nullable MinecraftServer server,
            @Nullable Player except,
            double x,
            double y,
            double z,
            double radius,
            ResourceKey<Level> dimension,
            @Nullable Packet<?> packet
    ) {
        if (ACTIVE_BY_CASTER.isEmpty() || server == null || packet == null || dimension == null || radius <= 0.0) {
            return;
        }
        double radiusSq = radius * radius;
        for (PossessionSession session : ACTIVE_BY_CASTER.values()) {
            ServerPlayer caster = server.getPlayerList().getPlayer(session.casterUuid);
            if (caster == null || caster.connection == null || caster == except) {
                continue;
            }
            LivingEntity target = SoulLinkManager.resolveLivingEntity(server, session.targetUuid);
            if (target == null || !target.level().dimension().equals(dimension)) {
                continue;
            }
            // Skip if vanilla PlayerList.broadcast already delivered this packet around the caster's body
            if (caster.level().dimension().equals(dimension)) {
                double cdx = x - caster.getX();
                double cdy = y - caster.getY();
                double cdz = z - caster.getZ();
                if (cdx * cdx + cdy * cdy + cdz * cdz < radiusSq) {
                    continue;
                }
            }
            double tdx = x - target.getX();
            double tdy = y - target.getY();
            double tdz = z - target.getZ();
            if (tdx * tdx + tdy * tdy + tdz * tdz < radiusSq) {
                caster.connection.send(packet);
            }
        }
    }

    /**
     * Spawns an item dropped by the caster while browsing a controlled victim player's inventory
     * directly at the victim's position instead of the caster's body at the Altar.
     */
    @Nullable
    public static ItemEntity dropItemAtVictim(ServerPlayer caster, ItemStack stack) {
        if (caster == null || stack == null || stack.isEmpty()) {
            return null;
        }
        PossessionSession session = ACTIVE_BY_CASTER.get(caster.getUUID());
        if (session == null || caster.level().getServer() == null) {
            return null;
        }
        LivingEntity target = SoulLinkManager.resolveLivingEntity(caster.level().getServer(), session.targetUuid);
        if (target == null || !(target.level() instanceof ServerLevel targetLevel)) {
            return null;
        }
        Vec3 look = target.getLookAngle();
        ItemEntity drop = new ItemEntity(
                targetLevel,
                target.getX() + look.x * 0.4,
                target.getEyeY() - 0.3,
                target.getZ() + look.z * 0.4,
                stack.copy()
        );
        drop.setDeltaMovement(look.x * 0.3, 0.15, look.z * 0.3);
        drop.setPickUpDelay(40);
        targetLevel.addFreshEntity(drop);
        return drop;
    }

    /**
     * Initiates a Puppet Possession trance from {@code caster} onto {@code targetSpec}.
     *
     * @return {@code true} if the possession session began successfully.
     */
    public static boolean startPossession(ServerLevel altarLevel, @Nullable BlockPos altarPos,
                                          ServerPlayer caster, BoundTarget targetSpec, int circleTier) {
        if (caster == null || targetSpec == null) {
            return false;
        }
        MinecraftServer server = altarLevel.getServer();
        VoodooConfig config = VoodooCraft.getConfig();
        if (!config.enableOccultRituals || !config.enablePossessionRitual) {
            return false;
        }
        if (ACTIVE_BY_CASTER.containsKey(caster.getUUID())) {
            return false;
        }
        if (targetSpec.targetUuid().equals(caster.getUUID())) {
            return false;
        }

        LivingEntity target = SoulLinkManager.resolveLivingEntity(server, targetSpec.targetUuid());
        if (target == null || !target.isAlive() || target.isDeadOrDying() || target.isRemoved()) {
            return false;
        }
        if (ACTIVE_BY_TARGET.containsKey(target.getUUID())) {
            return false;
        }
        if (target instanceof Player && !config.allowPvpPlayers) {
            return false;
        }
        if (VoodooDamageHelper.isBoss(target) && !config.allowBossPossession) {
            return false;
        }

        boolean sameDimension = target.level().dimension().equals(altarLevel.dimension());
        if (!sameDimension && circleTier < 3) {
            return false;
        }

        long now = server.overworld().getGameTime();
        Long cooldownUntil = TARGET_COOLDOWN_UNTIL.get(target.getUUID());
        if (cooldownUntil != null && now < cooldownUntil) {
            int secLeft = (int) Math.max(1L, (cooldownUntil - now + 19L) / 20L);
            VoodooEffectDispatcher.sendPriorityOverlay(caster,
                    Component.translatable("message.voodoocraft.ritual.possession.cooldown", secLeft)
                            .withStyle(ChatFormatting.YELLOW));
            altarLevel.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                    SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.PLAYERS, 0.7f, 0.55f);
            return false;
        }

        if (VoodooEffectDispatcher.tryBlockRitualWithWard(altarLevel, target, caster, VoodooCurseType.POSSESSION)) {
            return false;
        }

        int durationTicks = Math.max(40, config.possessionDurationTicks);
        String targetName = target.getName().getString();
        String casterName = caster.getName().getString();
        PossessionSession session = new PossessionSession(
                caster.getUUID(),
                casterName,
                target.getUUID(),
                targetName,
                altarLevel.dimension(),
                altarPos,
                caster.position(),
                durationTicks,
                caster.getHealth()
        );
        ACTIVE_BY_CASTER.put(caster.getUUID(), session);
        ACTIVE_BY_TARGET.put(target.getUUID(), session);

        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (target instanceof WitherBoss wither) {
            wither.setAlternativeTarget(0, 0);
            wither.setAlternativeTarget(1, 0);
            wither.setAlternativeTarget(2, 0);
        }

        // Notify caster client (camera attachment + zero-lag look)
        ModNetworking.sendPuppetState(caster, new PuppetStatePayload(
                target.getId(), PuppetStatePayload.MODE_CASTER, durationTicks, targetName
        ));

        // Notify controlled victim player (hide HUD + accept native client-driven controls)
        if (target instanceof ServerPlayer victimPlayer) {
            ModNetworking.sendPuppetState(victimPlayer, new PuppetStatePayload(
                    victimPlayer.getId(), PuppetStatePayload.MODE_VICTIM, durationTicks, casterName
            ));
            sendVictimHotbarToCaster(caster, victimPlayer);
        }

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

        int secondsLeft = Math.max(1, (durationTicks + 19) / 20);
        VoodooEffectDispatcher.sendPriorityOverlay(caster,
                Component.translatable("message.voodoocraft.ritual.possession.active", targetName, secondsLeft)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));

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

        // Controlled player: forward inputs straight to victim's client for native lag-free movement!
        if (target instanceof ServerPlayer victimPlayer) {
            if (input.selectedSlot() >= 0 && input.selectedSlot() < 9) {
                int currentVictimSlot = getSelectedHotbarSlot(victimPlayer);
                if (currentVictimSlot != input.selectedSlot()) {
                    setSelectedHotbarSlot(victimPlayer, input.selectedSlot());
                    if (victimPlayer.connection != null) {
                        //? if >=1.21.11 {
                        victimPlayer.connection.send(new ClientboundSetHeldSlotPacket(input.selectedSlot()));
                        //?} else {
                        /*victimPlayer.connection.send(new ClientboundSetCarriedItemPacket(input.selectedSlot()));
                        *///?}
                    }
                    sendVictimHotbarToCaster(caster, victimPlayer);
                }
            }

            if (input.openInventory()) {
                clearMiningProgress(victimPlayer, session);
                openVictimInventoryMenu(caster, victimPlayer, session);
                return;
            }

            ModNetworking.sendPuppetVictimControl(victimPlayer, new PuppetVictimControlPayload(
                    forward,
                    strafe,
                    input.jump(),
                    input.sneak(),
                    yRot,
                    xRot,
                    input.attack(),
                    input.use(),
                    session.remainingTicks
            ));

            victimPlayer.setYRot(yRot);
            victimPlayer.setXRot(xRot);

            boolean attackedEntity = false;
            if (input.attack() && session.attackCooldown <= 0) {
                attackedEntity = tryPlayerPuppetEntityAttack(victimPlayer, yRot, xRot);
                if (attackedEntity) {
                    session.attackCooldown = 8;
                    clearMiningProgress(victimPlayer, session);
                }
            }

            if (!attackedEntity && input.attackHeld()) {
                tickPlayerPuppetMining(caster, victimPlayer, session, yRot, xRot);
            } else {
                clearMiningProgress(victimPlayer, session);
            }

            if (input.use() && session.abilityCooldown <= 0) {
                session.abilityCooldown = 8;
                performPlayerPuppetUse(caster, victimPlayer, yRot, xRot);
            }
            return;
        }

        // Controlled Mob: apply smooth directional physics + caster look + Left-Click attack + Right-Click ability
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

        String entityId = EntityType.getKey(target.getType()).toString();
        boolean isDragon = target instanceof EnderDragon;
        boolean isWither = target instanceof WitherBoss;
        boolean flyingMob = isDragon || isWither || FLYING_MOB_IDS.contains(entityId) || target.isNoGravity();
        double baseSpeed = isDragon ? 0.72 : (isWither ? 0.45 : (flyingMob ? 0.38 : (input.sneak() ? 0.14 : 0.30)));
        Vec3 currentVel = target.getDeltaMovement();
        double vy;
        if (flyingMob) {
            double vSpeed = isDragon ? 0.42 : (isWither ? 0.46 : 0.28);
            if (input.jump()) {
                vy = vSpeed;
            } else if (input.sneak()) {
                vy = -vSpeed;
            } else {
                vy = currentVel.y * (isDragon ? 0.50 : 0.65);
            }
        } else if (target.isInWater()) {
            vy = input.jump() ? 0.22 : currentVel.y;
        } else {
            vy = (input.jump() && target.onGround()) ? 0.44 : currentVel.y;
        }

        double vx = horizLen > 0.01 ? moveX * baseSpeed : currentVel.x * 0.55;
        double vz = horizLen > 0.01 ? moveZ * baseSpeed : currentVel.z * 0.55;
        if (isDragon) {
            Vec3 dragonMotion = new Vec3(vx, vy, vz);
            target.setDeltaMovement(dragonMotion);
            target.move(MoverType.SELF, dragonMotion);
        } else if (horizLen > 0.01 || flyingMob || (input.jump() && (target.onGround() || target.isInWater()))) {
            target.setDeltaMovement(vx, vy, vz);
        } else {
            target.setDeltaMovement(currentVel.x * 0.50, vy, currentVel.z * 0.50);
        }
        VoodooEffectDispatcher.syncVelocity(target);

        // EnderDragon's 3D model and sub-parts are rotated 180 degrees from vanilla yRot
        float entityYaw = isDragon ? net.minecraft.util.Mth.wrapDegrees(yRot + 180.0f) : yRot;
        target.setYRot(entityYaw);
        target.yRotO = entityYaw;
        target.setYHeadRot(entityYaw);
        target.yHeadRotO = entityYaw;
        target.setYBodyRot(entityYaw);
        target.yBodyRotO = entityYaw;
        target.setXRot(xRot);
        target.xRotO = xRot;
        target.setShiftKeyDown(input.sneak());

        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();

            if (mob.level() instanceof ServerLevel mobLevel) {
                if ((input.attack() || input.attackHeld()) && session.attackCooldown <= 0) {
                    session.attackCooldown = 10;
                    performMobMeleeAttack(mobLevel, mob, yRot, xRot, entityId);
                }
                if (input.use() && session.abilityCooldown <= 0) {
                    int cd = performMobSpecialAbility(mobLevel, mob, yRot, xRot, entityId);
                    if (cd > 0) {
                        session.abilityCooldown = cd;
                    }
                }
            }
        }
    }

    private static boolean tryPlayerPuppetEntityAttack(ServerPlayer victim, float yRot, float xRot) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return false;
        }
        LivingEntity hit = findAimedLivingTarget(level, victim, yRot, xRot, 3.3);
        if (hit != null) {
            swingMainHand(victim);
            victim.attack(hit);
            return true;
        }
        return false;
    }

    private static void tickPlayerPuppetMining(ServerPlayer caster, ServerPlayer victim,
                                               PossessionSession session, float yRot, float xRot) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 eye = victim.getEyePosition();
        Vec3 end = eye.add(directionFromRot(yRot, xRot).scale(4.5));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, victim
        ));
        if (hit.getType() != HitResult.Type.BLOCK) {
            clearMiningProgress(victim, session);
            if (session.attackCooldown <= 0) {
                session.attackCooldown = 8;
                swingMainHand(victim);
            }
            return;
        }
        BlockPos targetPos = hit.getBlockPos();
        BlockState state = level.getBlockState(targetPos);
        if (state.isAir() || (!victim.hasInfiniteMaterials() && state.getDestroySpeed(level, targetPos) < 0.0f)) {
            clearMiningProgress(victim, session);
            return;
        }
        if (session.miningCooldown > 0) {
            return;
        }
        if (!targetPos.equals(session.miningPos)) {
            clearMiningProgress(victim, session);
            session.miningPos = targetPos.immutable();
            session.miningProgress = 0.0f;
            session.miningSwingTicks = 0;
        }
        if (session.miningSwingTicks % 6 == 0) {
            swingMainHand(victim);
        }
        session.miningSwingTicks++;

        float delta = victim.hasInfiniteMaterials() ? 1.0f : state.getDestroyProgress(victim, level, targetPos);
        if (delta <= 0.0f) {
            return;
        }
        session.miningProgress += delta;
        if (session.miningProgress >= 1.0f) {
            level.destroyBlockProgress(victim.getId(), targetPos, -1);
            victim.gameMode.destroyBlock(targetPos);
            session.miningPos = null;
            session.miningProgress = 0.0f;
            session.miningCooldown = 4;
            sendVictimHotbarToCaster(caster, victim);
        } else {
            int stage = Math.min(9, Math.max(0, (int) (session.miningProgress * 10.0f)));
            level.destroyBlockProgress(victim.getId(), targetPos, stage);
        }
    }

    private static void clearMiningProgress(@Nullable LivingEntity target, PossessionSession session) {
        if (session.miningPos != null) {
            if (target != null && target.level() instanceof ServerLevel level) {
                level.destroyBlockProgress(target.getId(), session.miningPos, -1);
            }
            session.miningPos = null;
            session.miningProgress = 0.0f;
            session.miningSwingTicks = 0;
        }
    }

    private static void performPlayerPuppetUse(ServerPlayer caster, ServerPlayer victim, float yRot, float xRot) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack main = victim.getMainHandItem();
        if (main.getItem() instanceof BowItem || main.getItem() instanceof CrossbowItem) {
            shootArrowFrom(level, victim, yRot, xRot, main, "minecraft:player");
            swingMainHand(victim);
            return;
        }
        Vec3 eye = victim.getEyePosition();
        Vec3 end = eye.add(directionFromRot(yRot, xRot).scale(4.5));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, victim
        ));
        boolean acted = false;
        if (hit.getType() == HitResult.Type.BLOCK) {
            InteractionResult res = victim.gameMode.useItemOn(victim, level, main, InteractionHand.MAIN_HAND, hit);
            if (res.consumesAction()) {
                acted = true;
            } else {
                ItemStack off = victim.getOffhandItem();
                if (!off.isEmpty()) {
                    InteractionResult offRes = victim.gameMode.useItemOn(victim, level, off, InteractionHand.OFF_HAND, hit);
                    acted = offRes.consumesAction();
                }
            }
        }
        if (!acted && !main.isEmpty()) {
            InteractionResult res = victim.gameMode.useItem(victim, level, main, InteractionHand.MAIN_HAND);
            acted = res.consumesAction();
        }
        if (!acted) {
            ItemStack off = victim.getOffhandItem();
            if (!off.isEmpty()) {
                InteractionResult offRes = victim.gameMode.useItem(victim, level, off, InteractionHand.OFF_HAND);
                acted = offRes.consumesAction();
            }
        }
        if (acted) {
            swingMainHand(victim);
            sendVictimHotbarToCaster(caster, victim);
        }
    }

    public static void syncVictimHotbar(ServerPlayer caster, ServerPlayer victim) {
        sendVictimHotbarToCaster(caster, victim);
    }

    private static void sendVictimHotbarToCaster(ServerPlayer caster, ServerPlayer victim) {
        List<ItemStack> hotbar = new ArrayList<>(9);
        Inventory inv = victim.getInventory();
        for (int i = 0; i < 9; i++) {
            hotbar.add(inv.getItem(i).copy());
        }
        ModNetworking.sendPuppetHotbar(caster, new PuppetHotbarPayload(
                victim.getId(),
                getSelectedHotbarSlot(victim),
                hotbar,
                victim.getOffhandItem().copy()
        ));
    }

    private static void openVictimInventoryMenu(ServerPlayer caster, ServerPlayer victim, PossessionSession session) {
        ContainerData syncedData = new ContainerData() {
            @Override
            public int get(int index) {
                if (index == 0) {
                    return victim.getId();
                }
                if (index == 1) {
                    return Math.max(1, (session.remainingTicks + 19) / 20);
                }
                return 0;
            }

            @Override
            public void set(int index, int value) {
                // Server-driven read-only metadata
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
        caster.openMenu(new SimpleMenuProvider(
                (syncId, casterInv, player) -> new PuppetInventoryMenu(
                        syncId, caster, new VictimInventoryContainer(caster, victim), syncedData, victim
                ),
                Component.translatable("screen.voodoocraft.puppet_inventory", victim.getName())
        ));
    }

    private static int getSelectedHotbarSlot(Player player) {
        //? if >=1.21.11 {
        return player.getInventory().getSelectedSlot();
        //?} else {
        /*return player.getInventory().selected;
        *///?}
    }

    private static void setSelectedHotbarSlot(Player player, int slot) {
        int clamped = Math.max(0, Math.min(8, slot));
        //? if >=1.21.11 {
        player.getInventory().setSelectedSlot(clamped);
        //?} else {
        /*player.getInventory().selected = clamped;
        *///?}
    }

    /**
     * Live 45-slot container backed directly by a possessed player's real inventory:
     * slots 0-26 = main inventory, 27-35 = hotbar, 36-39 = armor (Head..Feet), 40 = offhand.
     */
    private static final class VictimInventoryContainer implements Container {
        private static final EquipmentSlot[] ARMOR_SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };

        private final ServerPlayer caster;
        private final ServerPlayer victim;

        VictimInventoryContainer(ServerPlayer caster, ServerPlayer victim) {
            this.caster = caster;
            this.victim = victim;
        }

        @Override
        public int getContainerSize() {
            return 45;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < 41; i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot >= 0 && slot < 27) {
                return this.victim.getInventory().getItem(slot + 9);
            }
            if (slot >= 27 && slot < 36) {
                return this.victim.getInventory().getItem(slot - 27);
            }
            if (slot >= 36 && slot < 40) {
                return this.victim.getItemBySlot(ARMOR_SLOTS[slot - 36]);
            }
            if (slot == 40) {
                return this.victim.getItemBySlot(EquipmentSlot.OFFHAND);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack current = getItem(slot);
            if (current.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.split(amount);
            setItem(slot, current.isEmpty() ? ItemStack.EMPTY : current);
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack current = getItem(slot);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            setItem(slot, ItemStack.EMPTY);
            return current;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot >= 0 && slot < 27) {
                this.victim.getInventory().setItem(slot + 9, stack);
            } else if (slot >= 27 && slot < 36) {
                this.victim.getInventory().setItem(slot - 27, stack);
            } else if (slot >= 36 && slot < 40) {
                this.victim.setItemSlot(ARMOR_SLOTS[slot - 36], stack);
            } else if (slot == 40) {
                this.victim.setItemSlot(EquipmentSlot.OFFHAND, stack);
            }
            setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot >= 0 && slot <= 40;
        }

        @Override
        public void setChanged() {
            this.victim.getInventory().setChanged();
            this.victim.inventoryMenu.broadcastChanges();
            if (isPossessing(this.caster.getUUID(), this.victim.getUUID())) {
                sendVictimHotbarToCaster(this.caster, this.victim);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return !this.victim.isRemoved()
                    && this.victim.isAlive()
                    && isPossessing(player.getUUID(), this.victim.getUUID());
        }

        @Override
        public void clearContent() {
            // Never wipe a victim's real inventory via clearContent
        }
    }

    private static void performMobMeleeAttack(ServerLevel level, Mob mob, float yRot, float xRot, String entityId) {
        swingMainHand(mob);
        double reach = "minecraft:ender_dragon".equals(entityId) ? 6.0
                : ("minecraft:iron_golem".equals(entityId) || "minecraft:warden".equals(entityId) ? 4.2 : 3.5);
        LivingEntity hit = findAimedLivingTarget(level, mob, yRot, xRot, reach);
        if (hit == null) {
            return;
        }
        boolean hurt = false;
        try {
            //? if >=1.21.11 {
            hurt = mob.doHurtTarget(level, hit);
            //?} else {
            /*hurt = mob.doHurtTarget(hit);
            *///?}
        } catch (Exception ignored) {
            hurt = false;
        }
        if (!hurt) {
            // Passive mobs (pig, cow, villager, etc.) lack ATTACK_DAMAGE attribute: deal light melee hit
            VoodooDamageHelper.hurt(level, hit, level.damageSources().mobAttack(mob), 2.5f);
        }
        if ("minecraft:iron_golem".equals(entityId)) {
            hit.setDeltaMovement(hit.getDeltaMovement().add(0.0, 0.42, 0.0));
            VoodooEffectDispatcher.syncVelocity(hit);
        }
    }

    /**
     * Triggers a mob's signature Right-Click ability (bow/crossbow shot, Enderman teleport,
     * Creeper fuse, Blaze/Ghast/Dragon fireball, Wither skull, Warden sonic boom, Spider leap,
     * Evoker fangs, Snow Golem snowball, or Witch splash hex).
     *
     * @return cooldown in ticks if an ability fired, or {@code 0} if the mob has no special ability.
     */
    private static int performMobSpecialAbility(ServerLevel level, Mob mob, float yRot, float xRot, String entityId) {
        Vec3 look = directionFromRot(yRot, xRot);
        Vec3 eyePos = mob.getEyePosition();

        // 1. Any mob actually holding a Bow or Crossbow (Skeleton, Stray, Bogged, Pillager, Piglin, etc.)
        ItemStack main = mob.getMainHandItem();
        ItemStack off = mob.getOffhandItem();
        ItemStack rangedWeapon = (main.getItem() instanceof BowItem || main.getItem() instanceof CrossbowItem)
                ? main
                : ((off.getItem() instanceof BowItem || off.getItem() instanceof CrossbowItem) ? off : ItemStack.EMPTY);
        if (!rangedWeapon.isEmpty()) {
            shootArrowFrom(level, mob, yRot, xRot, rangedWeapon, entityId);
            swingMainHand(mob);
            return 18;
        }

        // 2. Enderman teleport to aimed spot (up to 18 blocks)
        if ("minecraft:enderman".equals(entityId)) {
            Vec3 end = eyePos.add(look.scale(18.0));
            BlockHitResult hit = level.clip(new ClipContext(
                    eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob
            ));
            Vec3 dest = hit.getType() == HitResult.Type.BLOCK
                    ? Vec3.atBottomCenterOf(hit.getBlockPos().relative(hit.getDirection()))
                    : end;
            BlockPos destPos = BlockPos.containing(dest);
            if (!level.getBlockState(destPos).isAir() && level.getBlockState(destPos.above()).isAir()) {
                destPos = destPos.above();
            }
            if (level.getBlockState(destPos).getCollisionShape(level, destPos).isEmpty()
                    && level.getBlockState(destPos.above()).getCollisionShape(level, destPos.above()).isEmpty()) {
                level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 1.0f);
                level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 1.0, mob.getZ(),
                        24, 0.4, 0.8, 0.4, 0.1);
                mob.teleportTo(destPos.getX() + 0.5, destPos.getY(), destPos.getZ() + 0.5);
                level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 1.05f);
                level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 1.0, mob.getZ(),
                        24, 0.4, 0.8, 0.4, 0.1);
                return 20;
            }
            return 8;
        }

        // 3. Creeper ignite
        if (mob instanceof Creeper creeper) {
            creeper.ignite();
            return 30;
        }

        // 4. Blaze fireball
        if ("minecraft:blaze".equals(entityId)) {
            SmallFireball fireball = new SmallFireball(level, mob, look);
            fireball.setPos(eyePos.x + look.x * 0.8, eyePos.y - 0.1, eyePos.z + look.z * 0.8);
            level.addFreshEntity(fireball);
            //? if >=26.4 {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.BLAZE_SHOOT.value(), SoundSource.HOSTILE, 1.0f, 1.0f);
            //?} else {
            /*level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0f, 1.0f);
            *///?}
            return 16;
        }

        // 5. Ghast large fireball
        if ("minecraft:ghast".equals(entityId)) {
            LargeFireball fireball = new LargeFireball(level, mob, look, 1);
            fireball.setPos(eyePos.x + look.x * 2.2, eyePos.y - 0.4, eyePos.z + look.z * 2.2);
            level.addFreshEntity(fireball);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 1.5f, 1.0f);
            return 28;
        }

        // 6. Wither skull
        if ("minecraft:wither".equals(entityId)) {
            WitherSkull skull = new WitherSkull(level, mob, look);
            skull.setPos(eyePos.x + look.x * 1.4, eyePos.y, eyePos.z + look.z * 1.4);
            level.addFreshEntity(skull);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.2f, 1.0f);
            return 18;
        }

        // 7. Ender Dragon fireball
        if ("minecraft:ender_dragon".equals(entityId)) {
            DragonFireball fireball = new DragonFireball(level, mob, look);
            fireball.setPos(eyePos.x + look.x * 2.8, eyePos.y - 0.3, eyePos.z + look.z * 2.8);
            level.addFreshEntity(fireball);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 1.5f, 1.0f);
            return 26;
        }

        // 8. Warden Sonic Boom
        if ("minecraft:warden".equals(entityId)) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0f, 1.0f);
            for (int step = 1; step <= 16; step++) {
                Vec3 pt = eyePos.add(look.scale(step));
                level.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            LivingEntity hit = findAimedLivingTarget(level, mob, yRot, xRot, 16.0);
            if (hit != null) {
                VoodooDamageHelper.hurt(level, hit, level.damageSources().sonicBoom(mob), 10.0f);
                hit.setDeltaMovement(hit.getDeltaMovement().add(look.x * 1.5, 0.5, look.z * 1.5));
                VoodooEffectDispatcher.syncVelocity(hit);
            }
            return 35;
        }

        // 9. Snow Golem snowball
        if ("minecraft:snow_golem".equals(entityId)) {
            //? if >=1.21.11 {
            Snowball snowball = new Snowball(level, mob, new ItemStack(Items.SNOWBALL));
            //?} else {
            /*Snowball snowball = new Snowball(level, mob);
            *///?}
            snowball.setPos(eyePos.x + look.x * 0.6, eyePos.y - 0.1, eyePos.z + look.z * 0.6);
            snowball.shoot(look.x, look.y, look.z, 1.5f, 1.0f);
            level.addFreshEntity(snowball);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.NEUTRAL, 1.0f, 0.9f);
            return 10;
        }

        // 10. Spider / Cave Spider pounce leap
        if ("minecraft:spider".equals(entityId) || "minecraft:cave_spider".equals(entityId)) {
            mob.setDeltaMovement(look.x * 0.78, Math.max(0.42, look.y * 0.55 + 0.35), look.z * 0.78);
            VoodooEffectDispatcher.syncVelocity(mob);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 0.9f, 1.2f);
            return 18;
        }

        // 11. Evoker fangs line
        if ("minecraft:evoker".equals(entityId)) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0f, 1.0f);
            double horizYaw = Math.toRadians(yRot);
            double hx = -Math.sin(horizYaw);
            double hz = Math.cos(horizYaw);
            for (int i = 1; i <= 6; i++) {
                double fx = mob.getX() + hx * (i * 1.35);
                double fz = mob.getZ() + hz * (i * 1.35);
                EvokerFangs fangs = new EvokerFangs(level, fx, mob.getY(), fz, (float) horizYaw, i * 2, mob);
                level.addFreshEntity(fangs);
            }
            return 28;
        }

        // 12. Witch dark curse bolt
        if ("minecraft:witch".equals(entityId)) {
            LivingEntity hit = findAimedLivingTarget(level, mob, yRot, xRot, 10.0);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                    SoundEvents.WITCH_THROW, SoundSource.HOSTILE, 1.0f, 1.0f);
            for (int step = 1; step <= 8; step++) {
                Vec3 pt = eyePos.add(look.scale(step));
                level.sendParticles(ParticleTypes.WITCH, pt.x, pt.y, pt.z, 3, 0.15, 0.15, 0.15, 0.02);
            }
            if (hit != null) {
                hit.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                VoodooDamageHelper.hurt(level, hit, level.damageSources().indirectMagic(mob, mob), 4.0f);
            }
            return 24;
        }

        return 0;
    }

    private static void shootArrowFrom(ServerLevel level, LivingEntity shooter, float yRot, float xRot,
                                       ItemStack weapon, String entityId) {
        Vec3 look = directionFromRot(yRot, xRot);
        Vec3 eye = shooter.getEyePosition();
        Arrow arrow = new Arrow(level, shooter, new ItemStack(Items.ARROW), weapon.copy());
        arrow.setPos(eye.x + look.x * 0.65, eye.y - 0.1, eye.z + look.z * 0.65);
        if ("minecraft:stray".equals(entityId)) {
            arrow.addEffect(new MobEffectInstance(slownessEffect(), 200, 0));
        } else if ("minecraft:bogged".equals(entityId)) {
            arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        }
        arrow.shoot(look.x, look.y, look.z, 1.85f, 1.0f);
        level.addFreshEntity(arrow);
        boolean isCrossbow = weapon.getItem() instanceof CrossbowItem;
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                isCrossbow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.SKELETON_SHOOT,
                SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    @Nullable
    private static LivingEntity findAimedLivingTarget(ServerLevel level, LivingEntity attacker,
                                                      float yRot, float xRot, double maxRange) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = directionFromRot(yRot, xRot);
        Vec3 end = eye.add(look.scale(maxRange));
        AABB searchBox = attacker.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(1.5);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                e -> e != attacker && e.isAlive() && !e.isRemoved() && !e.isSpectator()
        );
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            AABB inflated = candidate.getBoundingBox().inflate(0.45);
            if (inflated.clip(eye, end).isPresent()) {
                double dist = eye.distanceToSqr(candidate.getBoundingBox().getCenter());
                if (dist < bestScore) {
                    bestScore = dist;
                    best = candidate;
                }
            }
        }
        if (best != null) {
            return best;
        }
        // Gentle close-range forward cone fallback so melee punches feel crisp even on small mobs
        double maxRangeSq = maxRange * maxRange;
        for (LivingEntity candidate : candidates) {
            Vec3 toTarget = candidate.getBoundingBox().getCenter().subtract(eye);
            double distSq = toTarget.lengthSqr();
            if (distSq > maxRangeSq || distSq < 1.0E-4) {
                continue;
            }
            double dot = toTarget.normalize().dot(look);
            if (dot > 0.72 && distSq < bestScore) {
                bestScore = distSq;
                best = candidate;
            }
        }
        return best;
    }

    private static Vec3 directionFromRot(float yRot, float xRot) {
        double yawRad = Math.toRadians(yRot);
        double pitchRad = Math.toRadians(xRot);
        double cosPitch = Math.cos(pitchRad);
        return new Vec3(
                -Math.sin(yawRad) * cosPitch,
                -Math.sin(pitchRad),
                Math.cos(yawRad) * cosPitch
        ).normalize();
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

            if (session.altarPos != null) {
                ServerLevel altarLevel = server.getLevel(session.altarDimension);
                if (altarLevel == null || !altarLevel.getBlockState(session.altarPos).is(ModBlocks.voodooAltar())) {
                    endSession(server, session, EndReason.NORMAL);
                    continue;
                }
            }

            // Pin caster body cleanly at the altar anchor
            Vec3 cVel = caster.getDeltaMovement();
            caster.setDeltaMovement(0.0, Math.min(0.0, cVel.y), 0.0);
            if (caster.position().distanceToSqr(session.casterAnchorPos) > 0.35 * 0.35) {
                caster.teleportTo(session.casterAnchorPos.x, session.casterAnchorPos.y, session.casterAnchorPos.z);
            }

            session.remainingTicks--;
            session.tickCounter++;
            if (session.attackCooldown > 0) {
                session.attackCooldown--;
            }
            if (session.abilityCooldown > 0) {
                session.abilityCooldown--;
            }
            if (session.miningCooldown > 0) {
                session.miningCooldown--;
            }
            if (session.tickCounter % 5 == 0 && target instanceof ServerPlayer victimPlayer) {
                sendVictimHotbarToCaster(caster, victimPlayer);
            }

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
                VoodooEffectDispatcher.sendPriorityOverlay(caster,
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
            if (session.altarPos != null && dim.equals(session.altarDimension) && altarPos.equals(session.altarPos)) {
                endSession(server, session, EndReason.NORMAL);
            }
        }
    }

    private static void endSession(MinecraftServer server, PossessionSession session, EndReason reason) {
        if (ACTIVE_BY_CASTER.remove(session.casterUuid, session)) {
            ACTIVE_BY_TARGET.remove(session.targetUuid, session);

            int cdTicks = Math.max(0, VoodooCraft.getConfig().possessionCooldownTicks);
            long now = server.overworld().getGameTime();
            if (cdTicks > 0) {
                if (TARGET_COOLDOWN_UNTIL.size() > 512) {
                    TARGET_COOLDOWN_UNTIL.entrySet().removeIf(e -> now >= e.getValue());
                }
                TARGET_COOLDOWN_UNTIL.put(session.targetUuid, now + cdTicks);
            }

            LivingEntity target = SoulLinkManager.resolveLivingEntity(server, session.targetUuid);
            clearMiningProgress(target, session);
            if (target instanceof ServerPlayer victimPlayer) {
                ModNetworking.sendPuppetState(victimPlayer, new PuppetStatePayload(
                        -1, PuppetStatePayload.MODE_OFF, 0, ""
                ));
            } else if (target != null) {
                target.setShiftKeyDown(false);
            }

            ServerPlayer caster = server.getPlayerList().getPlayer(session.casterUuid);
            if (caster != null) {
                if (caster.containerMenu instanceof PuppetInventoryMenu) {
                    caster.closeContainer();
                }
                ModNetworking.sendPuppetState(caster, new PuppetStatePayload(
                        -1, PuppetStatePayload.MODE_OFF, 0, ""
                ));
                if (caster.level() instanceof ServerLevel cLevel) {
                    cLevel.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                            SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8f, 1.15f);
                }
            }
        }
    }

    private static void swingMainHand(LivingEntity entity) {
        //? if >=26.3 {
        entity.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        //?} else {
        /*entity.swing(InteractionHand.MAIN_HAND, true);
        *///?}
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

    private static Holder<MobEffect> slownessEffect() {
        //? if >=1.21.11 {
        return MobEffects.SLOWNESS;
        //?} else {
        /*return MobEffects.MOVEMENT_SLOWDOWN;
        *///?}
    }
}
