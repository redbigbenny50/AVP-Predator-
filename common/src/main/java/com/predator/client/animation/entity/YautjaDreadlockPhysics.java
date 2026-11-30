package com.predator.client.animation.entity;

import com.blib.api.client.animation.v1.pose.AzPoseModifierRegistry;
import com.blib.api.client.animation.v1.pose.secondary.AzSpringBone;
import com.blib.api.client.animation.v1.pose.secondary.AzSpringCollider;
import com.predator.common.gameplay.entity.living.yautja.Yautja;

/**
 * Spring physics on the yautja's dreadlocks (BLib pose system, AzureLib 3.2.3 port, Oct 31).
 * <p>
 * No clip animates a dreadlock, so until now they hung rigid from the head. Each of the 42 dreadlocks is now its own
 * short spring chain (base, middle, end segments) pinned where it leaves the crest: they swing when the yautja turns
 * its head, runs, leaps or stops, and settle back to hanging straight when it is still.
 * </p>
 * <p>
 * The chains were read from {@code yautja_jungle.geo.json} on Oct 31. A dreadlock renamed or removed in Blockbench is
 * simply skipped (a chain whose bones are missing does nothing), so a model change can never crash this.
 * </p>
 * <h2>Nov 20 - they no longer swing through the model</h2> [stated] testers saw the dreadlocks "clip through the model"
 * since the spring physics went in, and he wants them to stop passing through the rest of it. Two causes, both measured
 * on a copy of BLib's spring solver run over the model:
 * <ul>
 * <li><b>Nothing to hit.</b> The chains had no colliders, so a swing went straight through the head, the neck, the
 * shoulders, the back armour and the stowed caster. They now have {@link #COLLIDERS}: capsules inside the chest, neck,
 * upper arms, back armour, the plates behind it and the caster, and four spheres inside the skull.</li>
 * <li><b>Too much swing from moving.</b> With all of the yautja's movement fed in, a running yautja's dreadlocks
 * trailed up to 9 pixels behind - longer than the dreadlocks are - and swung back through the back armour when it
 * stopped. Movement now carries about a third of that ({@link #INERTIA}); turning, leaping and head movement still
 * swing them fully.</li>
 * </ul>
 * Measured over fast turns, a sprint and a stop, backing up, strafing, a jump and snapping the head 70 degrees aside or
 * 40 degrees down: the deepest a dreadlock went into the model fell from about 1.5 pixels to about 0.6, and the number
 * of dreadlocks going in at all roughly halved. Standing still, the few dreadlocks the model draws sunk into the armour
 * are lifted out onto its surface (under 2 pixels).
 * <h2>How each collider was sized</h2> Each shape is sized to the part it sits in, then shrunk for each dreadlock if
 * needed so it never presses on that dreadlock in the poses it is drawn in (idle, walk, run, stalk, roar, jump, land,
 * climb, crawl and swim, caster stowed and raised): the head shapes clear the whole dreadlock, since every dreadlock
 * grows out of the head; the body shapes clear the dreadlock's first segment, so one pinned beside the neck is never
 * pushed from its root. {@link #RADII} holds the result, one row per chain, 0 where the shape is left out.
 * <p>
 * ⚠ The sizes are read off {@code yautja_jungle.geo.json} as it was on Nov 20. A remodelled head, armour or caster
 * needs them worked out again; an out-of-date size only lets a dreadlock sink in a little or lifts it a little, and a
 * shape on a bone the model no longer has is skipped by BLib.
 * </p>
 */
public final class YautjaDreadlockPhysics {

    /** Pose modifier ids are {@code dread0} .. {@code dread41}. */
    public static final String ID_PREFIX = "dread";

    /** How far each dreadlock's last segment reaches below its pivot, in pixels. */
    private static final float TIP_PIXELS = -2.0F;

    /** Close to hanging straight, but light enough to swing. Nov 20: 0.20 to 0.25, a little less lag. */
    private static final float STIFFNESS = 0.25F;

    private static final float DAMPING = 0.30F;

    /** A touch of weight, so a swing settles downwards rather than floating. */
    private static final float GRAVITY = 0.002F;

    /** Nov 20 - how much of the yautja's movement through the world swings the dreadlocks (was all of it). */
    private static final float INERTIA = 0.35F;

    /** Nov 20 - how thick a dreadlock is for the colliders, in pixels, from its centre line. */
    private static final float THICKNESS = 0.35F;

    private static final String[][] CHAINS = {
        { "gLeftDreadBase1", "gLeftDreadMiddle1", "gLeftDreadEnd1" },
        { "gLeftDreadBase2", "gLeftDreadMiddle2", "gLeftDreadEnd2" },
        { "gLeftDreadBase3", "gLeftDreadMiddle3", "gLeftDreadEnd3", "gLeftDreadEnd5" },
        { "gLeftDreadBase4", "gLeftDreadMiddle4", "gLeftDreadEnd4", "gLeftDreadEnd6" },
        { "gRightDreadBase1", "gRightDreadMiddle1", "gRightDreadEnd1" },
        { "gRightDreadBase2", "gRightDreadMiddle2", "gRightDreadEnd2" },
        { "gRightDreadBase3", "gRightDreadMiddle3", "gRightDreadEnd3", "gRightDreadEnd5" },
        { "gRightDreadBase4", "gRightDreadMiddle4", "gRightDreadEnd4", "gRightDreadEnd6" },
        { "gLeftBackBigDreadBase1", "gLeftBackBigDreadMiddle1", "gLeftBackBigDreadEnd1", "gLeftBackBigDreadEnd4" },
        { "gLeftBackBigDreadBase2", "gLeftBackBigDreadMiddle2", "gLeftBackBigDreadEnd2", "gLeftBackBigDreadEnd5" },
        { "gLeftBackBigDreadBase3", "gLeftBackBigDreadMiddle3", "gLeftBackBigDreadEnd3", "gLeftBackBigDreadEnd6", "gLeftBackBigDreadEnd7" },
        { "gRightBackBigDreadBase1", "gRightBackBigDreadMiddle1", "gRightBackBigDreadEnd1", "gRightBackBigDreadEnd4" },
        { "gRightBackBigDreadBase2", "gRightBackBigDreadMiddle2", "gRightBackBigDreadEnd2", "gRightBackBigDreadEnd5" },
        {
            "gRightBackBigDreadBase3",
            "gRightBackBigDreadMiddle3",
            "gRightBackBigDreadEnd3",
            "gRightBackBigDreadEnd6",
            "gRightBackBigDreadEnd7" },
        { "gLeftBigBackDreadBase", "gLeftBigBackDreadMiddle", "gLeftBigBackDreadEnd", "gLeftBigBackDreadEnd3" },
        { "gLeftBigBackDreadBase3", "gLeftBigBackDreadMiddle3", "gLeftBigBackDreadEnd5", "gLeftBigBackDreadEnd6" },
        { "gLeftBigBackDreadBase2", "gLeftBigBackDreadMiddle2", "gLeftBigBackDreadEnd2", "gLeftBigBackDreadEnd4", "gLeftBigBackDreadEnd7" },
        {
            "gLeftBigFrontDreadBase2",
            "gLeftBigFrontDreadMiddle2",
            "gLeftBigFrontDreadEnd2",
            "gLeftBigFrontDreadEnd3",
            "gLeftBigFrontDreadEnd4" },
        { "gLeftLowerDreadBase1", "gLeftLowerDreadMiddle1", "gLeftLowerDreadEnd1" },
        { "gLeftLowerDreadBase2", "gLeftLowerDreadMiddle2", "gLeftLowerDreadEnd2" },
        { "gLeftLowerDreadBase3", "gLeftLowerDreadMiddle3", "gLeftLowerDreadEnd3" },
        { "gLeftLowerDreadBase4", "gLeftLowerDreadMiddle4", "gLeftLowerDreadEnd4" },
        { "gLeftLowerDreadBase5", "gLeftLowerDreadMiddle5", "gLeftLowerDreadEnd5" },
        { "gRightLowerDreadBase1", "gRightLowerDreadMiddle1", "gRightLowerDreadEnd1" },
        { "gRightLowerDreadBase2", "gRightLowerDreadMiddle2", "gRightLowerDreadEnd2" },
        { "gRightLowerDreadBase3", "gRightLowerDreadMiddle3", "gRightLowerDreadEnd3" },
        { "gRightLowerDreadBase4", "gRightLowerDreadMiddle4", "gRightLowerDreadEnd4" },
        { "gRightLowerDreadBase5", "gRightLowerDreadMiddle5", "gRightLowerDreadEnd5" },
        { "gLeftLowerBackDreadBase1", "gLeftLowerBackDreadMiddle1", "gLeftLowerBackDreadEnd1" },
        { "gLeftLowerBackDreadBase2", "gLeftLowerBackDreadMiddle2", "gLeftLowerBackDreadEnd2" },
        { "gLeftLowerBackDreadBase3", "gLeftLowerBackDreadMiddle3", "gLeftLowerBackDreadEnd3" },
        { "gLeftLowerBackDreadBase4", "gLeftLowerBackDreadMiddle4", "gLeftLowerBackDreadEnd4" },
        { "gRightLowerBackDreadBase1", "gRightLowerBackDreadMiddle1", "gRightLowerBackDreadEnd1" },
        { "gRightLowerBackDreadBase2", "gRightLowerBackDreadMiddle2", "gRightLowerBackDreadEnd2" },
        { "gRightLowerBackDreadBase3", "gRightLowerBackDreadMiddle3", "gRightLowerBackDreadEnd3" },
        { "gRightLowerBackDreadBase4", "gRightLowerBackDreadMiddle4", "gRightLowerBackDreadEnd4" },
        { "gBackDreadBase1", "gBackDreadMiddle1", "gBackDreadEnd1" },
        { "gBackDreadBase2", "gBackDreadMiddle2", "gBackDreadEnd2" },
        { "gBackDreadBase3", "gBackDreadMiddle3", "gBackDreadEnd3" },
        { "gBackDreadBase4", "gBackDreadMiddle4", "gBackDreadEnd4" },
        { "gBackDreadBase5", "gBackDreadMiddle5", "gBackDreadEnd5" },
        { "gBackDreadBase6", "gBackDreadMiddle6", "gBackDreadEnd6" },
    };

    /**
     * Nov 20 - the shapes the dreadlocks can't pass through, in pixels from each bone's pivot along its own axes (X as
     * in the geo file, which is how BLib reads collider offsets). The radius written here is each shape's full size;
     * the radius each chain actually uses is in {@link #RADII}.
     */
    private static final AzSpringCollider[] COLLIDERS = {
        // chest
        AzSpringCollider.capsule("gBody", -2.365F, -3.3F, 0.004F, 2.235F, -3.3F, 0.004F, 2.75F),
        // neck
        AzSpringCollider.capsule("gNeckLower", 0.035F, 0.1F, 0.304F, 0.035F, 1.7F, 0.424F, 2.0F),
        // leftArm
        AzSpringCollider.capsule("gLeftArm", 1.515F, 1.2F, 0.004F, 1.515F, -5.4F, 0.004F, 1.75F),
        // rightArm
        AzSpringCollider.capsule("gRightArm", -1.515F, 1.2F, 0.004F, -1.515F, -5.4F, 0.004F, 1.75F),
        // backArmor
        AzSpringCollider.capsule("gBackArmor", 5.9F, 23.6F, -2.196F, 5.9F, 28.2F, -2.196F, 1.7F),
        // medPlates
        AzSpringCollider.capsule("medplates", 0.0F, -1.367F, -0.29F, 0.0F, 3.333F, -0.29F, 1.6F),
        // caster
        AzSpringCollider.capsule("gCaster", 0.0F, -1.5F, 0.424F, 0.0F, 3.5F, 0.424F, 1.1F),
        // headCore
        AzSpringCollider.sphere("gHead", -0.065F, 2.1F, -1.876F, 3.6F),
        // headBack
        AzSpringCollider.sphere("gHead", -0.065F, 2.1F, 0.324F, 2.6F),
        // headTop
        AzSpringCollider.sphere("gHead", -0.065F, 4.7F, -1.876F, 3.0F),
        // headLowBack
        AzSpringCollider.sphere("gHead", -0.065F, -0.3F, -0.276F, 2.4F),
    };

    /** Nov 20 - per chain (rows, in {@link #CHAINS} order), the radius each of {@link #COLLIDERS} has; 0 = not used. */
    private static final float[][] RADII = {
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.32F, 2.6F, 3.0F, 2.4F }, // 0 gLeftDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.41F, 2.6F, 2.96F, 2.4F }, // 1 gLeftDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 2.9F, 2.4F }, // 2 gLeftDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 3 gLeftDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.32F, 2.6F, 3.0F, 2.4F }, // 4 gRightDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.41F, 2.6F, 2.96F, 2.4F }, // 5 gRightDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 2.9F, 2.4F }, // 6 gRightDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 7 gRightDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 8 gLeftBackBigDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.3F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 9 gLeftBackBigDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 10 gLeftBackBigDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 11 gRightBackBigDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 12 gRightBackBigDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 13 gRightBackBigDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 14 gLeftBigBackDreadBase
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 15 gLeftBigBackDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 16 gLeftBigBackDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 17 gLeftBigFrontDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.28F, 2.6F, 3.0F, 2.4F }, // 18 gLeftLowerDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.08F, 3.38F, 2.6F, 3.0F, 2.4F }, // 19 gLeftLowerDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.3F, 2.6F, 3.0F, 2.4F }, // 20 gLeftLowerDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 21 gLeftLowerDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.63F, 1.36F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 22 gLeftLowerDreadBase5
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.28F, 2.6F, 3.0F, 2.4F }, // 23 gRightLowerDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.38F, 2.6F, 3.0F, 2.4F }, // 24 gRightLowerDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.3F, 2.6F, 3.0F, 2.4F }, // 25 gRightLowerDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 26 gRightLowerDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 27 gRightLowerDreadBase5
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.61F, 0.43F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 28 gLeftLowerBackDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 0.0F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 29 gLeftLowerBackDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 0.89F, 1.1F, 3.6F, 2.48F, 2.94F, 2.4F }, // 30 gLeftLowerBackDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.06F, 2.85F, 2.4F }, // 31 gLeftLowerBackDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 32 gRightLowerBackDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.6F, 3.0F, 2.4F }, // 33 gRightLowerBackDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.48F, 2.94F, 2.4F }, // 34 gRightLowerBackDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.6F, 2.06F, 2.85F, 2.4F }, // 35 gRightLowerBackDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.4F, 1.16F, 1.1F, 3.28F, 1.8F, 3.0F, 2.4F }, // 36 gBackDreadBase1
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.14F, 1.46F, 2.9F, 2.4F }, // 37 gBackDreadBase2
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.14F, 1.12F, 2.85F, 2.28F }, // 38 gBackDreadBase3
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.28F, 1.8F, 3.0F, 2.4F }, // 39 gBackDreadBase4
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.14F, 1.46F, 2.9F, 2.4F }, // 40 gBackDreadBase5
        { 2.75F, 2.0F, 1.75F, 1.75F, 1.7F, 1.6F, 1.1F, 3.14F, 1.12F, 2.85F, 2.28F }, // 41 gBackDreadBase6
    };

    /**
     * Nov 23 - [stated] "add physics to those dreads": the chains for the bodies whose dreadlocks are LONGER than the
     * Jungle's - the Elder, Brute Leader and Ancient. Read from their geo on Nov 23 with the same rule that rebuilds
     * the Jungle table above exactly (start at each dreadlock's base, follow its one dreadlock child to the tip), so
     * every extra end segment those models add is simulated and collides instead of riding its parent rigidly.
     * <p>
     * ⚠ One row per Jungle chain, in the SAME ORDER, so each still uses its row of {@link #RADII}. Their back
     * dreadlocks are also wired differently from the Jungle's (gBackDreadEnd4 hangs from End1, End6 from Middle4, and
     * so on), which made the Jungle's last three back chains fail to resolve on these bodies - these rows follow the
     * real wiring. The Brute and Wolf match the Jungle exactly and use {@link #CHAINS}.
     */
    private static final String[][] ELDER_CHAINS = {
        { "gLeftDreadBase1", "gLeftDreadMiddle1", "gLeftDreadEnd1", "gLeftDreadEnd7" },
        { "gLeftDreadBase2", "gLeftDreadMiddle2", "gLeftDreadEnd2", "gLeftDreadEnd8" },
        { "gLeftDreadBase3", "gLeftDreadMiddle3", "gLeftDreadEnd3", "gLeftDreadEnd5" },
        { "gLeftDreadBase4", "gLeftDreadMiddle4", "gLeftDreadEnd4", "gLeftDreadEnd6" },
        { "gRightDreadBase1", "gRightDreadMiddle1", "gRightDreadEnd1", "gRightDreadEnd7" },
        { "gRightDreadBase2", "gRightDreadMiddle2", "gRightDreadEnd2", "gRightDreadEnd8" },
        { "gRightDreadBase3", "gRightDreadMiddle3", "gRightDreadEnd3", "gRightDreadEnd5" },
        { "gRightDreadBase4", "gRightDreadMiddle4", "gRightDreadEnd4", "gRightDreadEnd6" },
        { "gLeftBackBigDreadBase1", "gLeftBackBigDreadMiddle1", "gLeftBackBigDreadEnd1", "gLeftBackBigDreadEnd4", "gLeftBackBigDreadEnd8" },
        { "gLeftBackBigDreadBase2", "gLeftBackBigDreadMiddle2", "gLeftBackBigDreadEnd2", "gLeftBackBigDreadEnd5" },
        {
            "gLeftBackBigDreadBase3",
            "gLeftBackBigDreadMiddle3",
            "gLeftBackBigDreadEnd3",
            "gLeftBackBigDreadEnd6",
            "gLeftBackBigDreadEnd7",
            "gLeftBackBigDreadEnd9" },
        {
            "gRightBackBigDreadBase1",
            "gRightBackBigDreadMiddle1",
            "gRightBackBigDreadEnd1",
            "gRightBackBigDreadEnd4",
            "gRightBackBigDreadEnd8" },
        { "gRightBackBigDreadBase2", "gRightBackBigDreadMiddle2", "gRightBackBigDreadEnd2", "gRightBackBigDreadEnd5" },
        {
            "gRightBackBigDreadBase3",
            "gRightBackBigDreadMiddle3",
            "gRightBackBigDreadEnd3",
            "gRightBackBigDreadEnd6",
            "gRightBackBigDreadEnd7",
            "gRightBackBigDreadEnd9" },
        { "gLeftBigBackDreadBase", "gLeftBigBackDreadMiddle", "gLeftBigBackDreadEnd", "gLeftBigBackDreadEnd3", "gLeftBigBackDreadEnd8" },
        { "gLeftBigBackDreadBase3", "gLeftBigBackDreadMiddle3", "gLeftBigBackDreadEnd5", "gLeftBigBackDreadEnd6" },
        { "gLeftBigBackDreadBase2", "gLeftBigBackDreadMiddle2", "gLeftBigBackDreadEnd2", "gLeftBigBackDreadEnd4", "gLeftBigBackDreadEnd7" },
        {
            "gLeftBigFrontDreadBase2",
            "gLeftBigFrontDreadMiddle2",
            "gLeftBigFrontDreadEnd2",
            "gLeftBigFrontDreadEnd3",
            "gLeftBigFrontDreadEnd4",
            "gLeftBigFrontDreadEnd5" },
        { "gLeftLowerDreadBase1", "gLeftLowerDreadMiddle1", "gLeftLowerDreadEnd1", "gLeftLowerDreadEnd6" },
        { "gLeftLowerDreadBase2", "gLeftLowerDreadMiddle2", "gLeftLowerDreadEnd2" },
        { "gLeftLowerDreadBase3", "gLeftLowerDreadMiddle3", "gLeftLowerDreadEnd3" },
        { "gLeftLowerDreadBase4", "gLeftLowerDreadMiddle4", "gLeftLowerDreadEnd4" },
        { "gLeftLowerDreadBase5", "gLeftLowerDreadMiddle5", "gLeftLowerDreadEnd5", "gLeftLowerDreadEnd7" },
        { "gRightLowerDreadBase1", "gRightLowerDreadMiddle1", "gRightLowerDreadEnd1", "gRightLowerDreadEnd6" },
        { "gRightLowerDreadBase2", "gRightLowerDreadMiddle2", "gRightLowerDreadEnd2" },
        { "gRightLowerDreadBase3", "gRightLowerDreadMiddle3", "gRightLowerDreadEnd3" },
        { "gRightLowerDreadBase4", "gRightLowerDreadMiddle4", "gRightLowerDreadEnd4" },
        { "gRightLowerDreadBase5", "gRightLowerDreadMiddle5", "gRightLowerDreadEnd5", "gRightLowerDreadEnd7" },
        { "gLeftLowerBackDreadBase1", "gLeftLowerBackDreadMiddle1", "gLeftLowerBackDreadEnd1", "gLeftLowerBackDreadEnd5" },
        { "gLeftLowerBackDreadBase2", "gLeftLowerBackDreadMiddle2", "gLeftLowerBackDreadEnd2", "gLeftLowerBackDreadEnd6" },
        { "gLeftLowerBackDreadBase3", "gLeftLowerBackDreadMiddle3", "gLeftLowerBackDreadEnd3" },
        { "gLeftLowerBackDreadBase4", "gLeftLowerBackDreadMiddle4", "gLeftLowerBackDreadEnd4" },
        { "gRightLowerBackDreadBase1", "gRightLowerBackDreadMiddle1", "gRightLowerBackDreadEnd1", "gRightLowerBackDreadEnd5" },
        { "gRightLowerBackDreadBase2", "gRightLowerBackDreadMiddle2", "gRightLowerBackDreadEnd2", "gRightLowerBackDreadEnd6" },
        { "gRightLowerBackDreadBase3", "gRightLowerBackDreadMiddle3", "gRightLowerBackDreadEnd3" },
        { "gRightLowerBackDreadBase4", "gRightLowerBackDreadMiddle4", "gRightLowerBackDreadEnd4" },
        { "gBackDreadBase1", "gBackDreadMiddle1", "gBackDreadEnd1", "gBackDreadEnd4" },
        { "gBackDreadBase2", "gBackDreadMiddle2", "gBackDreadEnd2", "gBackDreadEnd5" },
        { "gBackDreadBase3", "gBackDreadMiddle3", "gBackDreadEnd3" },
        { "gBackDreadBase4", "gBackDreadMiddle4", "gBackDreadEnd6", "gBackDreadEnd7" },
        { "gBackDreadBase5", "gBackDreadMiddle5", "gBackDreadEnd8", "gBackDreadEnd9" },
        { "gBackDreadBase6", "gBackDreadMiddle6", "gBackDreadEnd10" },
    };

    private static final String[][] BRUTE_LEADER_CHAINS = {
        { "gLeftDreadBase1", "gLeftDreadMiddle1", "gLeftDreadEnd1", "gLeftDreadEnd7", "gLeftDreadEnd9" },
        { "gLeftDreadBase2", "gLeftDreadMiddle2", "gLeftDreadEnd2", "gLeftDreadEnd8", "gLeftDreadEnd10" },
        { "gLeftDreadBase3", "gLeftDreadMiddle3", "gLeftDreadEnd3", "gLeftDreadEnd5" },
        { "gLeftDreadBase4", "gLeftDreadMiddle4", "gLeftDreadEnd4", "gLeftDreadEnd6" },
        { "gRightDreadBase1", "gRightDreadMiddle1", "gRightDreadEnd1", "gRightDreadEnd7", "gRightDreadEnd9" },
        { "gRightDreadBase2", "gRightDreadMiddle2", "gRightDreadEnd2", "gRightDreadEnd8", "gRightDreadEnd10" },
        { "gRightDreadBase3", "gRightDreadMiddle3", "gRightDreadEnd3", "gRightDreadEnd5" },
        { "gRightDreadBase4", "gRightDreadMiddle4", "gRightDreadEnd4", "gRightDreadEnd6" },
        { "gLeftBackBigDreadBase1", "gLeftBackBigDreadMiddle1", "gLeftBackBigDreadEnd1", "gLeftBackBigDreadEnd4", "gLeftBackBigDreadEnd8" },
        {
            "gLeftBackBigDreadBase2",
            "gLeftBackBigDreadMiddle2",
            "gLeftBackBigDreadEnd2",
            "gLeftBackBigDreadEnd5",
            "gLeftBackBigDreadEnd10" },
        {
            "gLeftBackBigDreadBase3",
            "gLeftBackBigDreadMiddle3",
            "gLeftBackBigDreadEnd3",
            "gLeftBackBigDreadEnd6",
            "gLeftBackBigDreadEnd7",
            "gLeftBackBigDreadEnd9" },
        {
            "gRightBackBigDreadBase1",
            "gRightBackBigDreadMiddle1",
            "gRightBackBigDreadEnd1",
            "gRightBackBigDreadEnd4",
            "gRightBackBigDreadEnd8" },
        {
            "gRightBackBigDreadBase2",
            "gRightBackBigDreadMiddle2",
            "gRightBackBigDreadEnd2",
            "gRightBackBigDreadEnd5",
            "gRightBackBigDreadEnd10" },
        {
            "gRightBackBigDreadBase3",
            "gRightBackBigDreadMiddle3",
            "gRightBackBigDreadEnd3",
            "gRightBackBigDreadEnd6",
            "gRightBackBigDreadEnd7",
            "gRightBackBigDreadEnd9" },
        {
            "gLeftBigBackDreadBase",
            "gLeftBigBackDreadMiddle",
            "gLeftBigBackDreadEnd",
            "gLeftBigBackDreadEnd3",
            "gLeftBigBackDreadEnd8",
            "gLeftBigBackDreadEnd9" },
        { "gLeftBigBackDreadBase3", "gLeftBigBackDreadMiddle3", "gLeftBigBackDreadEnd5", "gLeftBigBackDreadEnd6" },
        { "gLeftBigBackDreadBase2", "gLeftBigBackDreadMiddle2", "gLeftBigBackDreadEnd2", "gLeftBigBackDreadEnd4", "gLeftBigBackDreadEnd7" },
        {
            "gLeftBigFrontDreadBase2",
            "gLeftBigFrontDreadMiddle2",
            "gLeftBigFrontDreadEnd2",
            "gLeftBigFrontDreadEnd3",
            "gLeftBigFrontDreadEnd4",
            "gLeftBigFrontDreadEnd5" },
        { "gLeftLowerDreadBase1", "gLeftLowerDreadMiddle1", "gLeftLowerDreadEnd1", "gLeftLowerDreadEnd6" },
        { "gLeftLowerDreadBase2", "gLeftLowerDreadMiddle2", "gLeftLowerDreadEnd2" },
        { "gLeftLowerDreadBase3", "gLeftLowerDreadMiddle3", "gLeftLowerDreadEnd3" },
        { "gLeftLowerDreadBase4", "gLeftLowerDreadMiddle4", "gLeftLowerDreadEnd4" },
        { "gLeftLowerDreadBase5", "gLeftLowerDreadMiddle5", "gLeftLowerDreadEnd5", "gLeftLowerDreadEnd7" },
        { "gRightLowerDreadBase1", "gRightLowerDreadMiddle1", "gRightLowerDreadEnd1", "gRightLowerDreadEnd6" },
        { "gRightLowerDreadBase2", "gRightLowerDreadMiddle2", "gRightLowerDreadEnd2" },
        { "gRightLowerDreadBase3", "gRightLowerDreadMiddle3", "gRightLowerDreadEnd3" },
        { "gRightLowerDreadBase4", "gRightLowerDreadMiddle4", "gRightLowerDreadEnd4" },
        { "gRightLowerDreadBase5", "gRightLowerDreadMiddle5", "gRightLowerDreadEnd5", "gRightLowerDreadEnd7" },
        { "gLeftLowerBackDreadBase1", "gLeftLowerBackDreadMiddle1", "gLeftLowerBackDreadEnd1", "gLeftLowerBackDreadEnd5" },
        { "gLeftLowerBackDreadBase2", "gLeftLowerBackDreadMiddle2", "gLeftLowerBackDreadEnd2", "gLeftLowerBackDreadEnd6" },
        { "gLeftLowerBackDreadBase3", "gLeftLowerBackDreadMiddle3", "gLeftLowerBackDreadEnd3" },
        { "gLeftLowerBackDreadBase4", "gLeftLowerBackDreadMiddle4", "gLeftLowerBackDreadEnd4" },
        { "gRightLowerBackDreadBase1", "gRightLowerBackDreadMiddle1", "gRightLowerBackDreadEnd1", "gRightLowerBackDreadEnd5" },
        { "gRightLowerBackDreadBase2", "gRightLowerBackDreadMiddle2", "gRightLowerBackDreadEnd2", "gRightLowerBackDreadEnd6" },
        { "gRightLowerBackDreadBase3", "gRightLowerBackDreadMiddle3", "gRightLowerBackDreadEnd3" },
        { "gRightLowerBackDreadBase4", "gRightLowerBackDreadMiddle4", "gRightLowerBackDreadEnd4" },
        { "gBackDreadBase1", "gBackDreadMiddle1", "gBackDreadEnd1", "gBackDreadEnd4" },
        { "gBackDreadBase2", "gBackDreadMiddle2", "gBackDreadEnd2", "gBackDreadEnd5" },
        { "gBackDreadBase3", "gBackDreadMiddle3", "gBackDreadEnd3" },
        { "gBackDreadBase4", "gBackDreadMiddle4", "gBackDreadEnd6", "gBackDreadEnd7" },
        { "gBackDreadBase5", "gBackDreadMiddle5", "gBackDreadEnd8", "gBackDreadEnd9" },
        { "gBackDreadBase6", "gBackDreadMiddle6", "gBackDreadEnd10" },
    };

    private static final String[][] ANCIENT_CHAINS = {
        { "gLeftDreadBase1", "gLeftDreadMiddle1", "gLeftDreadEnd1", "gLeftDreadEnd7", "gLeftDreadEnd9" },
        { "gLeftDreadBase2", "gLeftDreadMiddle2", "gLeftDreadEnd2", "gLeftDreadEnd8", "gLeftDreadEnd10" },
        { "gLeftDreadBase3", "gLeftDreadMiddle3", "gLeftDreadEnd3", "gLeftDreadEnd5" },
        { "gLeftDreadBase4", "gLeftDreadMiddle4", "gLeftDreadEnd4", "gLeftDreadEnd6" },
        { "gRightDreadBase1", "gRightDreadMiddle1", "gRightDreadEnd1", "gRightDreadEnd7", "gRightDreadEnd9" },
        { "gRightDreadBase2", "gRightDreadMiddle2", "gRightDreadEnd2", "gRightDreadEnd8", "gRightDreadEnd10" },
        { "gRightDreadBase3", "gRightDreadMiddle3", "gRightDreadEnd3", "gRightDreadEnd5" },
        { "gRightDreadBase4", "gRightDreadMiddle4", "gRightDreadEnd4", "gRightDreadEnd6" },
        { "gLeftBackBigDreadBase1", "gLeftBackBigDreadMiddle1", "gLeftBackBigDreadEnd1", "gLeftBackBigDreadEnd4", "gLeftBackBigDreadEnd8" },
        {
            "gLeftBackBigDreadBase2",
            "gLeftBackBigDreadMiddle2",
            "gLeftBackBigDreadEnd2",
            "gLeftBackBigDreadEnd5",
            "gLeftBackBigDreadEnd10" },
        {
            "gLeftBackBigDreadBase3",
            "gLeftBackBigDreadMiddle3",
            "gLeftBackBigDreadEnd3",
            "gLeftBackBigDreadEnd6",
            "gLeftBackBigDreadEnd7",
            "gLeftBackBigDreadEnd9" },
        {
            "gRightBackBigDreadBase1",
            "gRightBackBigDreadMiddle1",
            "gRightBackBigDreadEnd1",
            "gRightBackBigDreadEnd4",
            "gRightBackBigDreadEnd8" },
        {
            "gRightBackBigDreadBase2",
            "gRightBackBigDreadMiddle2",
            "gRightBackBigDreadEnd2",
            "gRightBackBigDreadEnd5",
            "gRightBackBigDreadEnd10" },
        {
            "gRightBackBigDreadBase3",
            "gRightBackBigDreadMiddle3",
            "gRightBackBigDreadEnd3",
            "gRightBackBigDreadEnd6",
            "gRightBackBigDreadEnd7",
            "gRightBackBigDreadEnd9" },
        {
            "gLeftBigBackDreadBase",
            "gLeftBigBackDreadMiddle",
            "gLeftBigBackDreadEnd",
            "gLeftBigBackDreadEnd3",
            "gLeftBigBackDreadEnd8",
            "gLeftBigBackDreadEnd9" },
        { "gLeftBigBackDreadBase3", "gLeftBigBackDreadMiddle3", "gLeftBigBackDreadEnd5", "gLeftBigBackDreadEnd6" },
        { "gLeftBigBackDreadBase2", "gLeftBigBackDreadMiddle2", "gLeftBigBackDreadEnd2", "gLeftBigBackDreadEnd4", "gLeftBigBackDreadEnd7" },
        {
            "gLeftBigFrontDreadBase2",
            "gLeftBigFrontDreadMiddle2",
            "gLeftBigFrontDreadEnd2",
            "gLeftBigFrontDreadEnd3",
            "gLeftBigFrontDreadEnd4",
            "gLeftBigFrontDreadEnd5" },
        { "gLeftLowerDreadBase1", "gLeftLowerDreadMiddle1", "gLeftLowerDreadEnd1", "gLeftLowerDreadEnd6" },
        { "gLeftLowerDreadBase2", "gLeftLowerDreadMiddle2", "gLeftLowerDreadEnd2" },
        { "gLeftLowerDreadBase3", "gLeftLowerDreadMiddle3", "gLeftLowerDreadEnd3" },
        { "gLeftLowerDreadBase4", "gLeftLowerDreadMiddle4", "gLeftLowerDreadEnd4" },
        { "gLeftLowerDreadBase5", "gLeftLowerDreadMiddle5", "gLeftLowerDreadEnd5", "gLeftLowerDreadEnd7" },
        { "gRightLowerDreadBase1", "gRightLowerDreadMiddle1", "gRightLowerDreadEnd1", "gRightLowerDreadEnd6" },
        { "gRightLowerDreadBase2", "gRightLowerDreadMiddle2", "gRightLowerDreadEnd2" },
        { "gRightLowerDreadBase3", "gRightLowerDreadMiddle3", "gRightLowerDreadEnd3" },
        { "gRightLowerDreadBase4", "gRightLowerDreadMiddle4", "gRightLowerDreadEnd4" },
        { "gRightLowerDreadBase5", "gRightLowerDreadMiddle5", "gRightLowerDreadEnd5", "gRightLowerDreadEnd7" },
        { "gLeftLowerBackDreadBase1", "gLeftLowerBackDreadMiddle1", "gLeftLowerBackDreadEnd1", "gLeftLowerBackDreadEnd5" },
        { "gLeftLowerBackDreadBase2", "gLeftLowerBackDreadMiddle2", "gLeftLowerBackDreadEnd2", "gLeftLowerBackDreadEnd6" },
        { "gLeftLowerBackDreadBase3", "gLeftLowerBackDreadMiddle3", "gLeftLowerBackDreadEnd3" },
        { "gLeftLowerBackDreadBase4", "gLeftLowerBackDreadMiddle4", "gLeftLowerBackDreadEnd4" },
        { "gRightLowerBackDreadBase1", "gRightLowerBackDreadMiddle1", "gRightLowerBackDreadEnd1", "gRightLowerBackDreadEnd5" },
        { "gRightLowerBackDreadBase2", "gRightLowerBackDreadMiddle2", "gRightLowerBackDreadEnd2", "gRightLowerBackDreadEnd6" },
        { "gRightLowerBackDreadBase3", "gRightLowerBackDreadMiddle3", "gRightLowerBackDreadEnd3" },
        { "gRightLowerBackDreadBase4", "gRightLowerBackDreadMiddle4", "gRightLowerBackDreadEnd4" },
        { "gBackDreadBase1", "gBackDreadMiddle1", "gBackDreadEnd1", "gBackDreadEnd4" },
        { "gBackDreadBase2", "gBackDreadMiddle2", "gBackDreadEnd2", "gBackDreadEnd5" },
        { "gBackDreadBase3", "gBackDreadMiddle3", "gBackDreadEnd3" },
        { "gBackDreadBase4", "gBackDreadMiddle4", "gBackDreadEnd6", "gBackDreadEnd7" },
        { "gBackDreadBase5", "gBackDreadMiddle5", "gBackDreadEnd8", "gBackDreadEnd9" },
        { "gBackDreadBase6", "gBackDreadMiddle6", "gBackDreadEnd10" },
    };

    /** {@return the chains for a body} */
    private static String[][] chainsFor(com.predator.common.gameplay.entity.living.yautja.YautjaBody body) {
        return switch (body) {
            case ELDER -> ELDER_CHAINS;
            case BRUTE_LEADER -> BRUTE_LEADER_CHAINS;
            case ANCIENT -> ANCIENT_CHAINS;
            default -> CHAINS;
        };
    }

    /** Index of the back-armour capsule in {@link #COLLIDERS}. */
    private static final int BACK_ARMOR_COLLIDER = 4;

    /** Index of the caster capsule in {@link #COLLIDERS}. */
    private static final int CASTER_COLLIDER = 6;

    /**
     * Nov 23 audit - the Brute Leader and Ancient back armour. Their gBackArmor bone has its pivot ON the armour (and a
     * -7.5 degree turn), where the Jungle's pivot sits far below it, so the Jungle offsets put this capsule about 25
     * pixels above the yautja's head and the back dreads could swing straight through the armour. Same capsule, same
     * 1.2 pixel inset at each end, measured from these bodies' own pivot.
     */
    private static final AzSpringCollider LEADER_BACK_ARMOR =
        AzSpringCollider.capsule("gBackArmor", 0.0F, -3.022F, -0.968F, 0.0F, 1.578F, -0.968F, 1.7F);

    /**
     * {@return the collider {@code k} for this body, or null to leave it out}
     * <p>
     * Nov 23 audit - ⚠ the caster capsule is left out when the yautja carries no caster (an Unblooded or a Youngblood
     * that is not a Hunter, whose caster is hidden): otherwise its dreadlocks bend around a gun that is not there.
     */
    private static @org.jetbrains.annotations.Nullable AzSpringCollider colliderFor(
        com.predator.common.gameplay.entity.living.yautja.YautjaBody body,
        boolean carriesCaster,
        int k
    ) {
        if (k == CASTER_COLLIDER && !carriesCaster) {
            return null;
        }

        if (
            k == BACK_ARMOR_COLLIDER
                && (body == com.predator.common.gameplay.entity.living.yautja.YautjaBody.BRUTE_LEADER
                    || body == com.predator.common.gameplay.entity.living.yautja.YautjaBody.ANCIENT)
        ) {
            return LEADER_BACK_ARMOR;
        }

        return COLLIDERS[k];
    }

    /** The Jungle chains - kept for callers that do not know the body. */
    public static void register(AzPoseModifierRegistry<Yautja> modifiers) {
        register(modifiers, com.predator.common.gameplay.entity.living.yautja.YautjaBody.JUNGLE, true);
    }

    /**
     * Called from {@link YautjaAnimator#registerPoseModifiers} with the yautja's body. ⚠ Each yautja has its own
     * animator, and BLib rebuilds it when the body (and so the model) changes, so the chains always match the model.
     */
    public static void register(
        AzPoseModifierRegistry<Yautja> modifiers,
        com.predator.common.gameplay.entity.living.yautja.YautjaBody body,
        boolean carriesCaster
    ) {
        var chains = chainsFor(body);

        for (int i = 0; i < chains.length; i++) {
            var chain = AzSpringBone.<Yautja>chain(chains[i])
                .tip(0, TIP_PIXELS, 0)
                .stiffness(STIFFNESS)
                .damping(DAMPING)
                .gravity(GRAVITY)
                .inertia(INERTIA)
                .radius(THICKNESS);

            for (int k = 0; k < COLLIDERS.length; k++) {
                var collider = colliderFor(body, carriesCaster, k);

                if (collider != null && i < RADII.length && RADII[i][k] > 0) {
                    chain.collider(sized(collider, RADII[i][k]));
                }
            }

            modifiers.add(ID_PREFIX + i, chain.build());
        }
    }

    /** {@return the collider at the radius one chain uses} */
    private static AzSpringCollider sized(AzSpringCollider collider, float radius) {
        if (collider.shape() == AzSpringCollider.Shape.SPHERE) {
            return AzSpringCollider.sphere(collider.bone(), collider.startX(), collider.startY(), collider.startZ(), radius);
        }

        return AzSpringCollider.capsule(
            collider.bone(),
            collider.startX(),
            collider.startY(),
            collider.startZ(),
            collider.endX(),
            collider.endY(),
            collider.endZ(),
            radius
        );
    }

    private YautjaDreadlockPhysics() {}
}
