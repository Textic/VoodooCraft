package com.voodoocraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voodoocraft.block.WardTableBlockEntity;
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
 * Renders up to 6 stored Voodoo Wards in a neat 3x2 protective grid hovering
 * gently above the Voodoo Ward Table.
 */
public class WardTableRenderer implements
//? if >=1.21.11 {
        BlockEntityRenderer<WardTableBlockEntity, WardTableRenderer.WardTableRenderState> {
//?} else {
/*        BlockEntityRenderer<WardTableBlockEntity> {
*///?}

    private static final float BASE_Y = 0.95f;
    private static final float BOB_AMPLITUDE = 0.030f;
    private static final float BOB_SPEED = 0.09f;
    private static final float SPIN_SPEED = 1.35f;
    private static final float WARD_SCALE = 0.34f;

    // Aligned directly over Mesa F's 6 raised 3D glowing turquoise spirit-ring sockets (3x2)
    private static final float[] SLOT_X = {0.225f, 0.50f, 0.775f, 0.225f, 0.50f, 0.775f};
    private static final float[] SLOT_Z = {0.2375f, 0.2375f, 0.2375f, 0.7625f, 0.7625f, 0.7625f};

    private static float computeSlotYOffset(WardTableBlockEntity table, int slot, float partialTick) {
        float time = table.getClientBobTicks() + partialTick;
        float bob = Mth.sin(time * BOB_SPEED + slot * 1.05f) * BOB_AMPLITUDE;
        return BASE_Y + bob;
    }

    private static float computeSlotRotation(WardTableBlockEntity table, int slot, float partialTick) {
        float time = table.getClientBobTicks() + partialTick;
        return (time * SPIN_SPEED + slot * 60.0f) % 360.0f;
    }

    private static void rotateY(PoseStack poseStack, float degrees) {
        //? if >=26.3 {
        poseStack.rotateDegrees(Axis.YP, degrees);
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(degrees));
        *///?}
    }

    //? if >=1.21.11 {
    public static class WardTableRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState[] itemStates = new ItemStackRenderState[WardTableBlockEntity.MAX_WARDS];
        public final float[] yOffsets = new float[WardTableBlockEntity.MAX_WARDS];
        public final float[] rotations = new float[WardTableBlockEntity.MAX_WARDS];

        public WardTableRenderState() {
            for (int i = 0; i < WardTableBlockEntity.MAX_WARDS; i++) {
                this.itemStates[i] = new ItemStackRenderState();
                this.yOffsets[i] = BASE_Y;
            }
        }
    }

    private final ItemModelResolver itemModelResolver;

    public WardTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public WardTableRenderState createRenderState() {
        return new WardTableRenderState();
    }

    @Override
    public void extractRenderState(
            WardTableBlockEntity table,
            WardTableRenderState state,
            float partialTick,
            Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, cameraPos, breakProgress);
        int baseSeed = (int) table.getBlockPos().asLong();
        for (int i = 0; i < WardTableBlockEntity.MAX_WARDS; i++) {
            ItemStack ward = table.getWard(i);
            if (ward.isEmpty()) {
                state.itemStates[i].clear();
                continue;
            }
            this.itemModelResolver.updateForTopItem(
                    state.itemStates[i],
                    ward,
                    ItemDisplayContext.GROUND,
                    table.getLevel(),
                    null,
                    baseSeed + i
            );
            state.yOffsets[i] = computeSlotYOffset(table, i, partialTick);
            state.rotations[i] = computeSlotRotation(table, i, partialTick);
        }
    }

    @Override
    public void submit(
            WardTableRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState
    ) {
        for (int i = 0; i < WardTableBlockEntity.MAX_WARDS; i++) {
            ItemStackRenderState itemState = state.itemStates[i];
            if (itemState.isEmpty()) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(SLOT_X[i], state.yOffsets[i], SLOT_Z[i]);
            rotateY(poseStack, state.rotations[i]);
            poseStack.scale(WARD_SCALE, WARD_SCALE, WARD_SCALE);
            itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
    //?} else {
    /*private final ItemRenderer itemRenderer;

    public WardTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(
            WardTableBlockEntity table,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        int baseSeed = (int) table.getBlockPos().asLong();
        for (int i = 0; i < WardTableBlockEntity.MAX_WARDS; i++) {
            ItemStack ward = table.getWard(i);
            if (ward.isEmpty()) {
                continue;
            }
            float yOffset = computeSlotYOffset(table, i, partialTick);
            float rotationDegrees = computeSlotRotation(table, i, partialTick);

            poseStack.pushPose();
            poseStack.translate(SLOT_X[i], yOffset, SLOT_Z[i]);
            rotateY(poseStack, rotationDegrees);
            poseStack.scale(WARD_SCALE, WARD_SCALE, WARD_SCALE);
            this.itemRenderer.renderStatic(
                    ward,
                    ItemDisplayContext.GROUND,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    table.getLevel(),
                    baseSeed + i
            );
            poseStack.popPose();
        }
    }
    *///?}
}
