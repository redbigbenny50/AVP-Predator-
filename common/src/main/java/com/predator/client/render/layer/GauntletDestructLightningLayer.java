package com.predator.client.render.layer;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzRenderLayer;
import com.predator.PredatorResources;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * The charged-creeper lightning over an armed gauntlet, growing from 1x at arming to {@link #MAX_SCALE} at zero, about
 * the gauntlet's centre. Re-renders the gauntlet geo with {@code energySwirl}, so it shows everywhere the stack is
 * drawn.
 * <p>
 * Hand contexts re-render as {@code NONE}: in a hand pass BLib draws the skin arm, whose own buffer request ends the
 * swirl batch ("Not building!"). The context's render type and transform are restored afterwards; it outlives the
 * frame.
 */
public class GauntletDestructLightningLayer implements AzRenderLayer<UUID, ItemStack> {

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/entity/gauntlet_destruct_lightning.png");

    public static float MAX_SCALE = 3.0F;

    /** The bone the gauntlet hangs from; its pivot (plus its animated position) is the point the aura grows about. */
    private static final String ROOT_BONE = "root";

    @Override
    public void preRender(AzRendererPipelineContext<UUID, ItemStack> context) {}

    @Override
    public void render(AzRendererPipelineContext<UUID, ItemStack> context) {
        var stack = context.animatable();

        if (!GauntletSelfDestruct.isArmed(stack)) {
            return;
        }

        var level = Minecraft.getInstance().level;
        var now = level == null ? 0L : level.getGameTime();
        var progress = 0.0F;

        if (GauntletSelfDestruct.isCounting(stack)) {
            progress = 1.0F - GauntletSelfDestruct.remainingTicks(stack, now) / (float) GauntletSelfDestruct.COUNTDOWN_TICKS;
        }

        var scale = Mth.lerp(progress, 1.0F, MAX_SCALE);
        var ticks = now + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        var type = RenderType.energySwirl(TEXTURE, ticks * 0.01F % 1.0F, ticks * 0.01F % 1.0F);
        var previousType = context.renderType();
        var previousConsumer = context.vertexConsumer();
        var poseStack = context.poseStack();
        var itemContext = (AzItemRendererPipelineContext) context;
        var previousTransform = itemContext.getTransformType();

        // Scale about the gauntlet (root bone pivot plus animated position), not the unit cube: BLib's (0.5, 0, 0.5)
        // offset is already on the stack, so scaling about the cube centre slid the copy sideways.
        var centre = rootCentre(context);

        poseStack.pushPose();
        poseStack.translate(centre[0], centre[1], centre[2]);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-centre[0], -centre[1], -centre[2]);

        // NONE only for hand contexts. NONE is animated, while GUI, GROUND and FIXED are at rest, so using it there
        // drew the lightning beside the gauntlet instead of on it.
        itemContext.setTransformType(isHand(previousTransform) ? ItemDisplayContext.NONE : previousTransform);
        context.setRenderType(type);
        context.setVertexConsumer(context.multiBufferSource().getBuffer(type));
        context.rendererPipeline().reRender(context);

        itemContext.setTransformType(previousTransform);
        context.setRenderType(previousType);
        context.setVertexConsumer(previousConsumer);
        poseStack.popPose();
    }

    /**
     * {@return the root bone's centre in the layer's frame, blocks} Same sign rules as BLib's RenderUtil bone
     * translate.
     */
    private static float[] rootCentre(AzRendererPipelineContext<UUID, ItemStack> context) {
        var model = context.bakedModel();
        var root = model == null ? null : model.getBoneOrNull(ROOT_BONE);

        if (root == null) {
            return new float[] { 0.0F, 0.5F, 0.0F };
        }

        return new float[] {
            (root.getPivotX() - root.getPosX()) / 16.0F,
            (root.getPivotY() + root.getPosY()) / 16.0F,
            (root.getPivotZ() + root.getPosZ()) / 16.0F
        };
    }

    private static boolean isHand(ItemDisplayContext context) {
        return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
            || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
            || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, ItemStack> context, com.blib.api.client.model.v1.AzBone bone) {}
}
