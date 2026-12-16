package com.voodoocraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voodoocraft.block.VoodooAltarBlockEntity;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the offering levitating above the Voodoo Altar, bobbing and rotating smoothly
 * and rising upward as a ritual progresses.
 */
public class VoodooAltarRenderer implements
//? if >=1.21.11 {
        BlockEntityRenderer<VoodooAltarBlockEntity, VoodooAltarRenderer.VoodooAltarRenderState> {
//?} else {
/*        BlockEntityRenderer<VoodooAltarBlockEntity> {
*///?}

    private static final float BASE_Y = 1.05f;
    private static final float RITUAL_RISE_Y = 0.40f;
    private static final float BASE_SCALE = 0.65f;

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

    private static void rotateY(PoseStack poseStack, float degrees) {
        //? if >=26.3 {
        poseStack.rotateDegrees(Axis.YP, degrees);
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(degrees));
        *///?}
    }

    //? if >=1.21.11 {
    public static class VoodooAltarRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState itemState = new ItemStackRenderState();
        public float yOffset = BASE_Y;
        public float rotationDegrees = 0.0f;
        public float scale = BASE_SCALE;
    }

    private final ItemModelResolver itemModelResolver;

    public VoodooAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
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
        ItemStack pedestalItem = altar.getPedestalItem();
        if (pedestalItem.isEmpty()) {
            state.itemState.clear();
            return;
        }

        int seed = (int) altar.getBlockPos().asLong();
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
    }

    @Override
    public void submit(
            VoodooAltarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState
    ) {
        if (state.itemState.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5f, state.yOffset, 0.5f);
        rotateY(poseStack, state.rotationDegrees);
        poseStack.scale(state.scale, state.scale, state.scale);
        state.itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
    //?} else {
    /*private final ItemRenderer itemRenderer;

    public VoodooAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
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
        ItemStack pedestalItem = altar.getPedestalItem();
        if (pedestalItem.isEmpty()) {
            return;
        }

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
                (int) altar.getBlockPos().asLong()
        );
        poseStack.popPose();
    }
    *///?}
}
