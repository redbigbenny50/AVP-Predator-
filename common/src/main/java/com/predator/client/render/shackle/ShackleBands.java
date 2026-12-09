package com.predator.client.render.shackle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import com.predator.mixin.LivingEntityRendererScaleInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * Draws the shackle bands on a bound mob. Shackles bind any mob from any mod, so bands are placed from the hitbox,
 * turned with the body: two round the upper body by default, or one round the body plus one per leg for the
 * {@code #shackle_*} leg tags. Leg bands go round each leg as read from the mob's model ({@link ShackleLegs}); an
 * untagged mob whose model stands on four or more legs is bound as four-legged, and an unreadable model falls back to
 * an even hitbox layout. The 32x12 art repeats every 8 pixels along the band so links never stretch.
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

        // An untagged mob is laid out from its own model: how many legs it stands on.
        var tagged = type.is(PredatorEntityTypeTags.SHACKLE_QUADRUPED)
            || type.is(PredatorEntityTypeTags.SHACKLE_EIGHT_LEGS)
            || type.is(PredatorEntityTypeTags.SHACKLE_UPRIGHT_FOUR_LEGS)
            || type.is(PredatorEntityTypeTags.SHACKLE_TWO_LEGS);
        var ownLegs = tagged ? 0 : ShackleLegs.of(entity).legs().length;

        if (type.is(PredatorEntityTypeTags.SHACKLE_QUADRUPED)) {
            ring(pose, consumer, light, 0.0F, h * 0.715F, 0.0F, w * 0.5F + GAP, h * 0.215F + GAP, band, Axis3.Z);

            if (legRings(entity, partialTick, pose, consumer, light, band * 0.7F, true)) {
                poseStack.popPose();
                return;
            }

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
        } else if (type.is(PredatorEntityTypeTags.SHACKLE_EIGHT_LEGS) || ownLegs >= 6) {
            ring(pose, consumer, light, 0.0F, h * 0.5F, 0.0F, w * 0.25F + GAP, h * 0.28F + GAP, band, Axis3.Z);

            // A cuff round each leg where the leg really is: a spider's legs slope out and down.
            var ankles = ShackleLegs.liveAnkles(entity);

            if (ankles.length >= 6) {
                var scale = modelScale(entity, partialTick, true);

                for (var ankle : ankles) {
                    // A level band round a sloping leg has to be wider than the leg is thick.
                    var half = Mth.clamp(ankle[3] * scale * 1.5F, MIN_LEG_HALF, Math.max(w, 0.3F) * 0.12F) + GAP;

                    ring(
                        pose,
                        consumer,
                        light,
                        ankle[0] * scale,
                        Math.max(band * 0.3F, ankle[1] * scale),
                        ankle[2] * scale,
                        half,
                        half,
                        Math.max(MIN_LEG_BAND, band * 0.6F),
                        Axis3.Y
                    );
                }

                poseStack.popPose();
                return;
            }

            for (var x : new float[] { -1.0F, 1.0F }) {
                for (var z : new float[] { -0.15F, -0.05F, 0.05F, 0.15F }) {
                    ring(pose, consumer, light, x * w * 0.45F, h * 0.5F, z * w, band * 0.4F, w * 0.04F + GAP, band * 0.6F, Axis3.X);
                }
            }
        } else if (type.is(PredatorEntityTypeTags.SHACKLE_UPRIGHT_FOUR_LEGS)) {
            ring(pose, consumer, light, 0.0F, h * 0.46F, 0.0F, w * 0.45F + GAP, w * 0.25F + GAP, band, Axis3.Y);

            if (legRings(entity, partialTick, pose, consumer, light, band * 0.7F, false)) {
                poseStack.popPose();
                return;
            }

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

            if (legRings(entity, partialTick, pose, consumer, light, band * 0.6F, false)) {
                poseStack.popPose();
                return;
            }

            for (var x : new float[] { -1.0F, 1.0F }) {
                ring(pose, consumer, light, x * w * 0.2F, h * 0.12F, 0.0F, w * 0.1F + GAP, w * 0.1F + GAP, band * 0.6F, Axis3.Y);
            }
        } else if (ownLegs >= 4) {
            // Untagged, but its model stands on four or more legs: bound as four-legged, round the barrel and each leg.
            ring(pose, consumer, light, 0.0F, h * 0.715F, 0.0F, w * 0.5F + GAP, h * 0.215F + GAP, band, Axis3.Z);
            legRings(entity, partialTick, pose, consumer, light, band * 0.7F, false);
        } else {
            // Arms and chest: the arms hang outside a biped's hitbox, so the bands reach past it.
            for (var y : new float[] { 0.55F, 0.7F }) {
                ring(pose, consumer, light, 0.0F, h * y, 0.0F, w * 0.9F + GAP, w * 0.3F + GAP, band, Axis3.Y);
            }
        }

        poseStack.popPose();
    }

    /** Smallest half-size and height a leg band is drawn at, so a paper-thin leg (the axolotl's) still gets one. */
    private static final float MIN_LEG_HALF = 0.03F;

    private static final float MIN_LEG_BAND = 0.04F;

    /**
     * A band round each leg of the mob's own model ({@link ShackleLegs}).
     *
     * @param frontArms true for a mob tagged four-legged: if its model has fewer than four legs, its arms are its front
     *                  legs (our runner and prowler), and get a band each too
     * @return false if the model has no legs to read, and the caller should lay the bands out from the hitbox
     */
    private static boolean legRings(
        LivingEntity entity,
        float partialTick,
        PoseStack.Pose pose,
        VertexConsumer consumer,
        int light,
        float bandWidth,
        boolean frontArms
    ) {
        var found = ShackleLegs.of(entity);

        if (found.legs().length == 0) {
            return false;
        }

        var scale = modelScale(entity, partialTick, found.rendererScaled());
        // No band is ever wider than the mob: a model read wrongly must not wrap the room.
        var widest = Math.max(entity.getBbWidth(), 0.3F) * 0.6F;

        for (var leg : found.legs()) {
            legRing(leg, scale, widest, pose, consumer, light, bandWidth);
        }

        if (frontArms && found.legs().length < 4) {
            for (var arm : found.arms()) {
                legRing(arm, scale, widest, pose, consumer, light, bandWidth);
            }
        }

        return true;
    }

    /**
     * One leg's band: a third of the way up it, round whichever of its pieces are at that height - so a long bent leg
     * (a thigh, a shin and a foot) is bound round the shin, not boxed in whole.
     */
    private static void legRing(
        float[][] boxes,
        float scale,
        float widest,
        PoseStack.Pose pose,
        VertexConsumer consumer,
        int light,
        float bandWidth
    ) {
        var bottom = Float.MAX_VALUE;
        var top = -Float.MAX_VALUE;

        for (var box : boxes) {
            bottom = Math.min(bottom, box[1]);
            top = Math.max(top, box[4]);
        }

        bottom = Math.max(0.0F, bottom);

        var legHeight = Math.max(MIN_LEG_BAND, (top - bottom) * scale);
        var width = Math.max(MIN_LEG_BAND, Math.min(bandWidth, legHeight * 0.6F));
        var at = bottom + (top - bottom) * 0.35F;
        var minX = Float.MAX_VALUE;
        var minZ = Float.MAX_VALUE;
        var maxX = -Float.MAX_VALUE;
        var maxZ = -Float.MAX_VALUE;

        for (var pass = 0; pass < 2 && minX > maxX; pass++) {
            for (var box : boxes) {
                // Second pass (nothing crosses that height): the whole leg.
                if (pass == 1 || (box[1] <= at && box[4] >= at)) {
                    minX = Math.min(minX, box[0]);
                    minZ = Math.min(minZ, box[2]);
                    maxX = Math.max(maxX, box[3]);
                    maxZ = Math.max(maxZ, box[5]);
                }
            }
        }

        ring(
            pose,
            consumer,
            light,
            (minX + maxX) * 0.5F * scale,
            Math.max(width * 0.5F, bottom * scale + legHeight * 0.35F),
            (minZ + maxZ) * 0.5F * scale,
            Mth.clamp((maxX - minX) * 0.5F * scale, MIN_LEG_HALF, widest) + GAP,
            Mth.clamp((maxZ - minZ) * 0.5F * scale, MIN_LEG_HALF, widest) + GAP,
            width,
            Axis3.Y
        );
    }

    /**
     * {@return how much larger than its model the mob is drawn} Its hitbox against its type's (a baby's half, a scale
     * attribute), times - for a mob drawn the vanilla way - whatever its own renderer scales it by (a horse 1.1, a cat
     * 0.8, a polar bear 1.2).
     */
    private static float modelScale(LivingEntity entity, float partialTick, boolean rendererScaled) {
        var typeHeight = entity.getType().getDimensions().height();
        var scale = typeHeight > 1.0E-3F ? entity.getBbHeight() / typeHeight : 1.0F;

        if (
            rendererScaled
                && Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .getRenderer(entity) instanceof LivingEntityRenderer<?, ?> renderer
        ) {
            try {
                var probe = new PoseStack();
                @SuppressWarnings("unchecked")
                var invoker = (LivingEntityRendererScaleInvoker<LivingEntity>) renderer;

                invoker.avp_predator$scale(entity, probe, partialTick);

                var across = probe.last().pose().transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).length();

                if (across > 0.05F && across < 20.0F) {
                    scale *= across;
                }
            } catch (RuntimeException ignored) {
                // Another mod's renderer that will not scale a probe: its model's own size is used.
            }
        }

        return scale;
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
