package com.voodoocraft.ritual;

import com.voodoocraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Scans the 3-tier Occult Ritual Circle multiblock around a Voodoo Altar:
 * <ul>
 *     <li>Tier 1 (Lesser, 5x5): Crying Obsidian core, 8 Obsidian ring stones, 4 Lit Candles, 4 Soul Lanterns.</li>
 *     <li>Tier 2 (Greater, 7x7): 4 two-block Obsidian pillars, 4 Gold Blocks, 8 Redstone Dust traces.</li>
 *     <li>Tier 3 (Abyssal, 9x9): 4 Diamond Block caps, 4 three-block Crying Obsidian pillars,
 *         4 Wither Skeleton Skulls, 4 Soul Sand/Soil braziers, 4 Soul Fire flames.</li>
 * </ul>
 */
public final class RitualCircleDetector {

    public record MissingBlock(BlockPos pos, String blockName) {
    }

    public record CircleScanResult(int tier, List<MissingBlock> missingForNextTier) {
    }

    public record BlueprintBlock(int dx, int dy, int dz, int minTier, String displayName, Item displayItem) {
    }

    private record Requirement(
            int dx,
            int dy,
            int dz,
            int minTier,
            String label,
            Supplier<Item> displayItem,
            Predicate<BlockState> matcher
    ) {
        BlueprintBlock toBlueprintBlock() {
            return new BlueprintBlock(this.dx, this.dy, this.dz, this.minTier, this.label, this.displayItem.get());
        }
    }

    private static final List<Requirement> TIER_1_REQUIREMENTS = buildTier1Requirements();
    private static final List<Requirement> TIER_2_REQUIREMENTS = buildTier2Requirements();
    private static final List<Requirement> TIER_3_REQUIREMENTS = buildTier3Requirements();

    private RitualCircleDetector() {
    }

    private static List<Requirement> buildTier1Requirements() {
        List<Requirement> list = new ArrayList<>(17);
        Predicate<BlockState> cryingObsidian = state -> state.is(Blocks.CRYING_OBSIDIAN);
        Predicate<BlockState> obsidian = state -> state.is(Blocks.OBSIDIAN);
        Predicate<BlockState> litCandle = state -> state.getBlock() instanceof CandleBlock
                && state.hasProperty(CandleBlock.LIT)
                && state.getValue(CandleBlock.LIT);
        Predicate<BlockState> soulLantern = state -> state.is(Blocks.SOUL_LANTERN);

        // Center beneath altar
        list.add(new Requirement(0, -1, 0, 1, "Crying Obsidian", () -> Items.CRYING_OBSIDIAN, cryingObsidian));

        // 8 Obsidian ring blocks at radius 2, y - 1
        int[][] obsidianOffsets = {
                {-2, -1, 0}, {2, -1, 0}, {0, -1, -2}, {0, -1, 2},
                {-2, -1, -2}, {-2, -1, 2}, {2, -1, -2}, {2, -1, 2}
        };
        for (int[] off : obsidianOffsets) {
            list.add(new Requirement(off[0], off[1], off[2], 1, "Obsidian", () -> Items.OBSIDIAN, obsidian));
        }

        // 4 Lit Candles at corners (+-2, 0, +-2)
        int[][] candleOffsets = {
                {-2, 0, -2}, {-2, 0, 2}, {2, 0, -2}, {2, 0, 2}
        };
        for (int[] off : candleOffsets) {
            list.add(new Requirement(off[0], off[1], off[2], 1, "Lit Candle", () -> Items.CANDLE, litCandle));
        }

        // 4 Soul Lanterns at cardinals (+-2, 0, 0) & (0, 0, +-2)
        int[][] lanternOffsets = {
                {-2, 0, 0}, {2, 0, 0}, {0, 0, -2}, {0, 0, 2}
        };
        for (int[] off : lanternOffsets) {
            list.add(new Requirement(off[0], off[1], off[2], 1, "Soul Lantern", () -> Items.SOUL_LANTERN, soulLantern));
        }
        return List.copyOf(list);
    }

    private static List<Requirement> buildTier2Requirements() {
        List<Requirement> list = new ArrayList<>(20);
        Predicate<BlockState> obsidian = state -> state.is(Blocks.OBSIDIAN);
        Predicate<BlockState> goldBlock = state -> state.is(Blocks.GOLD_BLOCK);
        Predicate<BlockState> redstone = state -> state.is(Blocks.REDSTONE_WIRE);

        // 4 two-block Obsidian pillars at (+-3, 0..1, +-3)
        int[][] corners = {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}};
        for (int[] c : corners) {
            list.add(new Requirement(c[0], 0, c[1], 2, "Obsidian", () -> Items.OBSIDIAN, obsidian));
            list.add(new Requirement(c[0], 1, c[1], 2, "Obsidian", () -> Items.OBSIDIAN, obsidian));
        }

        // 4 Gold Blocks at cardinals (+-3, 0, 0) & (0, 0, +-3)
        int[][] goldOffsets = {{-3, 0, 0}, {3, 0, 0}, {0, 0, -3}, {0, 0, 3}};
        for (int[] off : goldOffsets) {
            list.add(new Requirement(off[0], off[1], off[2], 2, "Gold Block", () -> Items.GOLD_BLOCK, goldBlock));
        }

        // 8 Redstone Wire traces at (+-2, 0, +-1) & (+-1, 0, +-2)
        int[][] wireOffsets = {
                {-2, 0, -1}, {-2, 0, 1}, {2, 0, -1}, {2, 0, 1},
                {-1, 0, -2}, {1, 0, -2}, {-1, 0, 2}, {1, 0, 2}
        };
        for (int[] off : wireOffsets) {
            list.add(new Requirement(off[0], off[1], off[2], 2, "Redstone Dust", () -> Items.REDSTONE, redstone));
        }
        return List.copyOf(list);
    }

    private static List<Requirement> buildTier3Requirements() {
        List<Requirement> list = new ArrayList<>(28);
        Predicate<BlockState> diamondBlock = state -> state.is(Blocks.DIAMOND_BLOCK);
        Predicate<BlockState> cryingObsidian = state -> state.is(Blocks.CRYING_OBSIDIAN);
        Predicate<BlockState> witherSkull = state -> state.is(Blocks.WITHER_SKELETON_SKULL);
        Predicate<BlockState> soulSoilOrSand = state -> state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL);
        Predicate<BlockState> soulFire = state -> state.is(Blocks.SOUL_FIRE);

        // 4 Diamond Blocks capping the Tier 2 Obsidian pillars at (+-3, 2, +-3)
        int[][] innerCorners = {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}};
        for (int[] c : innerCorners) {
            list.add(new Requirement(c[0], 2, c[1], 3, "Diamond Block", () -> Items.DIAMOND_BLOCK, diamondBlock));
        }

        // 4 three-block Crying Obsidian pillars topped with Wither Skeleton Skulls at (+-4, 0..3, +-4)
        int[][] outerCorners = {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}};
        for (int[] c : outerCorners) {
            list.add(new Requirement(c[0], 0, c[1], 3, "Crying Obsidian", () -> Items.CRYING_OBSIDIAN, cryingObsidian));
            list.add(new Requirement(c[0], 1, c[1], 3, "Crying Obsidian", () -> Items.CRYING_OBSIDIAN, cryingObsidian));
            list.add(new Requirement(c[0], 2, c[1], 3, "Crying Obsidian", () -> Items.CRYING_OBSIDIAN, cryingObsidian));
            list.add(new Requirement(c[0], 3, c[1], 3, "Wither Skeleton Skull", () -> Items.WITHER_SKELETON_SKULL, witherSkull));
        }

        // 4 Soul Sand/Soil braziers at (+-4, -1, 0) & (0, -1, +-4) topped with Soul Fire (lit with Flint & Steel)
        int[][] cardinals = {{-4, 0}, {4, 0}, {0, -4}, {0, 4}};
        for (int[] c : cardinals) {
            list.add(new Requirement(c[0], -1, c[1], 3, "Soul Sand / Soul Soil", () -> Items.SOUL_SAND, soulSoilOrSand));
            list.add(new Requirement(c[0], 0, c[1], 3, "Soul Fire", () -> Items.FLINT_AND_STEEL, soulFire));
        }
        return List.copyOf(list);
    }

    /**
     * Returns the complete 3D blueprint for {@code tier} (1..3), including the center Voodoo Altar
     * at {@code (0, 0, 0)} and every block required from Tier 1 up through {@code tier}.
     */
    public static List<BlueprintBlock> getBlueprint(int tier) {
        List<BlueprintBlock> result = new ArrayList<>();
        result.add(new BlueprintBlock(0, 0, 0, 0, "Voodoo Altar", ModItems.voodooAltar()));
        if (tier >= 1) {
            for (Requirement req : TIER_1_REQUIREMENTS) {
                result.add(req.toBlueprintBlock());
            }
        }
        if (tier >= 2) {
            for (Requirement req : TIER_2_REQUIREMENTS) {
                result.add(req.toBlueprintBlock());
            }
        }
        if (tier >= 3) {
            for (Requirement req : TIER_3_REQUIREMENTS) {
                result.add(req.toBlueprintBlock());
            }
        }
        return List.copyOf(result);
    }

    /**
     * Returns only the blueprint blocks (excluding the center altar) for {@code targetTier}
     * whose world block at {@code altarPos.offset(dx, dy, dz)} does not yet satisfy the requirement.
     */
    public static List<BlueprintBlock> getMissingBlueprintBlocks(Level level, BlockPos altarPos, int targetTier) {
        if (level == null || altarPos == null || targetTier < 1) {
            return List.of();
        }
        List<BlueprintBlock> missing = new ArrayList<>();
        collectMissingBlueprints(level, altarPos, TIER_1_REQUIREMENTS, missing);
        if (targetTier >= 2) {
            collectMissingBlueprints(level, altarPos, TIER_2_REQUIREMENTS, missing);
        }
        if (targetTier >= 3) {
            collectMissingBlueprints(level, altarPos, TIER_3_REQUIREMENTS, missing);
        }
        return List.copyOf(missing);
    }

    private static void collectMissingBlueprints(Level level, BlockPos altarPos, List<Requirement> requirements,
                                                 List<BlueprintBlock> out) {
        for (Requirement req : requirements) {
            BlockPos targetPos = altarPos.offset(req.dx(), req.dy(), req.dz());
            BlockState state = level.getBlockState(targetPos);
            if (!req.matcher().test(state)) {
                BlueprintBlock resolved = resolveMissingBlueprint(level, altarPos, req, state);
                if (resolved != null) {
                    out.add(resolved);
                }
            }
        }
    }

    /**
     * When a candle is already placed (just unlit) or Soul Sand/Soil is already beneath a missing
     * Soul Fire spot, show Flint & Steel in the hologram so players immediately see it needs lighting.
     * Before Soul Sand/Soil is placed, hide the Soul Fire hologram so players place the Soul Sand
     * first without confusing it for a Soul Torch.
     */
    private static BlueprintBlock resolveMissingBlueprint(Level level, BlockPos altarPos, Requirement req,
                                                          BlockState currentState) {
        if ("Lit Candle".equals(req.label()) && currentState.getBlock() instanceof CandleBlock) {
            return new BlueprintBlock(
                    req.dx(), req.dy(), req.dz(), req.minTier(),
                    "Ignite Candle (Flint & Steel)", Items.FLINT_AND_STEEL
            );
        }
        if ("Soul Fire".equals(req.label())) {
            BlockState below = level.getBlockState(altarPos.offset(req.dx(), req.dy() - 1, req.dz()));
            if (below.is(Blocks.SOUL_SAND) || below.is(Blocks.SOUL_SOIL)) {
                return new BlueprintBlock(
                        req.dx(), req.dy(), req.dz(), req.minTier(),
                        "Ignite Soul Fire (Flint & Steel)", Items.FLINT_AND_STEEL
                );
            }
            return null;
        }
        return req.toBlueprintBlock();
    }

    /**
     * Automatically places all missing blocks required for {@code targetTier} (1..3) around
     * {@code altarPos} in bottom-to-top Y order (used by Creative-mode players via Sneak + Right-Click
     * with the Voodoo Grimoire while a circle hologram is active).
     *
     * @return number of blocks placed or ignited.
     */
    public static int autoBuildCircle(ServerLevel level, BlockPos altarPos, int targetTier) {
        if (level == null || altarPos == null || targetTier < 1) {
            return 0;
        }
        List<Requirement> all = new ArrayList<>();
        all.addAll(TIER_1_REQUIREMENTS);
        if (targetTier >= 2) {
            all.addAll(TIER_2_REQUIREMENTS);
        }
        if (targetTier >= 3) {
            all.addAll(TIER_3_REQUIREMENTS);
        }
        // Place lower Y layers first so Candles, Redstone, Skulls, and Soul Fire have valid support below
        all.sort(Comparator.comparingInt(Requirement::dy));

        int placed = 0;
        for (Requirement req : all) {
            BlockPos targetPos = altarPos.offset(req.dx(), req.dy(), req.dz());
            BlockState current = level.getBlockState(targetPos);
            if (req.matcher().test(current)) {
                continue;
            }
            BlockState desired = defaultStateForRequirement(req.label());
            if (desired != null) {
                level.setBlock(targetPos, desired, Block.UPDATE_ALL);
                placed++;
            }
        }
        return placed;
    }

    private static BlockState defaultStateForRequirement(String label) {
        return switch (label) {
            case "Crying Obsidian" -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case "Obsidian" -> Blocks.OBSIDIAN.defaultBlockState();
            case "Lit Candle" -> Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true);
            case "Soul Lantern" -> Blocks.SOUL_LANTERN.defaultBlockState();
            case "Gold Block" -> Blocks.GOLD_BLOCK.defaultBlockState();
            case "Redstone Dust" -> Blocks.REDSTONE_WIRE.defaultBlockState();
            case "Diamond Block" -> Blocks.DIAMOND_BLOCK.defaultBlockState();
            case "Wither Skeleton Skull" -> Blocks.WITHER_SKELETON_SKULL.defaultBlockState();
            case "Soul Sand / Soul Soil" -> Blocks.SOUL_SAND.defaultBlockState();
            case "Soul Fire" -> Blocks.SOUL_FIRE.defaultBlockState();
            default -> null;
        };
    }

    /**
     * Scans the Occult Circle around {@code altarPos} and returns the achieved tier (0..3)
     * together with any missing blocks required to unlock the next tier.
     */
    public static CircleScanResult scan(Level level, BlockPos altarPos) {
        List<MissingBlock> missing1 = collectMissing(level, altarPos, TIER_1_REQUIREMENTS);
        if (!missing1.isEmpty()) {
            return new CircleScanResult(0, List.copyOf(missing1));
        }

        List<MissingBlock> missing2 = collectMissing(level, altarPos, TIER_2_REQUIREMENTS);
        if (!missing2.isEmpty()) {
            return new CircleScanResult(1, List.copyOf(missing2));
        }

        List<MissingBlock> missing3 = collectMissing(level, altarPos, TIER_3_REQUIREMENTS);
        if (!missing3.isEmpty()) {
            return new CircleScanResult(2, List.copyOf(missing3));
        }

        return new CircleScanResult(3, List.of());
    }

    private static List<MissingBlock> collectMissing(Level level, BlockPos altarPos, List<Requirement> requirements) {
        List<MissingBlock> missing = new ArrayList<>();
        for (Requirement req : requirements) {
            BlockPos targetPos = altarPos.offset(req.dx(), req.dy(), req.dz());
            BlockState state = level.getBlockState(targetPos);
            if (!req.matcher().test(state)) {
                missing.add(new MissingBlock(targetPos, req.label()));
            }
        }
        return missing;
    }

    /**
     * Spawns visible guide particles at every missing block coordinate for the next tier.
     */
    public static void spawnMissingGuideParticles(ServerLevel level, CircleScanResult result) {
        if (result == null || result.missingForNextTier().isEmpty()) {
            return;
        }
        for (MissingBlock missing : result.missingForNextTier()) {
            BlockPos pos = missing.pos();
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5;
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 4, 0.12, 0.18, 0.12, 0.01);
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 2, 0.10, 0.10, 0.10, 0.01);
        }
    }

    /**
     * Groups missing block counts into a compact human-readable summary such as
     * {@code "4x Gold Block, 8x Redstone Dust"}.
     */
    public static String formatMissingSummary(CircleScanResult result) {
        if (result == null || result.missingForNextTier().isEmpty()) {
            return "None";
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (MissingBlock missing : result.missingForNextTier()) {
            counts.merge(missing.blockName(), 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(", ");
            }
            sb.append(entry.getValue()).append("x ").append(entry.getKey());
        }
        return sb.toString();
    }

    /**
     * Returns the display title for a circle tier (0..3).
     */
    public static String tierName(int tier) {
        return switch (tier) {
            case 1 -> "Lesser Circle (Tier I)";
            case 2 -> "Greater Circle (Tier II)";
            case 3 -> "Abyssal Circle (Tier III)";
            default -> "No Circle (Tier 0)";
        };
    }
}
