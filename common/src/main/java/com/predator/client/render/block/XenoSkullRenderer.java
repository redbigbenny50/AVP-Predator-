package com.predator.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.gameplay.wright.skull.XenoSkullBlock;
import com.predator.common.gameplay.wright.skull.XenoSkullBlockEntity;
import com.predator.common.gameplay.wright.skull.XenoSkullCaste;
import com.predator.common.gameplay.wright.skull.XenoWallSkullBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import org.jetbrains.annotations.NotNull;

/**
 * Draws a placed xeno skull from its caste's head model.
 * <p>
 * BLib's block model renderer (verified in its bytecode) translates to the block's bottom centre, then turns the model
 * by {@code HorizontalDirectionalBlock.FACING} when the state has it (SOUTH 180, WEST 90, NORTH 0, EAST 270), else not
 * at all. The skull models face NORTH (-Z), so:
 * <ul>
 * <li>Wall skull: BLib does the turn from FACING; this only slides the skull back onto its wall and lifts it to the
 * middle of the block, both in world space before BLib's own transforms.</li>
 * <li>Floor skull: there is no FACING, so the 16-step ROTATION is applied here about the block centre, the same angle
 * sense vanilla heads use (step 0 faces SOUTH).</li>
 * </ul>
 */
public class XenoSkullRenderer extends AzBlockEntityRenderer<XenoSkullBlockEntity> {

    public XenoSkullRenderer() {
        super(
            AzBlockEntityRendererConfig.<XenoSkullBlockEntity>builder(
                entity -> geo(entity.caste()),
                entity -> texture(entity.caste())
            ).build()
        );
    }

    public static ResourceLocation geo(XenoSkullCaste caste) {
        return PredatorResources.blockGeoModelLocation((caste == null ? XenoSkullCaste.DRONE : caste).modelPath());
    }

    public static ResourceLocation texture(XenoSkullCaste caste) {
        return PredatorResources.blockTextureLocation((caste == null ? XenoSkullCaste.DRONE : caste).modelPath());
    }

    @Override
    public void render(
        @NotNull XenoSkullBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        var caste = entity.caste();

        if (caste == null) {
            return;
        }

        var state = entity.getBlockState();
        poseStack.pushPose();

        if (state.getBlock() instanceof XenoWallSkullBlock && state.hasProperty(XenoWallSkullBlock.FACING)) {
            var facing = state.getValue(XenoWallSkullBlock.FACING);
            // The back of the skull to the wall: the wall is on the side opposite FACING, half a block from the centre.
            var slide = 0.5D - caste.back() / 16.0D;
            // Hung at mid-height, or from the top of the block for a skull taller than one.
            // Nov 29 - plus the model's own lift (a boss head reaching below its base).
            var lift = Math.max(0.0D, (16.0D - caste.height()) / 32.0D) + caste.lift() / 16.0D;
            poseStack.translate(-facing.getStepX() * slide, lift, -facing.getStepZ() * slide);
        } else if (state.getBlock() instanceof XenoSkullBlock && state.hasProperty(XenoSkullBlock.ROTATION)) {
            var yaw = RotationSegment.convertToDegrees(state.getValue(XenoSkullBlock.ROTATION));
            poseStack.translate(0.5D, 0.0D, 0.5D);
            // The model looks NORTH; a vanilla head at this step looks along yaw (0 = SOUTH): turn by 180 - yaw.
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.translate(-0.5D, 0.0D, -0.5D);
            // Nov 29 - a boss head reaching below its base is raised to sit on the block.
            poseStack.translate(0.0D, caste.lift() / 16.0D, 0.0D);
        }

        scaleAboutBase(poseStack, caste);
        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }

    /**
     * Nov 8 - a caste's own size (the queen 90%, the empress 115%), about the model's base centre: BLib's block
     * renderer draws the model from the block's bottom centre, so scaling about that point keeps the skull seated.
     */
    public static void scaleAboutBase(PoseStack poseStack, XenoSkullCaste caste) {
        if (caste == null) {
            return;
        }

        var scale = caste.scale();

        if (scale != 1.0F) {
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull XenoSkullBlockEntity entity) {
        // Queen and empress skulls are several blocks across; keep them drawn while their own block is off screen.
        return true;
    }
}
