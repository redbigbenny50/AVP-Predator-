package com.predator.common.gameplay.whip;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where a lash's cord is at any moment - one definition for server hit detection and client drawing, so the rope you
 * see is the rope that hits. Not rope physics: an arc driven on a curve ({@link #tipDistance}), bent across the swing
 * by {@link #pointAt}.
 */
public final class WhipCord {

    /**
     * {@return the recorded pitch, nudged up or down} Symmetric around 1.0 (random - random), so the average pitch does
     * not drift sharp.
     */
    public static float variedPitch(net.minecraft.util.RandomSource random, float spread) {
        return 1.0F + (random.nextFloat() - random.nextFloat()) * spread;
    }

    /** Segments the cord is divided into, for both drawing and hit sampling. */
    public static final int SEGMENTS = 12;

    private WhipCord() {
        throw new UnsupportedOperationException();
    }

    /** {@return 0..1 along the swing} */
    public static float progress(int age, float partialTick) {
        return Mth.clamp((age + partialTick) / WhipTuning.LASH_TICKS, 0.0F, 1.0F);
    }

    /**
     * {@return how far the tip is from the hand right now, blocks} Ease-out on the way there so the tip is quickest
     * just before the snap, then a faster ease back.
     */
    public static double tipDistance(float progress) {
        var reach = WhipTuning.LASH_REACH;

        if (progress <= WhipTuning.LASH_SNAP_AT) {
            var out = progress / WhipTuning.LASH_SNAP_AT;

            return reach * (1.0D - Math.pow(1.0D - out, 3.0D));
        }

        var back = (progress - WhipTuning.LASH_SNAP_AT) / (1.0F - WhipTuning.LASH_SNAP_AT);

        // Ease into zero rather than out of full extension: with three ticks of return, the cord is already short by
        // the
        // last tick instead of collapsing several blocks at once.
        var remaining = 1.0D - back;

        return reach * remaining * remaining;
    }

    /** {@return true for the instant the tip is fully out - the crack} */
    public static boolean isSnapping(float progress) {
        return Math.abs(progress - WhipTuning.LASH_SNAP_AT) < 0.5F / WhipTuning.LASH_TICKS;
    }

    /**
     * {@return the cord's position at {@code alongCord} (0 = hand, 1 = tip)} The sideways bend peaks mid-cord and fades
     * as the whip straightens at the snap, which is what gives the lash its shape.
     */
    public static Vec3 pointAt(Vec3 origin, Vec3 direction, Vec3 side, float progress, double alongCord) {
        var distance = tipDistance(progress) * alongCord;
        var straightness = progress <= WhipTuning.LASH_SNAP_AT
            ? progress / WhipTuning.LASH_SNAP_AT
            : 1.0F;
        var bend = Math.sin(alongCord * Math.PI) * (1.0D - straightness) * WhipTuning.LASH_REACH * 0.35D;
        var sag = Math.sin(alongCord * Math.PI) * 0.25D * (1.0D - straightness);

        return origin
            .add(direction.scale(distance))
            .add(side.scale(bend))
            .subtract(0.0D, sag, 0.0D);
    }

    /** Sideways offset of the grip from the eye line, blocks. Positive is the holder's right. */
    public static double HAND_SIDE = 0.40D;

    /** How far below eye level the grip sits, blocks. */
    public static double HAND_DROP = 0.45D;

    /** How far in front of the eyes the grip sits, blocks. */
    public static double HAND_FORWARD = 0.55D;

    /**
     * {@return where the cord leaves the hand} The cord is drawn in world space, not parented to the hand bone, so this
     * approximates the grip using the three dials above.
     */
    public static Vec3 handOrigin(LivingEntity owner, float partialTick) {
        var eye = owner.getEyePosition(partialTick);
        var look = owner.getViewVector(partialTick);
        var side = look.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();

        return eye.add(side.scale(HAND_SIDE)).subtract(0.0D, HAND_DROP, 0.0D).add(look.scale(HAND_FORWARD));
    }

    /**
     * {@return the grip for hits, pulled back out of any block it sits in} The grip is a fixed offset from the eyes, so
     * with a wall close on the right it can land inside the wall. Left there, the lash (every cord point is offset from
     * the grip) would hit nothing all swing, and a hook would catch the wall beside you. Pulling the grip back along
     * the eyes-to-hand line to just short of the wall keeps both in the open. Server side; drawing still uses
     * {@link #handOrigin}.
     */
    public static Vec3 openHandOrigin(LivingEntity owner) {
        var hand = handOrigin(owner, 1.0F);
        var eyes = owner.getEyePosition();
        var hit = owner.level()
            .clip(
                new net.minecraft.world.level.ClipContext(
                    eyes,
                    hand,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    owner
                )
            );

        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return hand;
        }

        var back = eyes.subtract(hit.getLocation());
        var length = back.length();

        // A tenth of a block short of the wall, but never past the eyes.
        return length < 1.0E-6D ? eyes : hit.getLocation().add(back.scale(Math.min(0.1D, length) / length));
    }
}
