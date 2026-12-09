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
 * Draws a shelf's display spots: the item a player put there, or, while empty, its default group (pots, codices, idols)
 * from the same stone atlas and boxes as its Blockbench model. Model space is pixels, facing north, turned as the
 * blockstate turns the baked shelf. MIRRORED is ignored: a mirror scale would turn faces inside out under the culling
 * render type. Each spot is lit by the block it stands in.
 */
public class WrightShelfRenderer implements BlockEntityRenderer<WrightShelfBlockEntity> {

    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("avp_predator", "textures/block/wright/stone.png");

    private static final float ATLAS_SIZE = 256.0F;

    /** Items on shelves past this (squared, blocks) are not drawn. */
    private static final double ITEM_DISTANCE_SQR = 32.0D * 32.0D;

    /** A shelf reaches at most 2 blocks past its origin block; no part of it is further than this from its centre. */
    private static final double BEHIND_REACH = 4.5D;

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

        // Shelves render even off screen (they reach past their block) and Fabric does no view check, so skip a shelf
        // wholly behind the camera, and skip items (not default groups) past 32 blocks.
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var eye = camera.getPosition();
        var look = camera.getLookVector();
        var dx = entity.getBlockPos().getX() + 0.5D - eye.x;
        var dy = entity.getBlockPos().getY() + 0.5D - eye.y;
        var dz = entity.getBlockPos().getZ() + 0.5D - eye.z;

        if (dx * look.x() + dy * look.y() + dz * look.z() < -BEHIND_REACH) {
            return;
        }

        var itemsShown = dx * dx + dy * dy + dz * dz <= ITEM_DISTANCE_SQR;

        var spec = block.spec();
        var slots = spec.slots();
        var props = PROPS.computeIfAbsent(spec.id(), StonePieceProps::of);
        // A shelf with its default groups baked into the model (DECORATED) draws none here.
        var baked = state.hasProperty(WrightPieceBlock.DECORATED) && state.getValue(WrightPieceBlock.DECORATED);
        var rooms = ROOMS.computeIfAbsent(spec.id(), id -> rooms(slots, spec.wall()));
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

            if (!stack.isEmpty() && !itemsShown) {
                continue;
            }

            if (stack.isEmpty()) {
                if (!baked && i < props.length) {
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
            var helmet = WornHelmetRenderer.handles(stack);

            if (!helmet) {
                var room = rooms[i];
                scale = fit(
                    scale,
                    width(slots, props, baked, entity, i),
                    room[1],
                    room[2],
                    items.getModel(stack, level, null, 0).isGui3d()
                );
            }

            if (helmet) {
                // A helmet shows worn, its base on the shelf surface, at the spot's scale.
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

    /** Per piece: each spot's room as {width, height, depth} in pixels (MAX_VALUE = open). */
    private static final Map<String, float[][]> ROOMS = new HashMap<>();

    /** Half a pixel of air between neighbours. */
    private static final float GAP = 0.5F;

    /**
     * Each spot's room, worked out from the spots around it (they sit only 3 to 5 px apart): width live from what the
     * neighbours show ({@link #width}), height up to the next board's spots, and on a wall piece depth twice the way to
     * the wall. Items only ever shrink to fit.
     */
    private static float[][] rooms(double[][] slots, boolean wall) {
        var rooms = new float[slots.length][];

        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            float width = Float.MAX_VALUE, height = Float.MAX_VALUE, depth = Float.MAX_VALUE;

            if (slot.length >= 3) {
                for (int j = 0; j < slots.length; j++) {
                    var other = slots[j];

                    if (j == i || other.length < 3) {
                        continue;
                    }

                    var dy = other[1] - slot[1];

                    if (Math.abs(dy) < 1.0) {
                        continue;
                    } else if (dy >= 1.0 && Math.abs(other[0] - slot[0]) < 8.0) {
                        height = (float) Math.min(height, dy - GAP);
                    }
                }

                if (wall) {
                    depth = (float) ((16.0 - slot[2]) * 2 - GAP);
                }
            }

            rooms[i] = new float[] { width, height, depth };
        }

        return rooms;
    }

    /**
     * How wide an item in spot {@code i} may be, in pixels: on each side, the way to the nearest neighbour on the same
     * board, less what that neighbour shows - half the way if it holds an item too (they share the gap), its default
     * group's half-width if it is empty, nothing if it shows nothing.
     */
    private static float width(double[][] slots, float[][][] props, boolean baked, WrightShelfBlockEntity shelf, int i) {
        var slot = slots[i];
        var side = Float.MAX_VALUE;

        for (int j = 0; j < slots.length; j++) {
            var other = slots[j];

            if (j == i || other.length < 3 || Math.abs(other[1] - slot[1]) >= 1.0) {
                continue;
            }

            var distance = (float) Math.abs(other[0] - slot[0]);
            float taken;

            if (!shelf.get(j).isEmpty()) {
                taken = distance / 2;
            } else if (!baked && j < props.length) {
                taken = 0;

                for (var box : props[j]) {
                    taken = (float) Math.max(taken, Math.max(Math.abs(box[0] - other[0]), Math.abs(box[3] - other[0])));
                }
            } else {
                taken = 0;
            }

            side = Math.min(side, distance - taken);
        }

        return side == Float.MAX_VALUE ? Float.MAX_VALUE : Math.max(0, side * 2 - GAP);
    }

    /**
     * The spot's own size, or smaller if the item would not fit its room. At scale 1 a block-shaped item is drawn 8 px
     * each way, a flat one 16 px across and tall and about 1 px thick.
     */
    private static float fit(float scale, float width, float height, float depth, boolean blockShaped) {
        var across = blockShaped ? 8.0F : 16.0F;
        var fitted = Math.min(scale, Math.min(width / across, height / across));

        if (blockShaped) {
            fitted = Math.min(fitted, depth / 8.0F);
        }

        return Math.max(0.05F, fitted);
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
        // Wound a, d, c, b: the corners arrive clockwise from outside, which the culling render type would draw inside
        // out. This order is counter-clockwise, as vanilla's FaceInfo; each corner keeps its own UV.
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
