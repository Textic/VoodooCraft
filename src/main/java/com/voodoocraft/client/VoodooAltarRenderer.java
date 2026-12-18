package com.voodoocraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.item.TaglockNeedleItem;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.ritual.RitualCircleDetector;
//? if >=1.21.11 {
import java.util.ArrayList;
//?}
import java.util.List;
//? if >=1.21.11 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.Vec3;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
*///?}
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else if >=1.21.11 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Renders the offering levitating above the Voodoo Altar, an orbiting ring of up to 4
 * glowing filled Taglock Needles when souls are queued for an Occult Circle Ritual,
 * and an optional in-world 3D ghost-block hologram of missing Ritual Circle blocks.
 */
public class VoodooAltarRenderer implements
//? if >=1.21.11 {
        BlockEntityRenderer<VoodooAltarBlockEntity, VoodooAltarRenderer.VoodooAltarRenderState> {
//?} else {
/*        BlockEntityRenderer<VoodooAltarBlockEntity> {
*///?}

    private static final float BASE_Y = 1.18f;
    private static final float RITUAL_RISE_Y = 0.40f;
    private static final float BASE_SCALE = 0.65f;
    private static final int MAX_ORBIT_SOULS = 4;
    private static final float ORBIT_RADIUS = 0.28f;
    private static final float ORBIT_SCALE = 0.45f;
    private static final int MAX_GHOST_BLOCKS = 72;
    private static final int FULL_BRIGHT_LIGHT = 0xF000F0;
    private static final int RENDER_VIEW_DISTANCE = 64;

    private static float computeYOffset(VoodooAltarBlockEntity altar, float partialTick) {
        float time = altar.getClientBobTicks() + partialTick;
        float progress = altar.getRitualProgress(partialTick);
        float bobAmplitude = altar.isRitualActive() ? 0.03f : 0.055f;
        float bobSpeed = altar.isRitualActive() ? 0.25f : 0.08f;
        float bob = Mth.sin(time * bobSpeed) * bobAmplitude;
        return BASE_Y + progress * RITUAL_RISE_Y + bob;
    }

    private static float computeRotationDegrees(VoodooAltarBlockEntity altar, float partialTick) {
        float time = altar.getClientBobTicks() + partialTick;
        float progress = altar.getRitualProgress(partialTick);
        float spinSpeed = altar.isRitualActive() ? (2.5f + progress * 10.0f) : 1.5f;
        return (time * spinSpeed) % 360.0f;
    }

    private static float computeScale(VoodooAltarBlockEntity altar, float partialTick) {
        float progress = altar.getRitualProgress(partialTick);
        return BASE_SCALE + (altar.isRitualActive() ? 0.10f * progress : 0.0f);
    }

    private static ItemStack createOrbitNeedleStack(BoundTarget target) {
        ItemStack stack = new ItemStack(ModItems.taglockNeedle());
        TaglockNeedleItem.setBoundTarget(stack, target);
        return stack;
    }

    private static float computeOrbitAngle(VoodooAltarBlockEntity altar, int index, int count, float partialTick) {
        float time = altar.getClientBobTicks() + partialTick;
        float speed = altar.isRitualActive() ? 0.14f : 0.05f;
        return time * speed + index * (Mth.TWO_PI / Math.max(1, count));
    }

    private static float computeOrbitRadius(VoodooAltarBlockEntity altar, float partialTick) {
        float progress = altar.getRitualProgress(partialTick);
        return ORBIT_RADIUS * (1.0f - progress * 0.35f);
    }

    private static float computeOrbitItemBob(VoodooAltarBlockEntity altar, int index, float partialTick) {
        float time = altar.getClientBobTicks() + partialTick;
        return Mth.sin(time * 0.10f + index * 1.57f) * 0.03f;
    }

    private static float computeOrbitSpinDegrees(VoodooAltarBlockEntity altar, int index, float partialTick) {
        float time = altar.getClientBobTicks() + partialTick;
        float speed = altar.isRitualActive() ? 5.0f : 2.0f;
        return (time * speed + index * 90.0f) % 360.0f;
    }

    private static float computeGhostPhase(int dx, int dy, int dz) {
        return dx * 0.45f + dz * 0.35f + dy * 0.60f;
    }

    private static float computeGhostBob(float time, float phase) {
        return Mth.sin(time * 0.08f + phase) * 0.04f;
    }

    private static float computeGhostScale(float time, float phase) {
        return 0.62f + 0.05f * Mth.sin(time * 0.12f + phase);
    }

    private static void rotateY(PoseStack poseStack, float degrees) {
        //? if >=26.3 {
        poseStack.rotateDegrees(Axis.YP, degrees);
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(degrees));
        *///?}
    }

    @Override
    public int getViewDistance() {
        return RENDER_VIEW_DISTANCE;
    }

    //? if >=1.21.11 {
    public static final class GhostBlockRenderEntry {
        public final ItemStackRenderState itemState = new ItemStackRenderState();
        public float x;
        public float y;
        public float z;
        public float scale;
    }

    public static class VoodooAltarRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState itemState = new ItemStackRenderState();
        public float yOffset = BASE_Y;
        public float rotationDegrees = 0.0f;
        public float scale = BASE_SCALE;

        public final ItemStackRenderState[] orbitStates = new ItemStackRenderState[MAX_ORBIT_SOULS];
        public final float[] orbitX = new float[MAX_ORBIT_SOULS];
        public final float[] orbitY = new float[MAX_ORBIT_SOULS];
        public final float[] orbitZ = new float[MAX_ORBIT_SOULS];
        public final float[] orbitSpin = new float[MAX_ORBIT_SOULS];
        public int orbitCount = 0;

        public final List<GhostBlockRenderEntry> ghostBlocks = new ArrayList<>();

        public VoodooAltarRenderState() {
            for (int i = 0; i < MAX_ORBIT_SOULS; i++) {
                this.orbitStates[i] = new ItemStackRenderState();
            }
        }
    }

    private final ItemModelResolver itemModelResolver;

    public VoodooAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public VoodooAltarRenderState createRenderState() {
        return new VoodooAltarRenderState();
    }

    @Override
    public void extractRenderState(
            VoodooAltarBlockEntity altar,
            VoodooAltarRenderState state,
            float partialTick,
            Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partialTick, cameraPos, breakProgress);
        int seed = (int) altar.getBlockPos().asLong();
        ItemStack pedestalItem = altar.getPedestalItem();

        if (!pedestalItem.isEmpty()) {
            this.itemModelResolver.updateForTopItem(
                    state.itemState,
                    pedestalItem,
                    ItemDisplayContext.GROUND,
                    altar.getLevel(),
                    null,
                    seed
            );
            state.yOffset = computeYOffset(altar, partialTick);
            state.rotationDegrees = computeRotationDegrees(altar, partialTick);
            state.scale = computeScale(altar, partialTick);
        } else {
            state.itemState.clear();
        }

        // Render orbiting blood needles/heads even when a Vessel Doll sits in the center!
        List<BoundTarget> souls = altar.getOfferedSouls();
        int count = Math.min(MAX_ORBIT_SOULS, souls.size());
        state.orbitCount = count;
        float baseY = computeYOffset(altar, partialTick);
        float radius = computeOrbitRadius(altar, partialTick) + (pedestalItem.isEmpty() ? 0.0f : 0.14f);

        for (int i = 0; i < MAX_ORBIT_SOULS; i++) {
            if (i < count) {
                ItemStack orbitStack = altar.getOfferedItem(i);
                if (orbitStack.isEmpty()) {
                    orbitStack = createOrbitNeedleStack(souls.get(i));
                }
                this.itemModelResolver.updateForTopItem(
                        state.orbitStates[i],
                        orbitStack,
                        ItemDisplayContext.GROUND,
                        altar.getLevel(),
                        null,
                        seed + i + 1
                );
                float angle = computeOrbitAngle(altar, i, count, partialTick);
                state.orbitX[i] = 0.5f + Mth.cos(angle) * radius;
                state.orbitY[i] = baseY + computeOrbitItemBob(altar, i, partialTick);
                state.orbitZ[i] = 0.5f + Mth.sin(angle) * radius;
                state.orbitSpin[i] = computeOrbitSpinDegrees(altar, i, partialTick);
            } else {
                state.orbitStates[i].clear();
            }
        }

        state.ghostBlocks.clear();
        int previewTier = altar.getPreviewCircleTier();
        if (previewTier > 0 && altar.getLevel() != null) {
            List<RitualCircleDetector.BlueprintBlock> missing = RitualCircleDetector.getMissingBlueprintBlocks(
                    altar.getLevel(),
                    altar.getBlockPos(),
                    previewTier
            );
            int limit = Math.min(MAX_GHOST_BLOCKS, missing.size());
            float time = altar.getClientBobTicks() + partialTick;
            for (int i = 0; i < limit; i++) {
                RitualCircleDetector.BlueprintBlock block = missing.get(i);
                Item displayItem = block.displayItem();
                if (displayItem == null) {
                    continue;
                }
                GhostBlockRenderEntry entry = new GhostBlockRenderEntry();
                this.itemModelResolver.updateForTopItem(
                        entry.itemState,
                        new ItemStack(displayItem),
                        ItemDisplayContext.NONE,
                        altar.getLevel(),
                        null,
                        seed + 1000 + i
                );
                float phase = computeGhostPhase(block.dx(), block.dy(), block.dz());
                boolean actionHint = displayItem == Items.FLINT_AND_STEEL || displayItem == Items.WATER_BUCKET;
                entry.x = block.dx() + 0.5f;
                entry.y = block.dy() + (actionHint ? 0.78f : 0.5f) + computeGhostBob(time, phase);
                entry.z = block.dz() + 0.5f;
                entry.scale = computeGhostScale(time, phase) * (actionHint ? 0.80f : 1.0f);
                state.ghostBlocks.add(entry);
            }
        }
    }

    @Override
    public void submit(
            VoodooAltarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState
    ) {
        if (!state.itemState.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5f, state.yOffset, 0.5f);
            rotateY(poseStack, state.rotationDegrees);
            poseStack.scale(state.scale, state.scale, state.scale);
            state.itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        for (int i = 0; i < state.orbitCount; i++) {
            ItemStackRenderState orbitState = state.orbitStates[i];
            if (orbitState.isEmpty()) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(state.orbitX[i], state.orbitY[i], state.orbitZ[i]);
            rotateY(poseStack, state.orbitSpin[i]);
            poseStack.scale(ORBIT_SCALE, ORBIT_SCALE, ORBIT_SCALE);
            orbitState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        for (GhostBlockRenderEntry ghost : state.ghostBlocks) {
            if (ghost.itemState.isEmpty()) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(ghost.x, ghost.y, ghost.z);
            poseStack.scale(ghost.scale, ghost.scale, ghost.scale);
            ghost.itemState.submit(poseStack, submitNodeCollector, FULL_BRIGHT_LIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
    //?} else {
    /*private final ItemRenderer itemRenderer;

    public VoodooAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(VoodooAltarBlockEntity altar) {
        return altar.getPreviewCircleTier() > 0;
    }

    @Override
    public void render(
            VoodooAltarBlockEntity altar,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        int seed = (int) altar.getBlockPos().asLong();
        ItemStack pedestalItem = altar.getPedestalItem();
        if (!pedestalItem.isEmpty()) {
            float yOffset = computeYOffset(altar, partialTick);
            float rotationDegrees = computeRotationDegrees(altar, partialTick);
            float scale = computeScale(altar, partialTick);

            poseStack.pushPose();
            poseStack.translate(0.5, yOffset, 0.5);
            rotateY(poseStack, rotationDegrees);
            poseStack.scale(scale, scale, scale);
            this.itemRenderer.renderStatic(
                    pedestalItem,
                    ItemDisplayContext.GROUND,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    altar.getLevel(),
                    seed
            );
            poseStack.popPose();
        }
        List<BoundTarget> souls = altar.getOfferedSouls();
        int count = Math.min(MAX_ORBIT_SOULS, souls.size());
        if (count > 0) {
            float baseY = computeYOffset(altar, partialTick);
            float radius = computeOrbitRadius(altar, partialTick) + (pedestalItem.isEmpty() ? 0.0f : 0.14f);
            for (int i = 0; i < count; i++) {
                ItemStack orbitStack = altar.getOfferedItem(i);
                if (orbitStack.isEmpty()) {
                    orbitStack = createOrbitNeedleStack(souls.get(i));
                }
                float angle = computeOrbitAngle(altar, i, count, partialTick);
                float x = 0.5f + Mth.cos(angle) * radius;
                float y = baseY + computeOrbitItemBob(altar, i, partialTick);
                float z = 0.5f + Mth.sin(angle) * radius;
                float spin = computeOrbitSpinDegrees(altar, i, partialTick);

                poseStack.pushPose();
                poseStack.translate(x, y, z);
                rotateY(poseStack, spin);
                poseStack.scale(ORBIT_SCALE, ORBIT_SCALE, ORBIT_SCALE);
                this.itemRenderer.renderStatic(
                        orbitStack,
                        ItemDisplayContext.GROUND,
                        packedLight,
                        OverlayTexture.NO_OVERLAY,
                        poseStack,
                        bufferSource,
                        altar.getLevel(),
                        seed + i + 1
                );
                poseStack.popPose();
            }
        }

        int previewTier = altar.getPreviewCircleTier();
        if (previewTier > 0 && altar.getLevel() != null) {
            List<RitualCircleDetector.BlueprintBlock> missing = RitualCircleDetector.getMissingBlueprintBlocks(
                    altar.getLevel(),
                    altar.getBlockPos(),
                    previewTier
            );
            int limit = Math.min(MAX_GHOST_BLOCKS, missing.size());
            float time = altar.getClientBobTicks() + partialTick;
            for (int i = 0; i < limit; i++) {
                RitualCircleDetector.BlueprintBlock block = missing.get(i);
                Item displayItem = block.displayItem();
                if (displayItem == null) {
                    continue;
                }
                float phase = computeGhostPhase(block.dx(), block.dy(), block.dz());
                boolean actionHint = displayItem == Items.FLINT_AND_STEEL || displayItem == Items.WATER_BUCKET;
                float gx = block.dx() + 0.5f;
                float gy = block.dy() + (actionHint ? 0.78f : 0.5f) + computeGhostBob(time, phase);
                float gz = block.dz() + 0.5f;
                float gScale = computeGhostScale(time, phase) * (actionHint ? 0.80f : 1.0f);

                poseStack.pushPose();
                poseStack.translate(gx, gy, gz);
                poseStack.scale(gScale, gScale, gScale);
                this.itemRenderer.renderStatic(
                        new ItemStack(displayItem),
                        ItemDisplayContext.NONE,
                        FULL_BRIGHT_LIGHT,
                        OverlayTexture.NO_OVERLAY,
                        poseStack,
                        bufferSource,
                        altar.getLevel(),
                        seed + 1000 + i
                );
                poseStack.popPose();
            }
        }
    }
    *///?}
}
