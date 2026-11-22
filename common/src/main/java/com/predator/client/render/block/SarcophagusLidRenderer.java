package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.predator.common.gameplay.wright.piece.SarcophagusBlock;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import com.predator.common.gameplay.wright.piece.WrightStorageBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 10 - the sarcophagus's sliding lid. [stated] "it should open with a sliding lid", sliding "Sideways, partly off
 * one edge".
 * <p>
 * The lid is not in the sarcophagus's baked models; this draws it from the first block: the two lid cubes of
 * {@code sarcophagus_000} and {@code sarcophagus_001} (0,8,0 to 16,11,16 and the same one block back), with those
 * models' exact UVs on the stone texture and vanilla's own corner order for each face ({@code FaceInfo}), so it looks
 * the same as the baked lid did. It is turned by the facing as the blockstate turns the model, and slid sideways by the
 * lid's openness from {@link WrightStorageBlockEntity#lidOpenness}, eased like vanilla's chest lid. The other storage
 * pieces share this block entity and draw nothing here.
 */
public class SarcophagusLidRenderer implements BlockEntityRenderer<WrightStorageBlockEntity> {

    /** How far the lid slides sideways when fully open, in blocks: 9 of its 16 px, so it hangs partly off one edge. */
    private static final float SLIDE = 9.0F / 16.0F;

    /** Faces, as vanilla's FaceInfo order: DOWN, UP, NORTH, SOUTH, WEST, EAST. */
    private static final int DOWN = 0;

    private static final int UP = 1;

    private static final int NORTH = 2;

    private static final int SOUTH = 3;

    private static final int WEST = 4;

    private static final int EAST = 5;

    /**
     * Each face's corners, from vanilla's FaceInfo: per corner, whether x, y and z take the box's max (1) or min (0).
     */
    private static final int[][][] CORNERS = {
        { { 0, 0, 1 }, { 0, 0, 0 }, { 1, 0, 0 }, { 1, 0, 1 } }, // DOWN
        { { 0, 1, 0 }, { 0, 1, 1 }, { 1, 1, 1 }, { 1, 1, 0 } }, // UP
        { { 1, 1, 0 }, { 1, 0, 0 }, { 0, 0, 0 }, { 0, 1, 0 } }, // NORTH
        { { 0, 1, 1 }, { 0, 0, 1 }, { 1, 0, 1 }, { 1, 1, 1 } }, // SOUTH
        { { 0, 1, 0 }, { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 } }, // WEST
        { { 1, 1, 1 }, { 1, 0, 1 }, { 1, 0, 0 }, { 1, 1, 0 } } // EAST
    };

    private static final float[][] NORMALS = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 }, { 1, 0, 0 } };

    /** The two lid cubes, in pixels: from x, y, z, to x, y, z - the first block's lid, then the second's. */
    private static final float[][] BOXES = { { 0, 8, 0, 16, 11, 16 }, { 0, 8, 16, 16, 11, 32 } };

    /** Each cube's faces and their UVs (0-16, as in the models): face, u0, v0, u1, v1. */
    private static final float[][][] FACES = {
        {
            { NORTH, 0, 0, 1, 0.1875F },
            { EAST, 0, 0, 1, 0.1875F },
            { WEST, 0, 0, 1, 0.1875F },
            { UP, 1, 4, 2, 4.5F },
            { DOWN, 0, 0, 1, 1 } },
        { { SOUTH, 0, 0, 1, 0.1875F }, { EAST, 0, 0, 1, 0.1875F }, { WEST, 0, 0, 1, 0.1875F }, { UP, 1, 4.5F, 2, 5 }, { DOWN, 0, 0, 1, 1 } }
    };

    @Override
    public void render(
        @NotNull WrightStorageBlockEntity storage,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        var state = storage.getBlockState();

        if (!(state.getBlock() instanceof SarcophagusBlock) || !WrightPieceBlock.isOrigin(state)) {
            return;
        }

        // Vanilla's chest easing: quick off the mark, slowing as it reaches the end.
        var closed = 1.0F - storage.lidOpenness(partialTick);
        var open = 1.0F - closed * closed * closed;

        // The stone texture, from the block's own model (its particle texture).
        var sprite = Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon();
        var buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());

        poseStack.pushPose();
        // Turned as the blockstate turns the model: north 0, east 90, south 180, west 270, about the block's centre.
        var modelYaw = (state.getValue(WrightPieceBlock.FACING).toYRot() + 180.0F) % 360.0F;
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-modelYaw));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        poseStack.translate(SLIDE * open, 0.0F, 0.0F);

        var pose = poseStack.last();

        for (var cube = 0; cube < BOXES.length; cube++) {
            for (var face : FACES[cube]) {
                quad(buffer, pose, sprite, BOXES[cube], face, packedLight, packedOverlay);
            }
        }

        poseStack.popPose();
    }

    /**
     * One face of a lid cube, corners in vanilla's order: corner 0 takes (u0, v0), 1 (u0, v1), 2 (u1, v1), 3 (u1, v0).
     */
    private static void quad(
        VertexConsumer buffer,
        PoseStack.Pose pose,
        TextureAtlasSprite sprite,
        float[] box,
        float[] face,
        int light,
        int overlay
    ) {
        var side = (int) face[0];
        var normal = NORMALS[side];
        float[] us = { face[1], face[1], face[3], face[3] };
        float[] vs = { face[2], face[4], face[4], face[2] };

        for (var corner = 0; corner < 4; corner++) {
            var c = CORNERS[side][corner];
            var x = (c[0] == 1 ? box[3] : box[0]) / 16.0F;
            var y = (c[1] == 1 ? box[4] : box[1]) / 16.0F;
            var z = (c[2] == 1 ? box[5] : box[2]) / 16.0F;

            buffer.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(sprite.getU(us[corner] / 16.0F), sprite.getV(vs[corner] / 16.0F))
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, normal[0], normal[1], normal[2]);
        }
    }

    /**
     * The lid spans two blocks and slides past them: draw it even when the first block is off-screen. Only for the
     * sarcophagus - the other storage pieces draw nothing, so they stay off vanilla's always-drawn list.
     */
    @Override
    public boolean shouldRenderOffScreen(@NotNull WrightStorageBlockEntity storage) {
        return storage.getBlockState().getBlock() instanceof SarcophagusBlock;
    }

    /** Vanilla stops drawing block entities at 64 blocks; the lid must stay as long as the baked base does. */
    @Override
    public int getViewDistance() {
        return 256;
    }
}
