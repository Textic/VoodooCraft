package com.voodoocraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.engine.VoodooCurseType;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.util.VoodooDamageHelper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VoodooConfigTest {

    @Test
    void defaultsMatchExactSpecification() {
        VoodooConfig cfg = VoodooConfig.defaults();

        // Tier 1: Straw
        assertEquals(64, cfg.straw.durability);
        assertEquals(128.0, cfg.straw.maxRange);
        assertFalse(cfg.straw.crossDimensional);
        assertEquals(1.0f, cfg.straw.damageMultiplier);
        assertEquals(1.0f, cfg.straw.launchPower);
        assertEquals(40, cfg.straw.cooldownTicks);
        assertFalse(cfg.straw.canBindBosses);
        assertFalse(cfg.straw.returnsFromLavaAndVoid);
        assertFalse(cfg.straw.unbindOnVoidReturnKill);
        assertFalse(cfg.straw.unbindOnVoidTimeout);
        assertTrue(cfg.straw.unbindOnTargetDeath);
        assertEquals(2, cfg.straw.ritualXpLevels);
        assertEquals(2.0f, cfg.straw.ritualHealthCost);

        // Tier 2: Soul
        assertEquals(160, cfg.soul.durability);
        assertEquals(-1.0, cfg.soul.maxRange);
        assertFalse(cfg.soul.crossDimensional);
        assertEquals(1.35f, cfg.soul.damageMultiplier);
        assertEquals(1.9f, cfg.soul.launchPower);
        assertEquals(25, cfg.soul.cooldownTicks);
        assertFalse(cfg.soul.canBindBosses);
        assertFalse(cfg.soul.returnsFromLavaAndVoid);
        assertFalse(cfg.soul.unbindOnVoidReturnKill);
        assertFalse(cfg.soul.unbindOnVoidTimeout);
        assertTrue(cfg.soul.unbindOnTargetDeath);
        assertEquals(5, cfg.soul.ritualXpLevels);
        assertEquals(4.0f, cfg.soul.ritualHealthCost);

        // Tier 3: Abyssal
        assertEquals(500, cfg.abyssal.durability);
        assertEquals(-1.0, cfg.abyssal.maxRange);
        assertTrue(cfg.abyssal.crossDimensional);
        assertEquals(2.0f, cfg.abyssal.damageMultiplier);
        assertEquals(3.25f, cfg.abyssal.launchPower);
        assertEquals(12, cfg.abyssal.cooldownTicks);
        assertTrue(cfg.abyssal.canBindBosses);
        assertTrue(cfg.abyssal.returnsFromLavaAndVoid);
        assertTrue(cfg.abyssal.unbindOnVoidReturnKill);
        assertFalse(cfg.abyssal.unbindOnVoidTimeout);
        assertTrue(cfg.abyssal.unbindOnTargetDeath);
        assertEquals(15, cfg.abyssal.ritualXpLevels);
        assertEquals(6.0f, cfg.abyssal.ritualHealthCost);

        // Global settings
        assertEquals(0.5f, cfg.bossDamageMultiplier);
        assertTrue(cfg.allowPvpPlayers);
        assertTrue(cfg.enableBedTaglocks);
        assertTrue(cfg.enableStealthBackTaglock);
        assertTrue(cfg.enableVictimFeedback);
        assertTrue(cfg.enableVoodooWard);
        assertEquals(12, cfg.voodooWardCharges);
        assertTrue(cfg.tier3LavaPiercesFireResistance);
        assertTrue(cfg.enableNetherStarInfusion);
        assertTrue(cfg.enableWardTable);
        assertTrue(cfg.wardTableCrossDimensional);
        assertTrue(cfg.wardTableWorksUnloaded);
        assertTrue(cfg.unbindOnWardShatter);
        assertTrue(cfg.enablePortalTeleport);
        assertTrue(cfg.enableFallDamageSympathy);
        assertEquals(3.5f, cfg.minFallDamageBlocks, 1e-5f);
        assertEquals(10, cfg.worldHazardTickInterval);
        assertEquals(100, cfg.voidCurseMaxTicks);
    }

    @Test
    void gsonSaveAndLoadRoundTrip(@TempDir Path tempDir) {
        Path nestedDir = tempDir.resolve("nested/config");
        VoodooConfig original = VoodooConfig.defaults();
        original.straw.durability = 80;
        original.straw.maxRange = 256.0;
        original.straw.unbindOnTargetDeath = false;
        original.soul.cooldownTicks = 18;
        original.abyssal.unbindOnVoidTimeout = true;
        original.abyssal.unbindOnVoidReturnKill = false;
        original.abyssal.unbindOnTargetDeath = false;
        original.allowPvpPlayers = false;
        original.enableNetherStarInfusion = false;
        original.enableWardTable = false;
        original.wardTableCrossDimensional = false;
        original.wardTableWorksUnloaded = false;
        original.unbindOnWardShatter = false;
        original.enablePortalTeleport = false;
        original.enableFallDamageSympathy = false;
        original.minFallDamageBlocks = 5.0f;
        original.voodooWardCharges = 20;
        original.bossDamageMultiplier = 0.75f;
        original.voidCurseMaxTicks = 140;

        VoodooConfig copied = original.copy();
        assertFalse(copied.enableNetherStarInfusion);
        assertFalse(copied.enableWardTable);
        assertFalse(copied.wardTableCrossDimensional);
        assertFalse(copied.wardTableWorksUnloaded);
        assertFalse(copied.unbindOnWardShatter);
        assertFalse(copied.enablePortalTeleport);
        assertFalse(copied.enableFallDamageSympathy);
        assertEquals(5.0f, copied.minFallDamageBlocks, 1e-5f);
        copied.enableNetherStarInfusion = true;
        copied.enableWardTable = true;
        copied.wardTableCrossDimensional = true;
        copied.wardTableWorksUnloaded = true;
        copied.unbindOnWardShatter = true;
        copied.enablePortalTeleport = true;
        copied.enableFallDamageSympathy = true;
        copied.minFallDamageBlocks = 8.0f;
        assertFalse(original.enableNetherStarInfusion);
        assertFalse(original.enableWardTable);
        assertFalse(original.wardTableCrossDimensional);
        assertFalse(original.wardTableWorksUnloaded);
        assertFalse(original.unbindOnWardShatter);
        assertFalse(original.enablePortalTeleport);
        assertFalse(original.enableFallDamageSympathy);
        assertEquals(5.0f, original.minFallDamageBlocks, 1e-5f);

        original.save(nestedDir);

        Path savedFile = nestedDir.resolve(VoodooConfig.FILE_NAME);
        assertTrue(Files.exists(savedFile));

        VoodooConfig reloaded = VoodooConfig.loadOrCreate(nestedDir);
        assertEquals(80, reloaded.straw.durability);
        assertEquals(256.0, reloaded.straw.maxRange);
        assertFalse(reloaded.straw.unbindOnTargetDeath);
        assertEquals(18, reloaded.soul.cooldownTicks);
        assertTrue(reloaded.soul.unbindOnTargetDeath);
        assertTrue(reloaded.abyssal.unbindOnVoidTimeout);
        assertFalse(reloaded.abyssal.unbindOnVoidReturnKill);
        assertFalse(reloaded.abyssal.unbindOnTargetDeath);
        assertFalse(reloaded.allowPvpPlayers);
        assertFalse(reloaded.enableNetherStarInfusion);
        assertFalse(reloaded.enableWardTable);
        assertFalse(reloaded.wardTableCrossDimensional);
        assertFalse(reloaded.wardTableWorksUnloaded);
        assertFalse(reloaded.unbindOnWardShatter);
        assertFalse(reloaded.enablePortalTeleport);
        assertFalse(reloaded.enableFallDamageSympathy);
        assertEquals(5.0f, reloaded.minFallDamageBlocks, 1e-5f);
        assertEquals(20, reloaded.voodooWardCharges);
        assertEquals(0.75f, reloaded.bossDamageMultiplier);
        assertEquals(140, reloaded.voidCurseMaxTicks);
        // Unchanged defaults remain intact
        assertEquals(500, reloaded.abyssal.durability);
        assertTrue(reloaded.abyssal.returnsFromLavaAndVoid);
    }

    @Test
    void loadOrCreateCreatesDefaultsAndMergesPartialJson(@TempDir Path tempDir) throws IOException {
        Path freshDir = tempDir.resolve("fresh");
        VoodooConfig created = VoodooConfig.loadOrCreate(freshDir);
        assertTrue(Files.exists(freshDir.resolve(VoodooConfig.FILE_NAME)));
        assertEquals(64, created.straw.durability);

        Path partialDir = tempDir.resolve("partial");
        Files.createDirectories(partialDir);
        Files.writeString(
                partialDir.resolve(VoodooConfig.FILE_NAME),
                "{\"allowPvpPlayers\": false, \"straw\": {\"durability\": 99}, \"soul\": {\"durability\": 180}, \"abyssal\": {\"durability\": 500}}",
                StandardCharsets.UTF_8
        );

        VoodooConfig merged = VoodooConfig.loadOrCreate(partialDir);
        assertFalse(merged.allowPvpPlayers);
        assertEquals(99, merged.straw.durability);
        // Missing nested and sibling defaults safely populated (including per-tier unbindOnTargetDeath and Ward Table flags)
        assertEquals(128.0, merged.straw.maxRange);
        assertEquals(40, merged.straw.cooldownTicks);
        assertTrue(merged.straw.unbindOnTargetDeath);
        assertEquals(180, merged.soul.durability);
        assertTrue(merged.soul.unbindOnTargetDeath);
        assertEquals(500, merged.abyssal.durability);
        assertTrue(merged.abyssal.canBindBosses);
        assertTrue(merged.abyssal.unbindOnVoidReturnKill);
        assertTrue(merged.abyssal.unbindOnTargetDeath);
        assertEquals(12, merged.voodooWardCharges);
        assertTrue(merged.enableNetherStarInfusion);
        assertTrue(merged.enableWardTable);
        assertTrue(merged.wardTableCrossDimensional);
        assertTrue(merged.wardTableWorksUnloaded);
        assertTrue(merged.unbindOnWardShatter);
        assertTrue(merged.enablePortalTeleport);
        assertTrue(merged.enableFallDamageSympathy);
        assertEquals(3.5f, merged.minFallDamageBlocks, 1e-5f);
        // Verify merged file on disk was backfilled with new keys
        String rewritten = Files.readString(partialDir.resolve(VoodooConfig.FILE_NAME), StandardCharsets.UTF_8);
        assertTrue(rewritten.contains("\"unbindOnTargetDeath\""));
        assertTrue(rewritten.contains("\"enableNetherStarInfusion\""));
        assertTrue(rewritten.contains("\"enableWardTable\""));
        assertTrue(rewritten.contains("\"wardTableCrossDimensional\""));
        assertTrue(rewritten.contains("\"wardTableWorksUnloaded\""));
        assertTrue(rewritten.contains("\"unbindOnWardShatter\""));
        assertTrue(rewritten.contains("\"enablePortalTeleport\""));
        assertTrue(rewritten.contains("\"enableFallDamageSympathy\""));
        assertTrue(rewritten.contains("\"minFallDamageBlocks\""));

        // Invalid minFallDamageBlocks (< 1.0) safely falls back to default 3.5f
        Path invalidMinFallDir = tempDir.resolve("invalid-min-fall");
        Files.createDirectories(invalidMinFallDir);
        Files.writeString(
                invalidMinFallDir.resolve(VoodooConfig.FILE_NAME),
                "{\"minFallDamageBlocks\": 0.25}",
                StandardCharsets.UTF_8
        );
        VoodooConfig sanitized = VoodooConfig.loadOrCreate(invalidMinFallDir);
        assertEquals(3.5f, sanitized.minFallDamageBlocks, 1e-5f);

        // Malformed JSON safely falls back to defaults
        Path corruptDir = tempDir.resolve("corrupt");
        Files.createDirectories(corruptDir);
        Files.writeString(corruptDir.resolve(VoodooConfig.FILE_NAME), "{not valid json", StandardCharsets.UTF_8);
        VoodooConfig recovered = VoodooConfig.loadOrCreate(corruptDir);
        assertEquals(64, recovered.straw.durability);
        assertTrue(recovered.allowPvpPlayers);
    }

    @Test
    void voodooTierOrderingMetadataAndSettingsLookup(@TempDir Path tempDir) {
        assertEquals(3, VoodooTier.values().length);
        assertTrue(VoodooTier.STRAW.level() < VoodooTier.SOUL.level());
        assertTrue(VoodooTier.SOUL.level() < VoodooTier.ABYSSAL.level());

        assertEquals("straw", VoodooTier.STRAW.id());
        assertEquals(1, VoodooTier.STRAW.level());
        assertEquals("tooltip.voodoocraft.tier.straw", VoodooTier.STRAW.translationKey());
        assertEquals(ChatFormatting.GOLD, VoodooTier.STRAW.color());

        assertEquals("soul", VoodooTier.SOUL.id());
        assertEquals(2, VoodooTier.SOUL.level());
        assertEquals("tooltip.voodoocraft.tier.soul", VoodooTier.SOUL.translationKey());
        assertEquals(ChatFormatting.AQUA, VoodooTier.SOUL.color());

        assertEquals("abyssal", VoodooTier.ABYSSAL.id());
        assertEquals(3, VoodooTier.ABYSSAL.level());
        assertEquals("tooltip.voodoocraft.tier.abyssal", VoodooTier.ABYSSAL.translationKey());
        assertEquals(ChatFormatting.DARK_PURPLE, VoodooTier.ABYSSAL.color());

        assertNotNull(VoodooCraft.getConfig());

        VoodooConfig custom = VoodooConfig.defaults();
        custom.soul.durability = 222;
        custom.save(tempDir);
        VoodooCraft.loadConfig(tempDir);
        assertEquals(222, VoodooTier.SOUL.settings().durability);

        // Restore defaults for other tests
        VoodooConfig.defaults().save(tempDir);
        VoodooCraft.loadConfig(tempDir);
        assertEquals(160, VoodooTier.SOUL.settings().durability);
    }

    @Test
    void rangeDimensionBossAndDamageDecisionHelpers() {
        VoodooConfig cfg = VoodooConfig.defaults();

        // Range checks
        assertTrue(cfg.isWithinRange(VoodooTier.STRAW, 0.0));
        assertTrue(cfg.isWithinRange(VoodooTier.STRAW, 128.0));
        assertFalse(cfg.isWithinRange(VoodooTier.STRAW, 128.01));
        assertTrue(cfg.isWithinRange(VoodooTier.SOUL, 100_000.0));
        assertTrue(cfg.isWithinRange(VoodooTier.ABYSSAL, 1_000_000.0));

        // Dimension checks
        assertTrue(cfg.canReachDimension(VoodooTier.STRAW, true));
        assertFalse(cfg.canReachDimension(VoodooTier.STRAW, false));
        assertTrue(cfg.canReachDimension(VoodooTier.SOUL, true));
        assertFalse(cfg.canReachDimension(VoodooTier.SOUL, false));
        assertTrue(cfg.canReachDimension(VoodooTier.ABYSSAL, true));
        assertTrue(cfg.canReachDimension(VoodooTier.ABYSSAL, false));

        // Boss & PvP checks
        assertFalse(cfg.canTargetBoss(VoodooTier.STRAW, true));
        assertFalse(cfg.canTargetBoss(VoodooTier.SOUL, true));
        assertTrue(cfg.canTargetBoss(VoodooTier.ABYSSAL, true));
        assertTrue(cfg.canTargetBoss(VoodooTier.STRAW, false));

        assertTrue(cfg.canAffectTarget(VoodooTier.STRAW, false, true));
        cfg.allowPvpPlayers = false;
        assertFalse(cfg.canAffectTarget(VoodooTier.ABYSSAL, false, true));
        assertTrue(cfg.canAffectTarget(VoodooTier.ABYSSAL, true, false));

        // Boss ID helper
        assertTrue(VoodooDamageHelper.isBossEntityId("minecraft:ender_dragon"));
        assertTrue(VoodooDamageHelper.isBossEntityId("minecraft:wither"));
        assertTrue(VoodooDamageHelper.isBossEntityId("minecraft:warden"));
        assertTrue(VoodooDamageHelper.isBossEntityId("minecraft:elder_guardian"));
        assertFalse(VoodooDamageHelper.isBossEntityId("minecraft:zombie"));
        assertFalse(VoodooDamageHelper.isBossEntityId(null));

        // Effective damage scaling
        assertEquals(4.0f, cfg.calculateEffectiveDamage(VoodooTier.STRAW, 4.0f, false), 1e-5f);
        assertEquals(5.4f, cfg.calculateEffectiveDamage(VoodooTier.SOUL, 4.0f, false), 1e-5f);
        assertEquals(8.0f, cfg.calculateEffectiveDamage(VoodooTier.ABYSSAL, 4.0f, false), 1e-5f);
        assertEquals(4.0f, cfg.calculateEffectiveDamage(VoodooTier.ABYSSAL, 4.0f, true), 1e-5f);
    }

    @Test
    void boundTargetCodecAndWithOwnerRoundTrip() {
        UUID targetId = UUID.fromString("11111111-2222-3333-4444-555555555555");
        UUID ownerId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

        BoundTarget unboundOwner = new BoundTarget(targetId, "Alex", true, "minecraft:player", Optional.empty());
        BoundTarget withOwner = unboundOwner.withOwner(ownerId);

        assertEquals(Optional.empty(), unboundOwner.ownerUuid());
        assertEquals(Optional.of(ownerId), withOwner.ownerUuid());
        assertEquals(targetId, withOwner.targetUuid());
        assertEquals("Alex", withOwner.targetName());
        assertTrue(withOwner.isPlayer());
        assertEquals("minecraft:player", withOwner.entityTypeId());

        var encoded = BoundTarget.CODEC.encodeStart(JsonOps.INSTANCE, withOwner).getOrThrow();
        BoundTarget decoded = BoundTarget.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(withOwner, decoded);
    }

    @Test
    void fallAndPortalCurseMetadataAndFallDamageCurve() {
        // Curse enum metadata
        assertEquals(2, VoodooCurseType.FALL.wardChargeCost());
        assertTrue(VoodooCurseType.FALL.isWorldHazard());
        assertEquals(4, VoodooCurseType.PORTAL.wardChargeCost());
        assertTrue(VoodooCurseType.PORTAL.isWorldHazard());

        // Below or equal to minimum drop threshold produces zero damage
        assertEquals(0.0f, VoodooEffectDispatcher.calculateRawFallDamage(0.0, 1.0f, 3.5), 1e-5f);
        assertEquals(0.0f, VoodooEffectDispatcher.calculateRawFallDamage(2.5, 1.0f, 3.5), 1e-5f);
        assertEquals(0.0f, VoodooEffectDispatcher.calculateRawFallDamage(3.5, 1.0f, 3.5), 1e-5f);
        assertEquals(0.0f, VoodooEffectDispatcher.calculateRawFallDamage(Double.NaN, 1.0f, 3.5), 1e-5f);
        assertEquals(0.0f, VoodooEffectDispatcher.calculateRawFallDamage(12.0, 0.0f, 3.5), 1e-5f);

        // Vanilla fall damage curve above threshold: max(1.0, (blocks - 3.0) * multiplier)
        assertEquals(1.0f, VoodooEffectDispatcher.calculateRawFallDamage(3.6, 1.0f, 3.5), 1e-5f);
        assertEquals(7.0f, VoodooEffectDispatcher.calculateRawFallDamage(10.0, 1.0f, 3.5), 1e-5f);
        assertEquals(20.0f, VoodooEffectDispatcher.calculateRawFallDamage(23.0, 1.0f, 3.5), 1e-5f);

        // Hay Bale 80% reduction (0.2f multiplier) + minimum 1.0f floor
        assertEquals(4.0f, VoodooEffectDispatcher.calculateRawFallDamage(23.0, 0.2f, 3.5), 1e-5f);
        assertEquals(1.0f, VoodooEffectDispatcher.calculateRawFallDamage(5.0, 0.2f, 3.5), 1e-5f);
    }
}
