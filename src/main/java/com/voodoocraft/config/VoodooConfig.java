package com.voodoocraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.voodoocraft.VoodooCraft;
import com.voodoocraft.core.VoodooTier;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

public class VoodooConfig {
    public static final String FILE_NAME = "voodoocraft.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static class TierSettings {
        public int durability;
        public double maxRange;
        public boolean crossDimensional;
        public float damageMultiplier;
        public float launchPower;
        public int cooldownTicks;
        public boolean canBindBosses;
        public boolean returnsFromLavaAndVoid;
        public boolean unbindOnVoidReturnKill;
        public boolean unbindOnVoidTimeout;
        public boolean unbindOnTargetDeath;
        public int ritualXpLevels;
        public float ritualHealthCost;

        public TierSettings() {
        }

        public TierSettings(
                int durability,
                double maxRange,
                boolean crossDimensional,
                float damageMultiplier,
                float launchPower,
                int cooldownTicks,
                boolean canBindBosses,
                boolean returnsFromLavaAndVoid,
                boolean unbindOnVoidReturnKill,
                boolean unbindOnVoidTimeout,
                int ritualXpLevels,
                float ritualHealthCost
        ) {
            this(
                    durability,
                    maxRange,
                    crossDimensional,
                    damageMultiplier,
                    launchPower,
                    cooldownTicks,
                    canBindBosses,
                    returnsFromLavaAndVoid,
                    unbindOnVoidReturnKill,
                    unbindOnVoidTimeout,
                    false,
                    ritualXpLevels,
                    ritualHealthCost
            );
        }

        public TierSettings(
                int durability,
                double maxRange,
                boolean crossDimensional,
                float damageMultiplier,
                float launchPower,
                int cooldownTicks,
                boolean canBindBosses,
                boolean returnsFromLavaAndVoid,
                boolean unbindOnVoidReturnKill,
                boolean unbindOnVoidTimeout,
                boolean unbindOnTargetDeath,
                int ritualXpLevels,
                float ritualHealthCost
        ) {
            this.durability = durability;
            this.maxRange = maxRange;
            this.crossDimensional = crossDimensional;
            this.damageMultiplier = damageMultiplier;
            this.launchPower = launchPower;
            this.cooldownTicks = cooldownTicks;
            this.canBindBosses = canBindBosses;
            this.returnsFromLavaAndVoid = returnsFromLavaAndVoid;
            this.unbindOnVoidReturnKill = unbindOnVoidReturnKill;
            this.unbindOnVoidTimeout = unbindOnVoidTimeout;
            this.unbindOnTargetDeath = unbindOnTargetDeath;
            this.ritualXpLevels = ritualXpLevels;
            this.ritualHealthCost = ritualHealthCost;
        }

        public boolean isUnlimitedRange() {
            return this.maxRange < 0.0;
        }

        public TierSettings copy() {
            return new TierSettings(
                    this.durability,
                    this.maxRange,
                    this.crossDimensional,
                    this.damageMultiplier,
                    this.launchPower,
                    this.cooldownTicks,
                    this.canBindBosses,
                    this.returnsFromLavaAndVoid,
                    this.unbindOnVoidReturnKill,
                    this.unbindOnVoidTimeout,
                    this.unbindOnTargetDeath,
                    this.ritualXpLevels,
                    this.ritualHealthCost
            );
        }

        private void sanitize(TierSettings fallback) {
            if (this.durability < 1) {
                this.durability = fallback.durability;
            }
            if (Double.isNaN(this.maxRange) || Double.isInfinite(this.maxRange)) {
                this.maxRange = fallback.maxRange;
            }
            if (Float.isNaN(this.damageMultiplier) || Float.isInfinite(this.damageMultiplier) || this.damageMultiplier < 0.0f) {
                this.damageMultiplier = fallback.damageMultiplier;
            }
            if (Float.isNaN(this.launchPower) || Float.isInfinite(this.launchPower) || this.launchPower < 0.0f) {
                this.launchPower = fallback.launchPower;
            }
            if (this.cooldownTicks < 0) {
                this.cooldownTicks = fallback.cooldownTicks;
            }
            if (this.ritualXpLevels < 0) {
                this.ritualXpLevels = fallback.ritualXpLevels;
            }
            if (Float.isNaN(this.ritualHealthCost) || Float.isInfinite(this.ritualHealthCost) || this.ritualHealthCost < 0.0f) {
                this.ritualHealthCost = fallback.ritualHealthCost;
            }
        }
    }

    public TierSettings straw = defaultStraw();
    public TierSettings soul = defaultSoul();
    public TierSettings abyssal = defaultAbyssal();

    public float bossDamageMultiplier = 0.5f;
    public boolean allowPvpPlayers = true;
    public boolean enableBedTaglocks = true;
    public boolean enableStealthBackTaglock = true;
    public boolean enableVictimFeedback = true;
    public boolean enableVoodooWard = true;
    public int voodooWardCharges = 12;
    public boolean tier3LavaPiercesFireResistance = true;
    public boolean enableNetherStarInfusion = true;
    public boolean enableWardTable = true;
    public boolean wardTableCrossDimensional = true;
    public boolean wardTableWorksUnloaded = true;
    public boolean unbindOnWardShatter = true;
    public boolean enablePortalTeleport = true;
    public boolean enableFallDamageSympathy = true;
    public float minFallDamageBlocks = 3.5f;
    public boolean enableOccultRituals = true;
    public boolean enableSoulLink = true;
    public int soulLinkMaxSouls = 4;
    public int soulLinkDurationTicks = 6000;
    public int soulLinkBossDurationTicks = 3600;
    public float maxSoulLinkHealthCap = -1.0f;
    public boolean soulLinkRequireSourceLoaded = true;
    public boolean allowNetherStarPermanentSoulLink = true;
    public boolean enablePossessionRitual = true;
    public int possessionDurationTicks = 400;
    public int possessionCooldownTicks = 2400;
    public boolean allowBossPossession = false;
    public boolean enableSoulSwapRitual = true;
    public boolean allowBossSwap = false;
    public boolean enableSummonRitual = true;
    public int summonWarningTicks = 100;
    public boolean enableHexTransferRitual = true;
    public float hexTransferDrainDamage = 6.0f;
    public boolean giveGrimoireOnFirstJoin = true;
    public int worldHazardTickInterval = 10;
    public int voidCurseMaxTicks = 100;

    public VoodooConfig() {
    }

    public VoodooConfig copy() {
        VoodooConfig copy = new VoodooConfig();
        copy.straw = this.straw != null ? this.straw.copy() : defaultStraw();
        copy.soul = this.soul != null ? this.soul.copy() : defaultSoul();
        copy.abyssal = this.abyssal != null ? this.abyssal.copy() : defaultAbyssal();
        copy.bossDamageMultiplier = this.bossDamageMultiplier;
        copy.allowPvpPlayers = this.allowPvpPlayers;
        copy.enableBedTaglocks = this.enableBedTaglocks;
        copy.enableStealthBackTaglock = this.enableStealthBackTaglock;
        copy.enableVictimFeedback = this.enableVictimFeedback;
        copy.enableVoodooWard = this.enableVoodooWard;
        copy.voodooWardCharges = this.voodooWardCharges;
        copy.tier3LavaPiercesFireResistance = this.tier3LavaPiercesFireResistance;
        copy.enableNetherStarInfusion = this.enableNetherStarInfusion;
        copy.enableWardTable = this.enableWardTable;
        copy.wardTableCrossDimensional = this.wardTableCrossDimensional;
        copy.wardTableWorksUnloaded = this.wardTableWorksUnloaded;
        copy.unbindOnWardShatter = this.unbindOnWardShatter;
        copy.enablePortalTeleport = this.enablePortalTeleport;
        copy.enableFallDamageSympathy = this.enableFallDamageSympathy;
        copy.minFallDamageBlocks = this.minFallDamageBlocks;
        copy.enableOccultRituals = this.enableOccultRituals;
        copy.enableSoulLink = this.enableSoulLink;
        copy.soulLinkMaxSouls = this.soulLinkMaxSouls;
        copy.soulLinkDurationTicks = this.soulLinkDurationTicks;
        copy.soulLinkBossDurationTicks = this.soulLinkBossDurationTicks;
        copy.maxSoulLinkHealthCap = this.maxSoulLinkHealthCap;
        copy.soulLinkRequireSourceLoaded = this.soulLinkRequireSourceLoaded;
        copy.allowNetherStarPermanentSoulLink = this.allowNetherStarPermanentSoulLink;
        copy.enablePossessionRitual = this.enablePossessionRitual;
        copy.possessionDurationTicks = this.possessionDurationTicks;
        copy.possessionCooldownTicks = this.possessionCooldownTicks;
        copy.allowBossPossession = this.allowBossPossession;
        copy.enableSoulSwapRitual = this.enableSoulSwapRitual;
        copy.allowBossSwap = this.allowBossSwap;
        copy.enableSummonRitual = this.enableSummonRitual;
        copy.summonWarningTicks = this.summonWarningTicks;
        copy.enableHexTransferRitual = this.enableHexTransferRitual;
        copy.hexTransferDrainDamage = this.hexTransferDrainDamage;
        copy.giveGrimoireOnFirstJoin = this.giveGrimoireOnFirstJoin;
        copy.worldHazardTickInterval = this.worldHazardTickInterval;
        copy.voidCurseMaxTicks = this.voidCurseMaxTicks;
        return copy;
    }

    private static TierSettings defaultStraw() {
        return new TierSettings(64, 128.0, false, 1.0f, 1.0f, 40, false, false, false, false, true, 2, 2.0f);
    }

    private static TierSettings defaultSoul() {
        return new TierSettings(160, -1.0, false, 1.35f, 1.9f, 25, false, false, false, false, true, 5, 4.0f);
    }

    private static TierSettings defaultAbyssal() {
        return new TierSettings(500, -1.0, true, 2.0f, 3.25f, 12, true, true, true, false, true, 15, 6.0f);
    }

    public TierSettings forTier(VoodooTier tier) {
        Objects.requireNonNull(tier, "tier");
        return switch (tier) {
            case STRAW -> this.straw;
            case SOUL -> this.soul;
            case ABYSSAL -> this.abyssal;
        };
    }

    public boolean canReachDimension(VoodooTier tier, boolean sameDimension) {
        return sameDimension || forTier(tier).crossDimensional;
    }

    public boolean isWithinRange(VoodooTier tier, double distance) {
        TierSettings settings = forTier(tier);
        return settings.isUnlimitedRange() || distance <= settings.maxRange;
    }

    public boolean canTargetBoss(VoodooTier tier, boolean isBoss) {
        return !isBoss || forTier(tier).canBindBosses;
    }

    public boolean canTargetPlayer(boolean isPlayer) {
        return !isPlayer || this.allowPvpPlayers;
    }

    public boolean canAffectTarget(VoodooTier tier, boolean isBoss, boolean isPlayer) {
        return canTargetPlayer(isPlayer) && canTargetBoss(tier, isBoss);
    }

    public float calculateEffectiveDamage(VoodooTier tier, float baseDamage, boolean isBoss) {
        float scaled = baseDamage * forTier(tier).damageMultiplier;
        return isBoss ? scaled * this.bossDamageMultiplier : scaled;
    }

    public static VoodooConfig defaults() {
        return new VoodooConfig();
    }

    public static VoodooConfig loadOrCreate(Path configDir) {
        Objects.requireNonNull(configDir, "configDir");
        Path configFile = configDir.resolve(FILE_NAME);
        VoodooConfig defaults = defaults();

        if (!Files.exists(configFile)) {
            defaults.save(configDir);
            return defaults;
        }

        try {
            String raw = Files.readString(configFile, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonObject()) {
                VoodooCraft.LOGGER.warn("Invalid config format in {}; restoring defaults.", configFile);
                defaults.save(configDir);
                return defaults;
            }

            JsonObject defaultTree = GSON.toJsonTree(defaults).getAsJsonObject();
            JsonObject userTree = parsed.getAsJsonObject();
            boolean missingDefaults = hasMissingKeys(defaultTree, userTree);
            mergeJsonObjects(defaultTree, userTree);

            VoodooConfig loaded = GSON.fromJson(defaultTree, VoodooConfig.class);
            if (loaded == null) {
                loaded = defaults();
            }
            loaded.sanitize(defaults);

            if (missingDefaults) {
                loaded.save(configDir);
            }
            return loaded;
        } catch (Exception ex) {
            VoodooCraft.LOGGER.warn("Failed to read VoodooCraft config from {}; using defaults.", configFile, ex);
            return defaults;
        }
    }

    public void save(Path configDir) {
        Objects.requireNonNull(configDir, "configDir");
        Path configFile = configDir.resolve(FILE_NAME);
        try {
            Files.createDirectories(configDir);
            Files.writeString(configFile, GSON.toJson(this) + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            VoodooCraft.LOGGER.warn("Failed to save VoodooCraft config to {}.", configFile, ex);
        }
    }

    private void sanitize(VoodooConfig fallback) {
        if (this.straw == null) {
            this.straw = fallback.straw.copy();
        } else {
            this.straw.sanitize(fallback.straw);
        }
        if (this.soul == null) {
            this.soul = fallback.soul.copy();
        } else {
            this.soul.sanitize(fallback.soul);
        }
        if (this.abyssal == null) {
            this.abyssal = fallback.abyssal.copy();
        } else {
            this.abyssal.sanitize(fallback.abyssal);
        }

        if (Float.isNaN(this.bossDamageMultiplier) || Float.isInfinite(this.bossDamageMultiplier) || this.bossDamageMultiplier < 0.0f) {
            this.bossDamageMultiplier = fallback.bossDamageMultiplier;
        }
        if (this.voodooWardCharges < 1) {
            this.voodooWardCharges = fallback.voodooWardCharges;
        }
        if (Float.isNaN(this.minFallDamageBlocks) || Float.isInfinite(this.minFallDamageBlocks) || this.minFallDamageBlocks < 1.0f) {
            this.minFallDamageBlocks = fallback.minFallDamageBlocks;
        }
        if (this.soulLinkMaxSouls < 2) {
            this.soulLinkMaxSouls = fallback.soulLinkMaxSouls;
        }
        if (this.soulLinkDurationTicks < 200) {
            this.soulLinkDurationTicks = fallback.soulLinkDurationTicks;
        }
        if (this.soulLinkBossDurationTicks < 200) {
            this.soulLinkBossDurationTicks = fallback.soulLinkBossDurationTicks;
        }
        if (Float.isNaN(this.maxSoulLinkHealthCap) || Float.isInfinite(this.maxSoulLinkHealthCap)) {
            this.maxSoulLinkHealthCap = fallback.maxSoulLinkHealthCap;
        }
        if (this.possessionDurationTicks < 40) {
            this.possessionDurationTicks = fallback.possessionDurationTicks;
        }
        if (this.possessionCooldownTicks < 0) {
            this.possessionCooldownTicks = fallback.possessionCooldownTicks;
        }
        if (this.summonWarningTicks < 20) {
            this.summonWarningTicks = fallback.summonWarningTicks;
        }
        if (Float.isNaN(this.hexTransferDrainDamage) || Float.isInfinite(this.hexTransferDrainDamage) || this.hexTransferDrainDamage < 0.0f) {
            this.hexTransferDrainDamage = fallback.hexTransferDrainDamage;
        }
        if (this.worldHazardTickInterval < 1) {
            this.worldHazardTickInterval = fallback.worldHazardTickInterval;
        }
        if (this.voidCurseMaxTicks < 1) {
            this.voidCurseMaxTicks = fallback.voidCurseMaxTicks;
        }
    }

    private static boolean hasMissingKeys(JsonObject defaults, JsonObject actual) {
        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            String key = entry.getKey();
            JsonElement defaultValue = entry.getValue();
            if (!actual.has(key) || actual.get(key).isJsonNull()) {
                return true;
            }
            JsonElement actualValue = actual.get(key);
            if (defaultValue.isJsonObject() && actualValue.isJsonObject()) {
                if (hasMissingKeys(defaultValue.getAsJsonObject(), actualValue.getAsJsonObject())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void mergeJsonObjects(JsonObject target, JsonObject overrides) {
        for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
            String key = entry.getKey();
            JsonElement overrideValue = entry.getValue();
            if (overrideValue == null || overrideValue.isJsonNull()) {
                continue;
            }
            JsonElement existing = target.get(key);
            if (existing != null && existing.isJsonObject() && overrideValue.isJsonObject()) {
                mergeJsonObjects(existing.getAsJsonObject(), overrideValue.getAsJsonObject());
            } else if (existing == null || sameJsonKind(existing, overrideValue)) {
                target.add(key, overrideValue.deepCopy());
            }
        }
    }

    private static boolean sameJsonKind(JsonElement a, JsonElement b) {
        if (a.isJsonObject() && b.isJsonObject()) {
            return true;
        }
        if (a.isJsonArray() && b.isJsonArray()) {
            return true;
        }
        if (a.isJsonPrimitive() && b.isJsonPrimitive()) {
            var pa = a.getAsJsonPrimitive();
            var pb = b.getAsJsonPrimitive();
            return (pa.isBoolean() && pb.isBoolean())
                    || (pa.isNumber() && pb.isNumber())
                    || (pa.isString() && pb.isString());
        }
        return false;
    }
}
