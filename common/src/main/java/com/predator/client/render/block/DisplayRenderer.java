package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.predator.common.gameplay.wright.display.DisplayBlock;
import com.predator.common.gameplay.wright.display.DisplayBlockEntity;
import com.predator.common.gameplay.wright.display.Skin;
import com.predator.common.gameplay.wright.display.SkinDisplayBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the items on a display piece (holder or relic) at their slots. The piece's baked model is authored facing
 * north; its blockstate turns it by FACING exactly like this does (north 0, east 90, south 180, west 270 clockwise), so
 * the items stay in their places on the model.
 */
public class DisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity> {

    @Override
    public void render(
        @NotNull DisplayBlockEntity entity,
        float partialTick,
        @NotNull PoseStack pose,
        @NotNull MultiBufferSource buffers,
        int light,
        int overlay
    ) {
        var state = entity.getBlockState();

        if (!(state.getBlock() instanceof DisplayBlock block)) {
            return;
        }

        var stacks = entity.shown();
        var slots = block.layout().slots();
        var renderer = Minecraft.getInstance().getItemRenderer();
        var facing = state.getValue(DisplayBlock.FACING);

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        // Blockstate "y": 90 turns the model clockwise seen from above; YP with a negative angle does the same.
        pose.mulPose(Axis.YP.rotationDegrees(-turn(facing)));

        if (block instanceof SkinDisplayBlock skinBlock) {
            drawSkin(skinBlock.skin(), pose, buffers, light, overlay);
        }

        for (int i = 0; i < Math.min(stacks.size(), slots.size()); i++) {
            var stack = stacks.get(i);

            if (stack.isEmpty()) {
                continue;
            }

            var slot = slots.get(i);
            pose.pushPose();
            pose.translate(slot.x() / 16.0D, slot.y() / 16.0D, slot.z() / 16.0D);
            pose.mulPose(Axis.YP.rotationDegrees(slot.yRot()));
            pose.mulPose(Axis.XP.rotationDegrees(slot.xRot()));
            pose.mulPose(Axis.ZP.rotationDegrees(slot.zRot()));
            pose.scale(slot.scale(), slot.scale(), slot.scale());
            if (WornHelmetRenderer.handles(stack)) {
                // Worn, its base on the stand's peg: peg top 15px, 5px below the slot point at 20px.
                pose.translate(0.0D, -5.0D / 16.0D, 0.0D);
                WornHelmetRenderer.render(stack, pose, buffers, light, entity.getLevel());
            } else {
                renderer.renderStatic(
                    stack,
                    ItemDisplayContext.FIXED,
                    light,
                    overlay,
                    pose,
                    buffers,
                    entity.getLevel(),
                    (int) entity.getBlockPos().asLong() + i
                );
            }
            pose.popPose();
        }

        pose.popPose();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Skins: the body skin stretched inside the frame, the head (and nose) at its top, all from the mob's own texture.
    // Model space: pixels from the centre of the origin block, facing north; the frame is at z 7..8, the wall at 8.
    // ---------------------------------------------------------------------------------------------------------------

    private static final float PELT_Z = 7.4F;

    /** Also used by {@link com.predator.client.render.item.SkinDisplayItemRenderer} so the item shows the same skin. */
    public static void drawSkin(Skin skin, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(skin.texture()));
        var last = pose.last();
        float x0 = -7.0F;
        float x1 = -8.0F + 16.0F * skin.width() - 1.0F;
        float y0 = 1.0F;
        float y1 = 16.0F * skin.height() - 1.0F;

        // The body skin.
        north(vc, last, skin, skin.body(), x0, y0, x1, y1, PELT_Z, light, overlay);

        var front = skin.headFront();

        if (front == null) {
            return;
        }

        // The head, centred at the top of the frame, sticking out from the skin.
        float cx = -8.0F + 8.0F * skin.width();
        float w = front[2] - front[0];
        float h = front[3] - front[1];
        float hx0 = cx - w / 2.0F;
        float hx1 = cx + w / 2.0F;
        float hy1 = y1;
        float hy0 = hy1 - h;
        float hz1 = PELT_Z;
        float hz0 = PELT_Z - skin.depth();
        box(vc, last, skin, front, skin.headSide(), skin.headTop(), hx0, hy0, hz0, hx1, hy1, hz1, light, overlay);

        var noseFront = skin.noseFront();

        if (noseFront != null && skin.noseDepth() > 0) {
            float nw = noseFront[2] - noseFront[0];
            float nh = noseFront[3] - noseFront[1];
            box(
                vc,
                last,
                skin,
                noseFront,
                skin.noseSide(),
                skin.noseTop(),
                cx - nw / 2.0F,
                hy0,
                hz0 - skin.noseDepth(),
                cx + nw / 2.0F,
                hy0 + nh,
                hz0,
                light,
                overlay
            );
        }
    }

    /** A box with the given front, side and top regions (bottom reuses top, back is hidden against the skin). */
    private static void box(
        VertexConsumer vc,
        PoseStack.Pose last,
        Skin skin,
        int[] front,
        int[] side,
        int[] top,
        float x0,
        float y0,
        float z0,
        float x1,
        float y1,
        float z1,
        int light,
        int overlay
    ) {
        north(vc, last, skin, front, x0, y0, x1, y1, z0, light, overlay);

        if (side != null) {
            // East (+x) and west (-x) sides.
            quad(vc, last, skin, side, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1, 0, 0, light, overlay);
            quad(vc, last, skin, side, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1, 0, 0, light, overlay);
        }

        if (top != null) {
            quad(vc, last, skin, top, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, light, overlay);
            quad(vc, last, skin, top, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, light, overlay);
        }
    }

    /** A north-facing rectangle at z; the region's left edge goes on +x, as vanilla maps a model's north face. */
    private static void north(
        VertexConsumer vc,
        PoseStack.Pose last,
        Skin skin,
        int[] region,
        float x0,
        float y0,
        float x1,
        float y1,
        float z,
        int light,
        int overlay
    ) {
        quad(vc, last, skin, region, x1, y1, z, x0, y1, z, x0, y0, z, x1, y0, z, 0, 0, -1, light, overlay);
    }

    /** Four corners in model pixels, mapped to the region's (u0,v0), (u1,v0), (u1,v1), (u0,v1). */
    private static void quad(
        VertexConsumer vc,
        PoseStack.Pose last,
        Skin skin,
        int[] r,
        float ax,
        float ay,
        float az,
        float bx,
        float by,
        float bz,
        float cx,
        float cy,
        float cz,
        float dx,
        float dy,
        float dz,
        float nx,
        float ny,
        float nz,
        int light,
        int overlay
    ) {
        float u0 = r[0] / (float) skin.texWidth();
        float v0 = r[1] / (float) skin.texHeight();
        float u1 = r[2] / (float) skin.texWidth();
        float v1 = r[3] / (float) skin.texHeight();
        vertex(vc, last, ax, ay, az, u0, v0, nx, ny, nz, light, overlay);
        vertex(vc, last, bx, by, bz, u1, v0, nx, ny, nz, light, overlay);
        vertex(vc, last, cx, cy, cz, u1, v1, nx, ny, nz, light, overlay);
        vertex(vc, last, dx, dy, dz, u0, v1, nx, ny, nz, light, overlay);
    }

    private static void vertex(
        VertexConsumer vc,
        PoseStack.Pose last,
        float x,
        float y,
        float z,
        float u,
        float v,
        float nx,
        float ny,
        float nz,
        int light,
        int overlay
    ) {
        vc.addVertex(last, x / 16.0F, y / 16.0F, z / 16.0F)
            .setColor(0xFFFFFFFF)
            .setUv(u, v)
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(last, nx, ny, nz);
    }

    private static float turn(Direction facing) {
        return switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull DisplayBlockEntity entity) {
        // Two-block pieces draw beyond the origin block.
        return true;
    }

    public AABB getRenderBoundingBox(DisplayBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(2.0D);
    }
}
