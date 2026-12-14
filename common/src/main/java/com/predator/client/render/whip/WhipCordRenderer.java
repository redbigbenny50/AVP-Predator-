package com.predator.client.render.whip;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.predator.PredatorResources;
import com.predator.common.gameplay.whip.WhipCord;
import com.predator.common.gameplay.whip.WhipTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws a rope between two points as a strip of quads with {@code entity/whip_cord.png} tiled along it, so the cord can
 * be any length and shape. Two crossed quads per segment read as a cord from every angle. Width follows
 * {@link #widthAt}: thinner toward the tip, flaring at the crack.
 */
public final class WhipCordRenderer {

    public static final ResourceLocation CORD_TEXTURE = PredatorResources.location("textures/entity/whip_cord.png");

    /**
     * Half-width of the quad at the hand, blocks. The visible cord is 14 of whip_cord.png's 32 px, so it shows 2 x 0.21
     * x 0.4375 = 0.18 blocks, a vanilla chain's width.
     */
    public static float BASE_WIDTH = 0.21F;

    /** Multiplier at the tip when not snapping: a whip thins toward its end. */
    public static float TIP_TAPER = 0.55F;

    /** First-person: how far right of centre the grip sits on the near plane. Negative for a left-handed holder. */
    public static double FIRST_PERSON_SIDE = 0.34D;

    /** First-person: how far below centre, on the near plane. */
    public static double FIRST_PERSON_DROP = -0.30D;

    /** First-person: how far in front of the eyes the grip sits, blocks. Smaller brings the cord's root closer. */
    public static double FIRST_PERSON_FORWARD = 0.30D;

    /** How far the grip drives forward at the peak of the swing, blocks. */
    public static double SWING_REACH = 0.22D;

    /** How far it rises at the peak of the swing, blocks. */
    public static double SWING_LIFT = 0.12D;

    /** How far it crosses toward centre at the peak of the swing, blocks. */
    public static double SWING_SIDE = 0.10D;

    /** How far to mirror the anchor across the body for the gauntlet arm, blocks. */
    public static double WRIST_MIRROR = 0.34D;

    /** How much closer to the body the wrist sits than the grip, blocks. */
    public static double WRIST_PULL_BACK = 0.10D;

    /** Third-person: how far out from the body's centre line the hand is, blocks. */
    public static double THIRD_PERSON_REACH = 0.35D;

    /** Third-person: how far in front of the body, blocks. */
    public static double THIRD_PERSON_FORWARD = 0.8D;

    /** Third-person: how far below eye level, blocks. */
    public static double THIRD_PERSON_DROP = 0.45D;

    /** Extra drop while crouching, as vanilla's rod uses. */
    public static float CROUCH_DROP = -0.1875F;

    private static final float DEGREES_TO_RADIANS = 0.017453292F;

    private WhipCordRenderer() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return where the gauntlet's chain leaves the wrist} The gauntlet is on the arm opposite the main hand, so the
     * hand anchor is mirrored across the body and pulled in closer.
     */
    public static Vec3 wristAnchor(LivingEntity owner, float partialTick) {
        var hand = handAnchor(owner, partialTick);
        var look = owner.getViewVector(partialTick);
        var right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));

        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();

        // Mirror across the body's centre line and pull it back toward the wrist.
        var mirrored = hand.subtract(right.scale(2.0D * WRIST_MIRROR));

        return mirrored.subtract(look.scale(WRIST_PULL_BACK));
    }

    /**
     * {@return where the cord leaves the hand} First person offsets the grip from the eye along the player's own axes
     * (the held item is drawn in view space); third person uses vanilla's rod offset. The server uses
     * {@link WhipCord#handOrigin} for hits; the two converge toward the tip.
     */
    public static Vec3 handAnchor(LivingEntity owner, float partialTick) {
        var minecraft = Minecraft.getInstance();

        // Only while viewing from the player's own eyes: looking through another entity (a sentry turret camera)
        // draws the body in third person, so the cord must leave its drawn hand.
        if (
            owner == minecraft.player
                && minecraft.getCameraEntity() == owner
                && minecraft.options.getCameraType().isFirstPerson()
        ) {
            // Built from the player's own axes, not vanilla's yRot/xRot on a world vector, which moves the root
            // differently depending on which way the player faces.
            var look = owner.getViewVector(partialTick);
            var right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));

            right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();

            var up = right.cross(look).normalize();
            var handed = owner.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;

            // The root follows the attack swing (the held item dips and drives forward), along the player's own axes.
            var swing = Mth.sin(Mth.sqrt(owner.getAttackAnim(partialTick)) * (float) Math.PI);

            return owner.getEyePosition(partialTick)
                .add(right.scale(FIRST_PERSON_SIDE * handed - swing * SWING_SIDE * handed))
                .add(up.scale(FIRST_PERSON_DROP + swing * SWING_LIFT))
                .add(look.scale(FIRST_PERSON_FORWARD + swing * SWING_REACH));
        }

        // Vanilla's fishing-rod third-person offset, including entity scale and the crouch drop.
        var bodyYaw = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * DEGREES_TO_RADIANS;
        var sin = Mth.sin(bodyYaw);
        var cos = Mth.cos(bodyYaw);
        var scale = owner.getScale();
        var side = (owner.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D) * THIRD_PERSON_REACH * scale;
        var forward = THIRD_PERSON_FORWARD * scale;
        var crouch = owner.isCrouching() ? CROUCH_DROP : 0.0F;

        return owner.getEyePosition(partialTick)
            .add(
                -cos * side - sin * forward,
                crouch - THIRD_PERSON_DROP * scale,
                -sin * side + cos * forward
            );
    }

    /** {@return the half-width at {@code alongCord} (0 = hand, 1 = tip)}, with {@code flare} 0..1 for the crack. */
    public static float widthAt(double alongCord, float flare) {
        var taper = Mth.lerp((float) alongCord, 1.0F, TIP_TAPER);
        var crack = 1.0F + (WhipTuning.TIP_FLARE - 1.0F) * flare * (float) Math.pow(alongCord, 3.0D);

        return BASE_WIDTH * taper * crack;
    }

    /**
     * Draws the cord through {@code points}, which are absolute world positions; the pose stack is expected to be at
     * the entity's origin, so each point is offset by {@code origin}.
     */
    public static void draw(
        PoseStack poseStack,
        MultiBufferSource buffers,
        Vec3 origin,
        Vec3[] points,
        int packedLight,
        float flare
    ) {
        draw(poseStack, buffers, origin, points, packedLight, flare, CORD_TEXTURE);
    }

    /** The same, with another texture laid along it (the grapple's chain). */
    public static void draw(
        PoseStack poseStack,
        MultiBufferSource buffers,
        Vec3 origin,
        Vec3[] points,
        int packedLight,
        float flare,
        net.minecraft.resources.ResourceLocation texture
    ) {
        if (points.length < 2) {
            return;
        }

        var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        var pose = poseStack.last();

        for (var i = 0; i < points.length - 1; i++) {
            var from = points[i].subtract(origin);
            var to = points[i + 1].subtract(origin);
            var along = i / (double) (points.length - 1);
            var alongNext = (i + 1) / (double) (points.length - 1);
            var width = widthAt(along, flare);
            var widthNext = widthAt(alongNext, flare);
            var direction = to.subtract(from);

            if (direction.lengthSqr() < 1.0E-8D) {
                continue;
            }

            var forward = direction.normalize();
            var sideA = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
            var side = sideA.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : sideA.normalize();
            var up = forward.cross(side).normalize();
            var v0 = (float) (along * points.length);
            var v1 = (float) (alongNext * points.length);

            quad(vertices, pose, from, to, side, width, widthNext, v0, v1, packedLight);
            quad(vertices, pose, from, to, up, width, widthNext, v0, v1, packedLight);
        }
    }

    private static void quad(
        VertexConsumer vertices,
        PoseStack.Pose pose,
        Vec3 from,
        Vec3 to,
        Vec3 axis,
        float width,
        float widthNext,
        float v0,
        float v1,
        int packedLight
    ) {
        var matrix = pose.pose();
        var normal = pose.normal();

        vertex(vertices, matrix, normal, from.add(axis.scale(-width)), 0.0F, v0, packedLight);
        vertex(vertices, matrix, normal, from.add(axis.scale(width)), 1.0F, v0, packedLight);
        vertex(vertices, matrix, normal, to.add(axis.scale(widthNext)), 1.0F, v1, packedLight);
        vertex(vertices, matrix, normal, to.add(axis.scale(-widthNext)), 0.0F, v1, packedLight);
    }

    private static void vertex(
        VertexConsumer vertices,
        Matrix4f matrix,
        Matrix3f normal,
        Vec3 position,
        float u,
        float v,
        int packedLight
    ) {
        vertices.addVertex(matrix, (float) position.x, (float) position.y, (float) position.z)
            .setColor(1.0F, 1.0F, 1.0F, 1.0F)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(packedLight)
            .setNormal(0.0F, 1.0F, 0.0F);
    }
}
