package com.predator.client.render.shackle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Nov 29 - draws the shackle bands on a bound mob, in his approved binding art (the egg tie, larger, in the shiny
 * veritanium greys).
 * <h2>Where the bands go</h2> [stated] bound mobs are "constricted around the arms and chest or upper body"; "for
 * quadrapeds have it wrap around each leg and the torso"; the runner and prowler like other four-legged mobs (the
 * crusher, "a quad prae", is too large to bind); "legs and torso" for mobs with more than four legs. Shackles bind ANY
 * mob from any mod, so the bands are placed from the mob's hitbox and turned with its body, not read from its model -
 * one rule that works for every renderer:
 * <ul>
 * <li>Default (arms and chest): two bands around the upper body, wide enough to take the arms in.</li>
 * <li>{@code #shackle_quadruped}: a band round the barrel of the body, and one round each of four legs.</li>
 * <li>{@code #shackle_upright_four_legs} (the creeper) and {@code #shackle_two_legs} (chicken, parrot, strider): a band
 * round the body and one round each leg.</li>
 * <li>{@code #shackle_eight_legs} (spiders): a band round the body and one round each of the eight legs.</li>
 * </ul>
 * A bound mob's walk animation is held at rest (MixinLivingEntity_Shackles), so vanilla legs stay inside their bands.
 * <p>
 * The art is a 32x12 strip that repeats every 8 pixels: each band shows the whole strip's height, and the strip is
 * repeated along the band at the same pixel size, so the links are never stretched.
 * </p>
 */
public final class ShackleBands {

    public static final ResourceLocation TEXTURE = PredatorResources.location("textures/entity/veritanium_shackle_binding.png");

    private static final float STRIP_WIDTH = 32.0F;

    private static final float STRIP_HEIGHT = 12.0F;

    /** Clears the model's surface so a band never z-fights it. */
    private static final float GAP = 0.02F;

    private enum Axis3 {
        X,
        Y,
        Z
    }

    private ShackleBands() {}

    /** Called with the pose at the entity's feet (EntityRenderDispatcher, after the entity's own renderer). */
    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        if (entity.isInvisible()) {
            return;
        }

        var w = entity.getBbWidth();
        var h = entity.getBbHeight();
        var band = Mth.clamp(h * 0.09F, 0.1F, 0.3F);
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        var type = entity.getType();

        poseStack.pushPose();
        // Facing +Z: a body yaw of 0 looks south (+Z), and vanilla's look vector is (-sin yaw, 0, cos yaw).
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
        var pose = poseStack.last();

        if (type.is(PredatorEntityTypeTags.SHACKLE_QUADRUPED)) {
            ring(pose, consumer, light, 0.0F, h * 0.715F, 0.0F, w * 0.5F + GAP, h * 0.215F + GAP, band, Axis3.Z);

            for (var x : new float[] { -1.0F, 1.0F }) {
                for (var z : new float[] { -1.0F, 1.0F }) {
                    ring(
                        pose,
                        consumer,
                        light,
                        x * w * 0.3F,
                        h * 0.18F,
                        z * w * 0.42F,
                        w * 0.155F + GAP,
                        w * 0.155F + GAP,
                        band * 0.7F,
                        Axis3.Y
                    );
                }
            }
        } else if (type.is(PredatorEntityTypeTags.SHACKLE_EIGHT_LEGS)) {
            ring(pose, consumer, light, 0.0F, h * 0.5F, 0.0F, w * 0.25F + GAP, h * 0.28F + GAP, band, Axis3.Z);

            for (var x : new float[] { -1.0F, 1.0F }) {
                for (var z : new float[] { -0.15F, -0.05F, 0.05F, 0.15F }) {
                    ring(pose, consumer, light, x * w * 0.45F, h * 0.5F, z * w, band * 0.4F, w * 0.04F + GAP, band * 0.6F, Axis3.X);
                }
            }
        } else if (type.is(PredatorEntityTypeTags.SHACKLE_UPRIGHT_FOUR_LEGS)) {
            ring(pose, consumer, light, 0.0F, h * 0.46F, 0.0F, w * 0.45F + GAP, w * 0.25F + GAP, band, Axis3.Y);

            for (var x : new float[] { -1.0F, 1.0F }) {
                for (var z : new float[] { -1.0F, 1.0F }) {
                    ring(
                        pose,
                        consumer,
                        light,
                        x * w * 0.21F,
                        h * 0.11F,
                        z * w * 0.42F,
                        w * 0.22F + GAP,
                        w * 0.22F + GAP,
                        band * 0.7F,
                        Axis3.Y
                    );
                }
            }
        } else if (type.is(PredatorEntityTypeTags.SHACKLE_TWO_LEGS)) {
            ring(pose, consumer, light, 0.0F, h * 0.6F, 0.0F, w * 0.5F + GAP, w * 0.65F + GAP, band, Axis3.Y);

            for (var x : new float[] { -1.0F, 1.0F }) {
                ring(pose, consumer, light, x * w * 0.2F, h * 0.12F, 0.0F, w * 0.1F + GAP, w * 0.1F + GAP, band * 0.6F, Axis3.Y);
            }
        } else {
            // Arms and chest: the arms hang outside a biped's hitbox, so the bands reach past it.
            for (var y : new float[] { 0.55F, 0.7F }) {
                ring(pose, consumer, light, 0.0F, h * y, 0.0F, w * 0.9F + GAP, w * 0.3F + GAP, band, Axis3.Y);
            }
        }

        poseStack.popPose();
    }

    /**
     * One band: a hollow rectangle of four strips round an axis. {@code halfA} and {@code halfB} are its half sizes
     * across the two directions it wraps (X and Z for a Y band; X and Y for a Z band; Z and Y for an X band) and
     * {@code width} how wide the strip is along the axis.
     */
    private static void ring(
        PoseStack.Pose pose,
        VertexConsumer consumer,
        int light,
        float cx,
        float cy,
        float cz,
        float halfA,
        float halfB,
        float width,
        Axis3 axis
    ) {
        var lo = -width / 2.0F;
        var hi = width / 2.0F;
        // Texels per block, along and across the strip, so links keep their shape.
        var density = STRIP_HEIGHT / width;

        // Each strip: from corner P to corner Q round the ring, at the band's two edges along the axis.
        float[][] corners = { { -halfA, -halfB }, { halfA, -halfB }, { halfA, halfB }, { -halfA, halfB } };

        for (var side = 0; side < 4; side++) {
            var p = corners[side];
            var q = corners[(side + 1) % 4];
            var length = (float) Math.hypot(q[0] - p[0], q[1] - p[1]);
            // Outward normal of this side in the wrap plane.
            var na = side == 1 ? 1.0F : side == 3 ? -1.0F : 0.0F;
            var nb = side == 2 ? 1.0F : side == 0 ? -1.0F : 0.0F;
            var texels = length * density;
            var done = 0.0F;

            while (done < texels - 1.0E-4F) {
                var step = Math.min(STRIP_WIDTH, texels - done);
                var t0 = done / texels;
                var t1 = (done + step) / texels;
                var a0 = Mth.lerp(t0, p[0], q[0]);
                var b0 = Mth.lerp(t0, p[1], q[1]);
                var a1 = Mth.lerp(t1, p[0], q[0]);
                var b1 = Mth.lerp(t1, p[1], q[1]);
                var u1 = step / STRIP_WIDTH;
                quad(pose, consumer, light, cx, cy, cz, axis, a0, b0, a1, b1, lo, hi, u1, na, nb);
                done += step;
            }
        }
    }

    private static void quad(
        PoseStack.Pose pose,
        VertexConsumer consumer,
        int light,
        float cx,
        float cy,
        float cz,
        Axis3 axis,
        float a0,
        float b0,
        float a1,
        float b1,
        float lo,
        float hi,
        float u1,
        float na,
        float nb
    ) {
        vertex(pose, consumer, light, cx, cy, cz, axis, a0, b0, lo, 0.0F, 1.0F, na, nb);
        vertex(pose, consumer, light, cx, cy, cz, axis, a1, b1, lo, u1, 1.0F, na, nb);
        vertex(pose, consumer, light, cx, cy, cz, axis, a1, b1, hi, u1, 0.0F, na, nb);
        vertex(pose, consumer, light, cx, cy, cz, axis, a0, b0, hi, 0.0F, 0.0F, na, nb);
    }

    private static void vertex(
        PoseStack.Pose pose,
        VertexConsumer consumer,
        int light,
        float cx,
        float cy,
        float cz,
        Axis3 axis,
        float a,
        float b,
        float along,
        float u,
        float v,
        float na,
        float nb
    ) {
        float x;
        float y;
        float z;
        float nx;
        float ny;
        float nz;

        switch (axis) {
            case Y -> {
                x = a;
                z = b;
                y = along;
                nx = na;
                nz = nb;
                ny = 0.0F;
            }
            case Z -> {
                x = a;
                y = b;
                z = along;
                nx = na;
                ny = nb;
                nz = 0.0F;
            }
            default -> {
                z = a;
                y = b;
                x = along;
                nz = na;
                ny = nb;
                nx = 0.0F;
            }
        }

        consumer.addVertex(pose, cx + x, cy + y, cz + z)
            .setColor(-1)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, nx, ny, nz);
    }
}
