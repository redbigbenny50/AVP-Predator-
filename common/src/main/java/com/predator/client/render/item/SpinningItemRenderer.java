package com.predator.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.common.gameplay.entity.projectile.ShurikenProjectile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;

public class SpinningItemRenderer<T extends Entity & ItemSupplier> extends EntityRenderer<T> {

    /**
     * Degrees of tilt on a lodged blade so it is never edge-on to the camera. Not final so it can be hot-swapped: javac
     * inlines static final primitives.
     */
    private static float LODGE_CANT = 30.0F;

    private final ItemRenderer itemRenderer;

    private final float scale;

    /**
     * True: the disc lies flat and spins like a frisbee (plasma shuriken, smart disc, net). False: it stands upright
     * and spins like a wheel (ordinary shuriken). Only affects a blade in flight; a lodged one stands perpendicular to
     * the surface either way.
     */
    private final boolean spinsFlat;

    private final boolean fullBright;

    public SpinningItemRenderer(EntityRendererProvider.Context context, float scale, boolean fullBright) {
        this(context, scale, fullBright, true);
    }

    public SpinningItemRenderer(EntityRendererProvider.Context context, float scale, boolean fullBright, boolean spinsFlat) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.scale = scale;
        this.fullBright = fullBright;
        this.spinsFlat = spinsFlat;
    }

    /** Flat by default; the ordinary shuriken uses {@link #vertical} at registration. */
    public SpinningItemRenderer(EntityRendererProvider.Context context) {
        this(context, 1.0F, false, true);
    }

    /** Upright, spinning like a wheel. The bound must match the class's own T (Entity and ItemSupplier). */
    public static <E extends net.minecraft.world.entity.Entity & net.minecraft.world.entity.projectile.ItemSupplier> SpinningItemRenderer<E> vertical(
        EntityRendererProvider.Context context
    ) {
        return new SpinningItemRenderer<>(context, 1.0F, false, false);
    }

    @Override
    protected int getBlockLightLevel(@NotNull T entity, @NotNull BlockPos pos) {
        return this.fullBright ? 15 : super.getBlockLightLevel(entity, pos);
    }

    @Override
    public void render(
        T entity,
        float entityYaw,
        float partialTicks,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffer,
        int packedLight
    ) {
        if (entity.tickCount >= 2 || this.entityRenderDispatcher.camera.getEntity().distanceToSqr(entity) > 12.25) {
            poseStack.pushPose();
            poseStack.scale(this.scale, this.scale, this.scale);

            // A lodged shuriken stops spinning (the spin follows tickCount), frozen at its stuck angle. The lodged flag
            // is
            // synced, since the lodge happens on the server.
            var lodged = entity instanceof ShurikenProjectile shuriken && shuriken.isLodged();

            // The base XP(90) is applied per branch: lodged blades and flat spinners need it, vertical flyers must not
            // have it.
            if (lodged) {
                poseStack.mulPose(Axis.XP.rotationDegrees(90));

                // A lodged blade stands perpendicular to the surface, edge buried: YP turns it to the throw direction
                // (ZP cannot,
                // the normal is already Z). The cant goes before the yaw so every heading gets the same tilt.
                poseStack.mulPose(Axis.ZP.rotationDegrees(LODGE_CANT));

                poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));

                // Sink the blade visually here rather than moving the entity: an origin inside the block samples light
                // 0 and renders
                // black. Sunk along local Z (the travel axis after the YP), not Y.
                poseStack.translate(0.0F, 0.0F, ShurikenProjectile.LODGE_VISUAL_DEPTH);
            } else {
                if (this.spinsFlat) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(90));
                }

                // 30 degrees a tick (600 a second): a smooth, quick spin. It was fed to rotation() as radians, 15 of
                // them a tick, which jumped so far each frame that it flickered instead of turning.
                float rotation = (entity.tickCount + partialTicks) * 30.0F;

                poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
            }
            this.itemRenderer.renderStatic(
                entity.getItem(),
                ItemDisplayContext.GROUND,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
            );
            poseStack.popPose();
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        }
    }

    public @NotNull ResourceLocation getTextureLocation(@NotNull Entity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
