package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.predator.common.gameplay.wright.piece.StonePieceProps;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import com.predator.common.gameplay.wright.piece.WrightShelfBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws a shelf's display spots: the item a player put there, or - while the spot is empty - its default group (pots,
 * codices, idols), drawn from the same stone atlas and the same boxes as its Blockbench model.
 * <p>
 * Model space is the piece's own: pixels with the origin block at 0..16, facing north. It is turned exactly as the
 * blockstate turns the baked shelf (north 0, east 90, south 180, west 270, clockwise from above). Shelves never mirror
 * (their spec has no flip), so the MIRRORED property is ignored here: a mirror scale would turn every prop face inside
 * out under the culling render type. Each spot is lit by the block it actually stands in, so the top of a 2-tall shelf
 * is not lit like its bottom.
 */
public class WrightShelfRenderer implements BlockEntityRenderer<WrightShelfBlockEntity> {

    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("avp_predator", "textures/block/wright/stone.png");

    private static final float ATLAS_SIZE = 256.0F;

    /** Each piece's prop data, looked up once by id. */
    private static final Map<String, float[][][]> PROPS = new HashMap<>();

    @Override
    public void render(
        @NotNull WrightShelfBlockEntity entity,
        float partialTick,
        @NotNull PoseStack pose,
        @NotNull MultiBufferSource buffers,
        int light,
        int overlay
    ) {
        var state = entity.getBlockState();

        if (!(state.getBlock() instanceof WrightPieceBlock block) || entity.getLevel() == null) {
            return;
        }

        var spec = block.spec();
        var slots = spec.slots();
        var props = PROPS.computeIfAbsent(spec.id(), StonePieceProps::of);
        var facing = state.getValue(WrightPieceBlock.FACING);
        var level = entity.getLevel();
        var origin = entity.getBlockPos();
        var items = Minecraft.getInstance().getItemRenderer();
        VertexConsumer vc = null;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(-turn(facing)));

        pose.translate(-0.5D, 0.0D, -0.5D);

        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];

            if (slot.length < 4) {
                continue;
            }

            var spotLight = LevelRenderer.getLightColor(level, spotPos(origin, facing, slot));
            var stack = entity.get(i);

            if (stack.isEmpty()) {
                if (i < props.length) {
                    if (vc == null) {
                        vc = buffers.getBuffer(RenderType.entityCutout(ATLAS));
                    }

                    for (var box : props[i]) {
                        drawBox(vc, pose.last(), box, spotLight, overlay);
                    }
                }

                continue;
            }

            var scale = (float) slot[3];

            if (WornHelmetRenderer.handles(stack)) {
                // Nov 8 - a helmet shows worn, its base on the shelf surface, at the spot's scale.
                pose.pushPose();
                pose.translate(slot[0] / 16.0D, slot[1] / 16.0D, slot[2] / 16.0D);
                pose.scale(scale, scale, scale);
                WornHelmetRenderer.render(stack, pose, buffers, spotLight, level);
                pose.popPose();
                vc = null;
                continue;
            }
            // FIXED-context items are centred on the pose: flat items are 1 block across at scale 1, block items half.
            var halfHeight = stack.getItem() instanceof BlockItem ? scale * 0.25F : scale * 0.5F;

            pose.pushPose();
            pose.translate(slot[0] / 16.0D, slot[1] / 16.0D + halfHeight, slot[2] / 16.0D);

            pose.scale(scale, scale, scale);
            items.renderStatic(stack, ItemDisplayContext.FIXED, spotLight, overlay, pose, buffers, level, (int) origin.asLong() + i);
            pose.popPose();

            // renderStatic may have switched buffers; ask again before drawing more props.
            vc = null;
        }

        pose.popPose();
    }

    /** The world block a spot stands in (for its light). */
    private static BlockPos spotPos(BlockPos origin, Direction facing, double[] slot) {
        var x = (slot[0] - 8.0) / 16.0;
        var z = (slot[2] - 8.0) / 16.0;

        double wx, wz;

        switch (facing) {
            case EAST -> {
                wx = -z;
                wz = x;
            }
            case SOUTH -> {
                wx = -x;
                wz = -z;
            }
            case WEST -> {
                wx = z;
                wz = -x;
            }
            default -> {
                wx = x;
                wz = z;
            }
        }

        // A hair above the spot's floor, so an item standing exactly on a block line counts as in the upper block.
        return BlockPos.containing(origin.getX() + 0.5 + wx, origin.getY() + slot[1] / 16.0 + 0.01, origin.getZ() + 0.5 + wz);
    }

    /** One prop box: {x0,y0,z0,x1,y1,z1} then u0,v0,u1,v1 for north, south, east, west, up, down (NaN = skip). */
    private static void drawBox(VertexConsumer vc, PoseStack.Pose last, float[] b, int light, int overlay) {
        if (b.length < 30) {
            return;
        }

        float x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        // The corners of each face in vanilla's UV order: (u0,v0), (u1,v0), (u1,v1), (u0,v1).
        face(vc, last, b, 6, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 0, 0, -1, light, overlay); // north
        face(vc, last, b, 10, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0, 0, 1, light, overlay); // south
        face(vc, last, b, 14, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1, 0, 0, light, overlay); // east
        face(vc, last, b, 18, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1, 0, 0, light, overlay); // west
        face(vc, last, b, 22, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, light, overlay); // up
        face(vc, last, b, 26, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, light, overlay); // down
    }

    private static void face(
        VertexConsumer vc,
        PoseStack.Pose last,
        float[] b,
        int uv,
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
        if (Float.isNaN(b[uv])) {
            return;
        }

        float u0 = b[uv] / ATLAS_SIZE;
        float v0 = b[uv + 1] / ATLAS_SIZE;
        float u1 = b[uv + 2] / ATLAS_SIZE;
        float v1 = b[uv + 3] / ATLAS_SIZE;
        // Nov 8 - WOUND a, d, c, b: the corners above arrive clockwise seen from outside, which under this CULLING
        // render type drew every prop inside out - each face hidden from the outside, its back showing from the inside
        // (props missing sides, pots as two flat panels, bottoms z-fighting with the shelf board). Reversing the order
        // makes each face wind counter-clockwise from outside, as vanilla's FaceInfo does; each corner keeps its own
        // UV,
        // so the texture lands exactly where it did.
        vertex(vc, last, ax, ay, az, u0, v0, nx, ny, nz, light, overlay);
        vertex(vc, last, dx, dy, dz, u0, v1, nx, ny, nz, light, overlay);
        vertex(vc, last, cx, cy, cz, u1, v1, nx, ny, nz, light, overlay);
        vertex(vc, last, bx, by, bz, u1, v0, nx, ny, nz, light, overlay);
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
    public boolean shouldRenderOffScreen(@NotNull WrightShelfBlockEntity entity) {
        // 2-tall and 2-wide shelves draw beyond the origin block.
        return true;
    }

    /** NeoForge's culling box (an interface default there; a plain method on Fabric). */
    public AABB getRenderBoundingBox(WrightShelfBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(2.0D);
    }
}
