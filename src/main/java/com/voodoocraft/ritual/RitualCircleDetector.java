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
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Scans the 3-tier Bayou Voodoo Occult Ritual Circle multiblock around a Voodoo Altar:
 * <ul>
 *     <li>Tier 1 (Bayou Circle, 5x5, 17 blocks): Muddy Mangrove Roots core, 4 Moss Blocks,
 *         4 Mossy Cobblestone stepping stones, 4 Mangrove Log stumps topped with 4 Lit Candles.</li>
 *     <li>Tier 2 (Swamp Coven, 7x7, +20 blocks): 4 Moss Blocks under 4 Water Cauldrons,
 *         4 Muddy Mangrove Roots under 4 Mangrove Roots topped with 4 Soul Lanterns.</li>
 *     <li>Tier 3 (Abyssal Bayou, 9x9, +28 blocks): 4 Mossy Cobblestone hearths under 4 Lit Soul Campfires,
 *         4 three-block Mangrove totem pillars (Mangrove Roots, Mangrove Log, Stripped Mangrove Log)
 *         crowned with 4 Wither Skeleton Skulls, and 4 inner Swamp Flora offerings on the Moss pads.</li>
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

    private static final Predicate<BlockState> MUDDY_OR_MANGROVE_ROOTS = state ->
            state.is(Blocks.MUDDY_MANGROVE_ROOTS) || state.is(Blocks.MANGROVE_ROOTS);

    private static final Predicate<BlockState> MOSS_BLOCK = state ->
            state.is(Blocks.MOSS_BLOCK);

    private static final Predicate<BlockState> MOSSY_STONE = state ->
            state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.MOSSY_STONE_BRICKS);

    private static final Predicate<BlockState> BAYOU_LOG = state ->
            state.is(Blocks.MANGROVE_LOG)
                    || state.is(Blocks.MANGROVE_WOOD)
                    || state.is(Blocks.DARK_OAK_LOG)
                    || state.is(Blocks.DARK_OAK_WOOD)
                    || state.is(Blocks.OAK_LOG)
                    || state.is(Blocks.OAK_WOOD);

    private static final Predicate<BlockState> STRIPPED_MANGROVE = state ->
            state.is(Blocks.STRIPPED_MANGROVE_LOG)
                    || state.is(Blocks.STRIPPED_MANGROVE_WOOD)
                    || state.is(Blocks.MANGROVE_PLANKS);

    private static final Predicate<BlockState> LIT_CANDLE = state ->
            state.getBlock() instanceof CandleBlock
                    && state.hasProperty(CandleBlock.LIT)
                    && state.getValue(CandleBlock.LIT);

    private static final Predicate<BlockState> WATER_CAULDRON = state ->
            state.is(Blocks.WATER_CAULDRON)
                    && (!state.hasProperty(LayeredCauldronBlock.LEVEL)
                    || state.getValue(LayeredCauldronBlock.LEVEL) > 0);

    private static final Predicate<BlockState> MANGROVE_ROOTS = state ->
            state.is(Blocks.MANGROVE_ROOTS);

    private static final Predicate<BlockState> SOUL_LANTERN = state ->
            state.is(Blocks.SOUL_LANTERN);

    private static final Predicate<BlockState> LIT_SOUL_CAMPFIRE = state ->
            state.is(Blocks.SOUL_CAMPFIRE)
                    && state.hasProperty(CampfireBlock.LIT)
                    && state.getValue(CampfireBlock.LIT);

    private static final Predicate<BlockState> WITHER_SKULL = state ->
            state.is(Blocks.WITHER_SKELETON_SKULL);

    private static final Predicate<BlockState> SWAMP_FLORA = state ->
            state.is(Blocks.FERN)
                    || state.is(Blocks.LARGE_FERN)
                    || state.is(Blocks.BLUE_ORCHID)
                    || state.is(Blocks.WITHER_ROSE)
                    || state.is(Blocks.RED_MUSHROOM)
                    || state.is(Blocks.BROWN_MUSHROOM)
                    || state.is(Blocks.SWEET_BERRY_BUSH)
                    || state.is(Blocks.MANGROVE_PROPAGULE)
                    || state.is(Blocks.POTTED_FERN)
                    || state.is(Blocks.POTTED_BLUE_ORCHID)
                    || state.is(Blocks.POTTED_WITHER_ROSE)
                    || state.is(Blocks.POTTED_RED_MUSHROOM)
                    || state.is(Blocks.POTTED_BROWN_MUSHROOM)
                    || state.is(Blocks.POTTED_MANGROVE_PROPAGULE);

    private static final List<Requirement> TIER_1_REQUIREMENTS = buildTier1Requirements();
    private static final List<Requirement> TIER_2_REQUIREMENTS = buildTier2Requirements();
    private static final List<Requirement> TIER_3_REQUIREMENTS = buildTier3Requirements();

    private RitualCircleDetector() {
    }

    private static List<Requirement> buildTier1Requirements() {
        List<Requirement> list = new ArrayList<>(17);

        // Center beneath altar: gnarled muddy mangrove roots
        list.add(new Requirement(0, -1, 0, 1, "Muddy Mangrove Roots", () -> Items.MUDDY_MANGROVE_ROOTS, MUDDY_OR_MANGROVE_ROOTS));

        // 4 Moss Blocks surrounding the altar at (+-1, -1, +-1) (also host Tier 3 Swamp Flora above)
        int[][] innerDiagonals = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        for (int[] off : innerDiagonals) {
            list.add(new Requirement(off[0], -1, off[1], 1, "Moss Block", () -> Items.MOSS_BLOCK, MOSS_BLOCK));
        }

        // 4 Mossy Cobblestone stepping stones at cardinals (+-2, -1, 0) & (0, -1, +-2)
        int[][] innerCardinals = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int[] off : innerCardinals) {
            list.add(new Requirement(off[0], -1, off[1], 1, "Mossy Cobblestone", () -> Items.MOSSY_COBBLESTONE, MOSSY_STONE));
        }

        // 4 Mangrove Log stumps at (+-2, 0, +-2) topped with 4 Lit Candles at (+-2, +1, +-2)
        int[][] candleStumps = {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}};
        for (int[] off : candleStumps) {
            list.add(new Requirement(off[0], 0, off[1], 1, "Mangrove Log", () -> Items.MANGROVE_LOG, BAYOU_LOG));
            list.add(new Requirement(off[0], 1, off[1], 1, "Lit Candle", () -> Items.CANDLE, LIT_CANDLE));
        }
        return List.copyOf(list);
    }

    private static List<Requirement> buildTier2Requirements() {
        List<Requirement> list = new ArrayList<>(20);

        // 4 Moss Blocks at (+-3, -1, 0) & (0, -1, +-3) beneath 4 Water Cauldrons at y=0
        int[][] midCardinals = {{-3, 0}, {3, 0}, {0, -3}, {0, 3}};
        for (int[] off : midCardinals) {
            list.add(new Requirement(off[0], -1, off[1], 2, "Moss Block", () -> Items.MOSS_BLOCK, MOSS_BLOCK));
            list.add(new Requirement(off[0], 0, off[1], 2, "Water Cauldron", () -> Items.CAULDRON, WATER_CAULDRON));
        }

        // 4 Rooted Lantern Posts at (+-3, -1..+1, +-3): Muddy Roots -> Mangrove Roots -> Soul Lantern
        int[][] midCorners = {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}};
        for (int[] c : midCorners) {
            list.add(new Requirement(c[0], -1, c[1], 2, "Muddy Mangrove Roots", () -> Items.MUDDY_MANGROVE_ROOTS, MUDDY_OR_MANGROVE_ROOTS));
            list.add(new Requirement(c[0], 0, c[1], 2, "Mangrove Roots", () -> Items.MANGROVE_ROOTS, MANGROVE_ROOTS));
            list.add(new Requirement(c[0], 1, c[1], 2, "Soul Lantern", () -> Items.SOUL_LANTERN, SOUL_LANTERN));
        }
        return List.copyOf(list);
    }

    private static List<Requirement> buildTier3Requirements() {
        List<Requirement> list = new ArrayList<>(28);

        // 4 Mossy Cobblestone hearths at (+-4, -1, 0) & (0, -1, +-4) beneath 4 Lit Soul Campfires at y=0
        int[][] outerCardinals = {{-4, 0}, {4, 0}, {0, -4}, {0, 4}};
        for (int[] c : outerCardinals) {
            list.add(new Requirement(c[0], -1, c[1], 3, "Mossy Cobblestone", () -> Items.MOSSY_COBBLESTONE, MOSSY_STONE));
            list.add(new Requirement(c[0], 0, c[1], 3, "Lit Soul Campfire", () -> Items.SOUL_CAMPFIRE, LIT_SOUL_CAMPFIRE));
        }

        // 4 Bayou Totem Pillars at (+-4, 0..+3, +-4):
        // Mangrove Roots -> Mangrove Log -> Stripped Mangrove Log -> Wither Skeleton Skull
        int[][] outerCorners = {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}};
        for (int[] c : outerCorners) {
            list.add(new Requirement(c[0], 0, c[1], 3, "Mangrove Roots", () -> Items.MANGROVE_ROOTS, MANGROVE_ROOTS));
            list.add(new Requirement(c[0], 1, c[1], 3, "Mangrove Log", () -> Items.MANGROVE_LOG, BAYOU_LOG));
            list.add(new Requirement(c[0], 2, c[1], 3, "Stripped Mangrove Log", () -> Items.STRIPPED_MANGROVE_LOG, STRIPPED_MANGROVE));
            list.add(new Requirement(c[0], 3, c[1], 3, "Wither Skeleton Skull", () -> Items.WITHER_SKELETON_SKULL, WITHER_SKULL));
        }

        // 4 Swamp Flora offerings growing on top of the Tier 1 inner Moss Blocks at (+-1, 0, +-1)
        int[][] innerDiagonals = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        for (int[] off : innerDiagonals) {
            list.add(new Requirement(off[0], 0, off[1], 3, "Swamp Flora", () -> Items.FERN, SWAMP_FLORA));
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
                BlueprintBlock resolved = resolveMissingBlueprint(req, state);
                if (resolved != null) {
                    out.add(resolved);
                }
            }
        }
    }

    /**
     * Provides smart interactive tool holograms when the base block is placed but needs activation:
     * <ul>
     *     <li>Unlit Candle -> Flint &amp; Steel</li>
     *     <li>Empty Cauldron -> Water Bucket</li>
     *     <li>Unlit Soul Campfire -> Flint &amp; Steel</li>
     * </ul>
     */
    private static BlueprintBlock resolveMissingBlueprint(Requirement req, BlockState currentState) {
        if ("Lit Candle".equals(req.label()) && currentState.getBlock() instanceof CandleBlock) {
            return new BlueprintBlock(
                    req.dx(), req.dy(), req.dz(), req.minTier(),
                    "Ignite Candle (Flint & Steel)", Items.FLINT_AND_STEEL
            );
        }
        if ("Water Cauldron".equals(req.label()) && currentState.is(Blocks.CAULDRON)) {
            return new BlueprintBlock(
                    req.dx(), req.dy(), req.dz(), req.minTier(),
                    "Fill Cauldron (Water Bucket)", Items.WATER_BUCKET
            );
        }
        if ("Lit Soul Campfire".equals(req.label()) && currentState.is(Blocks.SOUL_CAMPFIRE)) {
            return new BlueprintBlock(
                    req.dx(), req.dy(), req.dz(), req.minTier(),
                    "Ignite Soul Campfire (Flint & Steel)", Items.FLINT_AND_STEEL
            );
        }
        return req.toBlueprintBlock();
    }

    /**
     * Automatically places all missing blocks required for {@code targetTier} (1..3) around
     * {@code altarPos} in bottom-to-top Y order (used by Creative-mode players via Sneak + Right-Click
     * with the Voodoo Grimoire while a circle hologram is active).
     *
     * @return number of blocks placed or activated.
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
        // Place lower Y layers first so Candles, Lanterns, Flora, and Skulls have valid support below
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
            case "Muddy Mangrove Roots" -> Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState();
            case "Moss Block" -> Blocks.MOSS_BLOCK.defaultBlockState();
            case "Mossy Cobblestone" -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case "Mangrove Log" -> Blocks.MANGROVE_LOG.defaultBlockState();
            case "Lit Candle" -> Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true);
            case "Water Cauldron" -> Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL);
            case "Mangrove Roots" -> Blocks.MANGROVE_ROOTS.defaultBlockState();
            case "Soul Lantern" -> Blocks.SOUL_LANTERN.defaultBlockState();
            case "Lit Soul Campfire" -> Blocks.SOUL_CAMPFIRE.defaultBlockState()
                    .setValue(CampfireBlock.LIT, true);
            case "Stripped Mangrove Log" -> Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState();
            case "Wither Skeleton Skull" -> Blocks.WITHER_SKELETON_SKULL.defaultBlockState();
            case "Swamp Flora" -> Blocks.FERN.defaultBlockState();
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
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 2, 0.10, 0.10, 0.10, 0.01);
        }
    }

    /**
     * Groups missing block counts into a compact human-readable summary such as
     * {@code "4x Water Cauldron, 4x Soul Lantern"}.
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
            case 1 -> "Bayou Circle (Tier I)";
            case 2 -> "Swamp Coven (Tier II)";
            case 3 -> "Abyssal Bayou (Tier III)";
            default -> "No Circle (Tier 0)";
        };
    }
}
