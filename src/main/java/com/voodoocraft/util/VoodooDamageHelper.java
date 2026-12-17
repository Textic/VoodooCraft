package com.voodoocraft.util;

import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class VoodooDamageHelper {
    private static final Set<String> BOSS_ENTITY_IDS = Set.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:warden",
            "minecraft:elder_guardian"
    );

    private VoodooDamageHelper() {
    }

    public static boolean hurt(ServerLevel level, LivingEntity target, DamageSource source, float amount) {
        if (target instanceof EnderDragon dragon) {
            // Vanilla EnderDragon#hurt ignores non-Player sources unless tagged ALWAYS_HURTS_ENDER_DRAGONS.
            DamageSource effective = (source.getEntity() instanceof Player
                    || source.is(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS))
                    ? source
                    : level.damageSources().genericKill();
            //? if >=1.21.11 {
            return dragon.hurt(level, dragon.head, effective, amount);
            //?} else {
            /*return dragon.hurt(dragon.head, effective, amount);
            *///?}
        }
        //? if >=1.21.2 {
        return target.hurtServer(level, source, amount);
        //?} else {
        /*return target.hurt(source, amount);
        *///?}
    }

    /**
     * Inflicts lethal Soul-Link shared death on {@code target}, properly triggering the Ender Dragon's
     * vanilla death sequence while still allowing Players holding a Totem of Undying to survive.
     *
     * @return {@code true} if the target died or entered its unrecoverable death sequence.
     */
    public static boolean killEntityForSoulLink(ServerLevel level, LivingEntity target) {
        if (target instanceof EnderDragon dragon) {
            dragon.nearestCrystal = null;
            DamageSource lethal = level.damageSources().genericKill();
            //? if >=1.21.11 {
            dragon.hurt(level, dragon.head, lethal, Float.MAX_VALUE);
            //?} else {
            /*dragon.hurt(dragon.head, lethal, Float.MAX_VALUE);
            *///?}
            if (dragon.isAlive() && !dragon.isDeadOrDying()
                    && dragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING) {
                dragon.setHealth(1.0f);
                dragon.getPhaseManager().setPhase(EnderDragonPhase.DYING);
            }
            return true;
        }
        hurt(level, target, magicDamage(level), Float.MAX_VALUE);
        return !target.isAlive() || target.isDeadOrDying();
    }

    public static boolean hurtItemEntity(ServerLevel level, ItemEntity entity, DamageSource source, float amount) {
        //? if >=1.21.2 {
        return entity.hurtServer(level, source, amount);
        //?} else {
        /*return entity.hurt(source, amount);
        *///?}
    }

    public static void awardAdvancement(ServerPlayer player, String advancementPath) {
        if (player == null || advancementPath == null || advancementPath.isEmpty()) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        AdvancementHolder holder = server.getAdvancements().get(IdUtil.of(advancementPath));
        if (holder == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            player.getAdvancements().award(holder, "impossible");
        }
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Warden
                || entity instanceof ElderGuardian;
    }

    public static boolean isBossEntityId(String entityTypeId) {
        return entityTypeId != null && BOSS_ENTITY_IDS.contains(entityTypeId);
    }

    public static int getMinY(Level level) {
        //? if >=1.21.2 {
        return level.getMinY();
        //?} else {
        /*return level.getMinBuildHeight();
        *///?}
    }

    private static DamageSource createSource(ServerLevel level, ResourceKey<DamageType> typeKey, Entity attacker) {
        Holder<DamageType> holder = level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(typeKey);
        return attacker != null ? new DamageSource(holder, attacker) : new DamageSource(holder);
    }

    public static DamageSource magicDamage(ServerLevel level) {
        return magicDamage(level, null);
    }

    public static DamageSource magicDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return level.damageSources().indirectMagic(attacker, attacker);
        }
        return level.damageSources().magic();
    }

    public static DamageSource fireDamage(ServerLevel level) {
        return fireDamage(level, null);
    }

    public static DamageSource fireDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.ON_FIRE, attacker);
        }
        return level.damageSources().onFire();
    }

    public static DamageSource lavaDamage(ServerLevel level) {
        return lavaDamage(level, null);
    }

    public static DamageSource lavaDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.LAVA, attacker);
        }
        return level.damageSources().lava();
    }

    public static DamageSource drownDamage(ServerLevel level) {
        return drownDamage(level, null);
    }

    public static DamageSource drownDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.DROWN, attacker);
        }
        return level.damageSources().drown();
    }

    public static DamageSource voidDamage(ServerLevel level) {
        return voidDamage(level, null);
    }

    public static DamageSource voidDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.FELL_OUT_OF_WORLD, attacker);
        }
        return level.damageSources().fellOutOfWorld();
    }

    public static DamageSource cactusDamage(ServerLevel level) {
        return cactusDamage(level, null);
    }

    public static DamageSource cactusDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.CACTUS, attacker);
        }
        return level.damageSources().cactus();
    }

    public static DamageSource freezeDamage(ServerLevel level) {
        return freezeDamage(level, null);
    }

    public static DamageSource freezeDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.FREEZE, attacker);
        }
        return level.damageSources().freeze();
    }

    public static DamageSource anvilDamage(ServerLevel level) {
        return anvilDamage(level, null);
    }

    public static DamageSource anvilDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return level.damageSources().anvil(attacker);
        }
        return createSource(level, DamageTypes.FALLING_ANVIL, null);
    }

    public static DamageSource lightningDamage(ServerLevel level) {
        return lightningDamage(level, null);
    }

    public static DamageSource lightningDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.LIGHTNING_BOLT, attacker);
        }
        return level.damageSources().lightningBolt();
    }

    public static DamageSource explosionDamage(ServerLevel level) {
        return explosionDamage(level, null);
    }

    public static DamageSource explosionDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return level.damageSources().explosion(attacker, attacker);
        }
        return createSource(level, DamageTypes.EXPLOSION, null);
    }

    public static DamageSource witherDamage(ServerLevel level) {
        return witherDamage(level, null);
    }

    public static DamageSource witherDamage(ServerLevel level, Entity attacker) {
        if (attacker != null) {
            return createSource(level, DamageTypes.WITHER, attacker);
        }
        return level.damageSources().wither();
    }
}
