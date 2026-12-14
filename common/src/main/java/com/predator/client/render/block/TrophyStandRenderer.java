package com.predator.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.common.gameplay.wright.skull.TrophyStandBlock;
import com.predator.common.gameplay.wright.skull.TrophyStandBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the skull mounted on a stand (the stand itself is a baked block model). The skull sits on the stand's top and
 * looks along the stand's FACING, which BLib's block renderer applies itself.
 */
public class TrophyStandRenderer extends AzBlockEntityRenderer<TrophyStandBlockEntity> {

    public TrophyStandRenderer() {
        super(
            AzBlockEntityRendererConfig.<TrophyStandBlockEntity>builder(
                entity -> XenoSkullRenderer.geo(entity.caste()),
                entity -> XenoSkullRenderer.texture(entity.caste())
            ).build()
        );
    }

    @Override
    public void render(
        @NotNull TrophyStandBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        if (!entity.hasSkull() || !(entity.getBlockState().getBlock() instanceof TrophyStandBlock stand)) {
            return;
        }

        poseStack.pushPose();
        var caste = entity.caste();
        // Plus the model's own lift, so nothing below a trophy's base sinks into the stand.
        poseStack.translate(0.0D, (stand.size().seat() + (caste == null ? 0.0F : caste.lift())) / 16.0D, 0.0D);
        XenoSkullRenderer.scaleAboutBase(poseStack, entity.caste());
        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull TrophyStandBlockEntity entity) {
        // A large skull reaches well outside its block; keep it drawn while the block itself is just off screen.
        return true;
    }

    /**
     * NeoForge's culling box (an interface default there, a plain method on Fabric): an empress skull on a stand
     * reaches about 7 blocks out and up.
     */
    public net.minecraft.world.phys.AABB getRenderBoundingBox(TrophyStandBlockEntity entity) {
        return new net.minecraft.world.phys.AABB(entity.getBlockPos()).inflate(7.0D, 0.0D, 7.0D).expandTowards(0.0D, 8.0D, 0.0D);
    }
}
