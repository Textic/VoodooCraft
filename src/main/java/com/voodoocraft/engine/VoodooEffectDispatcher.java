package com.voodoocraft.engine;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Central sympathetic voodoo curse pipeline.
 * Resolves bound targets (including cross-dimensionally for Abyssal dolls), validates range/boss/PvP
 * rules, intercepts incoming curses with {@link VoodooWardItem}, applies curse effects, provides
 * atmospheric feedback, and reports target mortality back to callers.
 */
public final class VoodooEffectDispatcher {

    private VoodooEffectDispatcher() {
    }

    public record CurseResult(boolean triggered, boolean blockedByWard, boolean targetDied,
                              @Nullable LivingEntity target) {
        public static final CurseResult FAILED = new CurseResult(false, false, false, null);
        public static final CurseResult BLOCKED = new CurseResult(true, true, false, null);

        public static CurseResult success(LivingEntity target) {
            boolean died = !target.isAlive() || target.isDeadOrDying();
            return new CurseResult(true, false, died, target);
        }
    }

    private record ResolvedContext(ServerLevel targetLevel, LivingEntity target, @Nullable ServerPlayer owner,
                                   BoundTarget bound) {
    }

    // -------------------------------------------------------------------------
    // Cross-version utility helpers shared by Items & Engine
    // -------------------------------------------------------------------------

    public static void sendOverlay(Player player, Component message) {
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
        Vec3 origin = owner != null ? owner.position() : Vec3.ZERO;
        ResolvedContext ctx = resolveAndValidate(sourceLevel, origin, owner, dollStack, tier, true);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.STAB)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, owner.position(), owner, dollStack, tier, true);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.LAUNCH)) {
            return CurseResult.BLOCKED;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        Vec3 look = owner.getLookAngle().normalize();
        float power = (0.65f + 0.95f * Math.max(0.0f, Math.min(1.0f, charge))) * tier.settings().launchPower;

        double vx = look.x * power;
        double vy = Math.max(0.35, look.y * power + 0.35);
        double vz = look.z * power;

        target.setDeltaMovement(vx, vy, vz);
        syncVelocity(target);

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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.LAUNCH)) {
            return CurseResult.BLOCKED;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        double scale = tier.settings().launchPower;
        double vx = clamp(impulse.x * scale, -2.2, 2.2);
        double vy = clamp(Math.max(0.18, impulse.y * scale), -1.8, 1.8);
        double vz = clamp(impulse.z * scale, -2.2, 2.2);

        Vec3 current = target.getDeltaMovement();
        target.setDeltaMovement(
                clamp(current.x + vx, -2.5, 2.5),
                clamp(Math.max(current.y, 0.0) + vy, -2.0, 2.0),
                clamp(current.z + vz, -2.5, 2.5)
        );
        syncVelocity(target);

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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.BURN)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.LAVA)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.DROWN)) {
            return CurseResult.BLOCKED;
        }

        LivingEntity target = ctx.target();
        ServerLevel targetLevel = ctx.targetLevel();
        int airDrain = fromHandCombo ? 100 : 55;
        int nextAir = Math.max(-20, target.getAirSupply() - airDrain);
        target.setAirSupply(nextAir);

        targetLevel.sendParticles(ParticleTypes.BUBBLE,
                target.getX(), target.getEyeY(), target.getZ(),
                10, 0.3, 0.2, 0.3, 0.03);
        targetLevel.sendParticles(ParticleTypes.SPLASH,
                target.getX(), target.getEyeY(), target.getZ(),
                8, 0.25, 0.2, 0.25, 0.05);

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

    public static CurseResult applyVoid(ServerLevel sourceLevel, Vec3 originPos, @Nullable ServerPlayer owner,
                                        ItemStack dollStack, VoodooTier tier) {
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.VOID)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.PRICK)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, fromHandCombo);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.FREEZE)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.ANVIL)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.EXPLOSION)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.LIGHTNING)) {
            return CurseResult.BLOCKED;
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
        ResolvedContext ctx = resolveAndValidate(sourceLevel, originPos, owner, dollStack, tier, false);
        if (ctx == null) {
            return CurseResult.FAILED;
        }
        if (checkAndConsumeWard(ctx, VoodooCurseType.POTION)) {
            return CurseResult.BLOCKED;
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

    // -------------------------------------------------------------------------
    // Core Target Resolution, Validation, Ward Deflection & Feedback
    // -------------------------------------------------------------------------

    @Nullable
    private static ResolvedContext resolveAndValidate(ServerLevel sourceLevel, Vec3 originPos,
                                                      @Nullable ServerPlayer explicitOwner,
                                                      ItemStack dollStack, VoodooTier tier,
                                                      boolean notifyErrors) {
        BoundTarget bound = VoodooDollItem.getBoundTarget(dollStack);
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
            if (tier.settings().unbindOnTargetDeath) {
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
            if (explicitOwner != null && tier.settings().unbindOnTargetDeath && !bound.isPlayer()) {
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

        if (VoodooDamageHelper.isBoss(target) && !tier.settings().canBindBosses) {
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

    private static boolean checkAndConsumeWard(ResolvedContext ctx, VoodooCurseType curseType) {
        if (!VoodooCraft.getConfig().enableVoodooWard) {
            return false;
        }
        if (!(ctx.target() instanceof Player victimPlayer)) {
            return false;
        }

        ItemStack wardStack = findWardInInventory(victimPlayer);
        if (wardStack.isEmpty()) {
            return false;
        }

        boolean shattered = VoodooWardItem.consumeCharges(wardStack, curseType.wardChargeCost());
        ServerLevel targetLevel = ctx.targetLevel();

        targetLevel.playSound(null, victimPlayer.getX(), victimPlayer.getY(), victimPlayer.getZ(),
                shattered ? SoundEvents.TOTEM_USE : SoundEvents.BELL_RESONATE,
                SoundSource.PLAYERS, 0.85f, shattered ? 0.9f : 1.4f);
        targetLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                victimPlayer.getX(), victimPlayer.getY() + victimPlayer.getBbHeight() * 0.6, victimPlayer.getZ(),
                18, 0.4, 0.5, 0.4, 0.15);
        targetLevel.sendParticles(ParticleTypes.ENCHANT,
                victimPlayer.getX(), victimPlayer.getY() + 1.0, victimPlayer.getZ(),
                12, 0.35, 0.4, 0.35, 0.2);

        sendOverlay(victimPlayer,
                Component.translatable(shattered
                                ? "message.voodoocraft.ward.broken"
                                : "message.voodoocraft.ward.blocked_victim")
                        .withStyle(shattered ? ChatFormatting.GOLD : ChatFormatting.AQUA));

        if (victimPlayer instanceof ServerPlayer victimSp) {
            VoodooDamageHelper.awardAdvancement(victimSp, "ward_protection");
        }

        if (ctx.owner() != null && ctx.owner() != victimPlayer) {
            sendOverlay(ctx.owner(),
                    Component.translatable("message.voodoocraft.ward.blocked_attacker", ctx.bound().targetName())
                            .withStyle(ChatFormatting.RED));
        }

        return true;
    }

    private static ItemStack findWardInInventory(Player player) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof VoodooWardItem) {
            return offhand;
        }
        Inventory inventory = player.getInventory();
        int size = inventory.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate.getItem() instanceof VoodooWardItem) {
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
