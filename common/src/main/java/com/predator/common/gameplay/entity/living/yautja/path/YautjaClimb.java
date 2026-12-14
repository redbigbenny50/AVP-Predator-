package com.predator.common.gameplay.entity.living.yautja.path;

import com.predator.common.debug.PredatorPathDiagnostics;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaMovement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Climbing walls, cliffs and trees. BLib cannot path vertical surfaces, so climbing is a reaction like
 * {@link YautjaJump}; and vanilla's climbable physics allow one speed, so velocity is driven here. The fast climb is
 * used while it has an attack target, the slow one otherwise (matching run and walk speed).
 * {@code Yautja.onClimbable()} still returns true while attached so vanilla resets fall distance.
 */
public final class YautjaClimb {

    /** Blocks of wall that must stand above the yautja's feet before climbing beats walking around. */
    private static final int MIN_WALL_HEIGHT = 2;

    /** How far up to look for the top of the wall. Beyond this it climbs anyway; it just cannot see the end. */
    private static final int MAX_SCAN_HEIGHT = 24;

    /** Sideways push that keeps it pinned to the surface while ascending. */
    private static final double CLING_PUSH = 0.08;

    /** Upward impulse used to mantle over the lip once the top is reached. */
    private static final double MANTLE_UP = 0.42;

    /** Forward push over the lip, enough to land on the top face rather than slide back down. */
    private static final double MANTLE_FORWARD = 0.34;

    /** The highest the top of the face may be above its feet for the mantle hop to land, in blocks. */
    private static final double MANTLE_REACH = 1.1;

    /** Ticks of no wall contact before it lets go, so a one-tick gap in a tree trunk does not drop it. */
    private static final int GRACE_TICKS = 4;

    /**
     * Ticks before it may grab again after falling off, so it does not stutter against a surface it cannot hold. A
     * successful mantle does not set this, so it can start the next wall at once.
     */
    private static final int REATTACH_COOLDOWN_TICKS = 20;

    /** Blocks the target must be above before climbing is worth considering. */
    private static final double MIN_TARGET_HEIGHT = 3.0;

    /**
     * How far away horizontally the target may be and still be worth climbing to, in blocks. ClimbStart may bring it to
     * a wall up to 12 blocks from the prey's column.
     */
    private static final double MAX_TARGET_HORIZONTAL = 16.0;

    /** Leaves overhead are climbable if air is within this many blocks above them. */
    private static final int CANOPY_REACH = 3;

    /** Descent is slower than ascent, so it does not overshoot the bottom and look like a fall. */
    private static final double DESCENT_SPEED_FRACTION = 0.7;

    /** Ticks the overhang hop runs for. Four at the speeds below carries it roughly 2 up and 1.2 out. */
    private static final int VAULT_TICKS = 4;

    /** Blocks per tick upward during the hop. Enough to clear a one-block lip in the time above. */
    private static final double VAULT_UP = 0.5;

    /** And outward, to get clear of the lip rather than into its underside. */
    private static final double VAULT_OUT = 0.3;

    private YautjaClimb() {
        throw new UnsupportedOperationException();
    }

    /** Ticks before a yautja stopped by an immovable roof tries to climb again, so it goes and does something else. */
    private static final int ROOF_REFUSAL_COOLDOWN_TICKS = 100;

    /** Rise per tick below which a climber is not making progress. A real climb moves ~0.1+ blocks a tick. */
    private static final double STALL_RISE = 0.02D;

    /** Ticks of no progress before the climb is abandoned. One second. */
    private static final int STALL_TICKS = 20;

    /**
     * Called once per server tick, before {@link YautjaJump}. Any sturdy face can be gripped (walls, cliffs, trunks),
     * but it only climbs at least {@value #MIN_WALL_HEIGHT} blocks of wall, or it would climb every fence post.
     */
    public static void tick(Yautja yautja) {
        if (yautja.level().isClientSide) {
            return;
        }

        if (yautja.isClimbing()) {
            continueClimb(yautja);
            return;
        }

        tryAttach(yautja);
    }

    private static void tryAttach(Yautja yautja) {
        // A ladder or vine is not a wall: the planner routes up it and vanilla's climbable physics carry the body.
        // Except under a canopy, where the wall-climb may take over to go up through the leaves.
        if (onVanillaClimbable(yautja) && !(wantsToClimbToTarget(yautja) && canAscendThroughCanopy(yautja))) {
            return;
        }

        // Swimming has its own vertical movement, so no climb while under water (standing in water against a wall is
        // fine), during a water-exit mantle (YautjaWaterExit owns the velocity), or with NoAI (e.g. webbed hosts).
        if (
            yautja.isUnderWater()
                || YautjaWaterExit.isMantling(yautja)
                || yautja.isNoAi()
                || yautja.isPassenger()
                || yautja.tickCount < yautja.getNextClimbAttachTick()
        ) {
            if (wantsToClimbToTarget(yautja)) {
                PredatorPathDiagnostics.onClimbRefused(
                    yautja,
                    yautja.isUnderWater() || YautjaWaterExit.isMantling(yautja)
                        ? "inWater"
                        : yautja.isPassenger() ? "riding" : "reattachCooldown"
                );
            }

            return;
        }

        // Airborne contact counts, so a running jump at a cliff can grab on. Besides bumping a wall, wanting to reach
        // a target above is its own reason to climb, since the planner returns NO_PATH for prey up a tree.
        var wanted = wantsToClimbToTarget(yautja);

        if (!yautja.horizontalCollision && !wanted) {
            return;
        }

        // A bump while following a level route (a doorway, a 1x2 crawl gap, a corner) is not a wall to climb. Only
        // with no path, or the next waypoint well above, does a collision count. A target overhead still climbs.
        if (!wanted && (yautja.isCrawling() || isFollowingLevelRoute(yautja))) {
            return;
        }

        // From here on it WANTS to climb, so every early return is a reason worth naming in the log.

        var facing = facing(yautja);
        var wall = wallPosition(yautja, facing);

        // Nothing in front but it wants to be up there: look for a hold on any side.
        if (wall == null) {
            var hold = findAdjacentHold(yautja);

            if (hold == null) {
                if (wanted) {
                    PredatorPathDiagnostics.onClimbRefused(yautja, "noHoldWithinReach");
                }

                return;
            }

            // Turn to face it, so the cling push drives INTO the trunk rather than past it.
            yautja.setYRot(hold.toYRot());
            yautja.yBodyRot = hold.toYRot();

            facing = facing(yautja);
            wall = wallPosition(yautja, facing);
        }

        if (wall == null || wallHeightAbove(yautja, wall) < MIN_WALL_HEIGHT) {
            if (wanted) {
                PredatorPathDiagnostics.onClimbRefused(
                    yautja,
                    wall == null ? "noWallInFront" : "wallTooShort"
                );
            }

            return;
        }

        yautja.setClimbing(true);

        // A fresh climb starts with a fresh stall count.
        yautja.setClimbStallTicks(0);
        PredatorPathDiagnostics.clearClimbRefusal(yautja);
        PredatorPathDiagnostics.onClimbAttach(yautja, wallHeightAbove(yautja, wall));
    }

    private static void continueClimb(Yautja yautja) {
        // Prey below: let go and let the pathing take it from the ground. The drop is real fall damage from where it
        // lets go. A vault in progress is allowed to finish so it does not drop off the edge mid-lunge.
        if (isTargetBelow(yautja) && yautja.getClimbVaultTicks() <= 0 && !wantsToClimbToTarget(yautja)) {
            yautja.setClimbing(false);
            yautja.setClimbHanging(false);
            yautja.setClimbStallTicks(0);
            yautja.setClimbAttachCooldown(REATTACH_COOLDOWN_TICKS);
            PredatorPathDiagnostics.onClimbDetach(yautja, "preyBelow");

            return;
        }

        // Stall backstop, before the vault code (which returns early): a second of pushing up without gaining height
        // ends the climb, catching a vault into a roof as well as a failed climb. A real vault rises, so it resets
        // this.
        if (yautja.getY() - yautja.yo < STALL_RISE) {
            yautja.setClimbStallTicks(yautja.getClimbStallTicks() + 1);

            if (yautja.getClimbStallTicks() > STALL_TICKS) {
                yautja.setClimbStallTicks(0);
                yautja.setClimbVaultTicks(0);
                yautja.setClimbing(false);
                yautja.setClimbHanging(false);
                yautja.setClimbAttachCooldown(ROOF_REFUSAL_COOLDOWN_TICKS);
                PredatorPathDiagnostics.onClimbDetach(yautja, "stalled");
                // A stall is a failed climb; two toward the same prey start a siege (YautjaSiege).
                com.predator.common.gameplay.entity.living.yautja.YautjaSiege.noteClimbFailure(yautja);

                return;
            }
        } else {
            yautja.setClimbStallTicks(0);
        }

        // The vault owns the body while it runs: mid-hop it is in open air beside the lip, so the usual wall checks
        // would drop it.
        if (yautja.getClimbVaultTicks() > 0) {
            yautja.setClimbVaultTicks(yautja.getClimbVaultTicks() - 1);
            yautja.setClimbLostContactTicks(0);
            yautja.fallDistance = 0.0F;
            yautja.hasImpulse = true;

            return;
        }

        // Under water, not merely wet: a climb out of a pool has wet feet for the first few ticks.
        if (yautja.isUnderWater()) {
            yautja.setClimbing(false);
            yautja.setClimbAttachCooldown(REATTACH_COOLDOWN_TICKS);
            return;
        }

        var facing = facing(yautja);
        var wall = wallPosition(yautja, facing);

        if (wall == null) {
            // Look around the trunk before letting go: a leaning trunk's held face can end while the tree continues.
            var regrip = findAdjacentHold(yautja);

            if (regrip != null) {
                yautja.setYRot(regrip.toYRot());
                yautja.yBodyRot = regrip.toYRot();
                yautja.setClimbLostContactTicks(0);

                ascend(yautja, facing(yautja));

                return;
            }

            // Keep going up through the canopy if there is air within CANOPY_REACH above the leaves.
            // MixinBlockBehaviour_YautjaIgnoreLeaves lets a yautja pass up through leaves while still standing on them.
            if (canAscendThroughCanopy(yautja)) {
                ascend(yautja, facing);

                return;
            }

            // Nothing to hold and no canopy overhead. Grace period so a gap between logs does not drop it.
            yautja.setClimbLostContactTicks(yautja.getClimbLostContactTicks() + 1);

            if (yautja.getClimbLostContactTicks() > GRACE_TICKS) {
                // Before letting go where the face ended under a ledge, try shimmying to a spot with open air above.
                if (traverseToClearColumn(yautja, facing(yautja))) {
                    yautja.setClimbLostContactTicks(0);
                    return;
                }

                yautja.setClimbing(false);
                yautja.setClimbVaultTicks(0);
                yautja.setClimbAttachCooldown(REATTACH_COOLDOWN_TICKS);
                PredatorPathDiagnostics.onClimbDetach(yautja, "lostContact");

                // Well up a face with prey still above, running out of wall is a failed climb (siege / grenade spot).
                if (
                    yautja.getTarget() != null && yautja.getTarget().getY() - yautja.getY() >= MIN_TARGET_HEIGHT * 0.5
                        && !yautja.onGround()
                ) {
                    com.predator.common.gameplay.entity.living.yautja.YautjaSiege.noteClimbFailure(yautja);
                }
            }

            return;
        }

        yautja.setClimbLostContactTicks(0);

        // Only when going up; mantling while descending would haul it back onto the surface.
        if (!isTargetBelow(yautja) && isAtTop(yautja, wall)) {
            mantle(yautja, facing);
            return;
        }

        // A branch overhead is a reason to go round, not stop: rotate to a side with clear air. Hanging is set only
        // while a one-block lip is overhead, so the pose and hitbox follow the geometry.
        yautja.setClimbHanging(isHeadBlocked(yautja) && isOneBlockOverhang(yautja));

        if (isHeadBlocked(yautja) && !canAscendThroughCanopy(yautja)) {
            var around = findHoldWithClearSpaceAbove(yautja);

            if (around != null) {
                yautja.setYRot(around.toYRot());
                yautja.yBodyRot = around.toYRot();

                ascend(yautja, facing(yautja));

                return;
            }

            // Break a weak ceiling first (keeps it from vaulting at a glass roof forever), then hop a one-block lip,
            // then shimmy along the wall, and only then give up.
            if (clearOverhead(yautja)) {
                return;
            }

            // Only hop a lip the hop can clear: the cell one step further out must be open.
            if (isOneBlockOverhang(yautja) && hopClearsLip(yautja, facing)) {
                startVault(yautja, facing);

                return;
            }

            // Shimmy along the wall, round corners, to the nearest hanging spot with open air above.
            if (traverseToClearColumn(yautja, facing)) {
                return;
            }

            yautja.setClimbing(false);
            yautja.setClimbVaultTicks(0);
            yautja.setClimbHanging(false);
            yautja.setClimbAttachCooldown(ROOF_REFUSAL_COOLDOWN_TICKS);
            PredatorPathDiagnostics.onClimbDetach(yautja, "roofBlocked");
            com.predator.common.gameplay.entity.living.yautja.YautjaSiege.noteClimbFailure(yautja);

            return;
        }

        ascend(yautja, facing);
    }

    /** One tick of upward movement, hugging whatever it is holding. */
    private static void ascend(Yautja yautja, Vec3 facing) {
        // Same rule as climbSpeed; synced so the client plays the matching clip.
        yautja.setClimbFast(yautja.getTarget() != null);

        yautja.setDeltaMovement(
            facing.x * CLING_PUSH,
            climbSpeed(yautja),
            facing.z * CLING_PUSH
        );

        yautja.hasImpulse = true;
        yautja.fallDistance = 0.0F;
    }

    /** Where and when each yautja last mantled, and how many times there in a row. */
    private record MantleTry(
        BlockPos pos,
        long tick,
        int count
    ) {}

    private static final java.util.Map<Yautja, MantleTry> MANTLE_TRIES = new java.util.WeakHashMap<>();

    /** Mantles at the same spot within this many ticks count as one repeating attempt. */
    private static final long MANTLE_REPEAT_TICKS = 200L;

    /**
     * Over the lip and back onto its feet. A third mantle at nearly the same spot within {@link #MANTLE_REPEAT_TICKS}
     * counts as a failed climb instead.
     */
    private static void mantle(Yautja yautja, Vec3 facing) {
        // Repeated mantles that never land are a failed climb: record it and hold off the wall for a while.
        var now = yautja.level().getGameTime();
        var here = yautja.blockPosition();
        var last = MANTLE_TRIES.get(yautja);
        var count = last != null && now - last.tick() <= MANTLE_REPEAT_TICKS && last.pos().closerThan(here, 2.5)
            ? last.count() + 1
            : 1;
        MANTLE_TRIES.put(yautja, new MantleTry(here, now, count));

        if (count >= 3) {
            MANTLE_TRIES.remove(yautja);
            yautja.setClimbing(false);
            yautja.setClimbHanging(false);
            yautja.setClimbAttachCooldown(ROOF_REFUSAL_COOLDOWN_TICKS);
            PredatorPathDiagnostics.onClimbDetach(yautja, "mantleFailing");
            com.predator.common.gameplay.entity.living.yautja.YautjaSiege.noteClimbFailure(yautja);
            return;
        }

        yautja.setDeltaMovement(facing.x * MANTLE_FORWARD, MANTLE_UP, facing.z * MANTLE_FORWARD);
        yautja.hasImpulse = true;
        yautja.setClimbing(false);
        // The chase path was planned from the ground and is useless on top; replan.
        yautja.getPathNavigator().requestReplan();
        com.predator.common.gameplay.entity.living.yautja.YautjaSounds.climb(yautja);
        PredatorPathDiagnostics.onClimbDetach(yautja, "mantle");
    }

    /**
     * {@return blocks per tick to ascend at} Real blocks per tick via {@link YautjaMovement}; the movement-speed
     * attribute is not a distance.
     */
    private static double climbSpeed(Yautja yautja) {
        var attribute = yautja.getAttributeValue(Attributes.MOVEMENT_SPEED);

        var speed = yautja.getTarget() != null
            ? YautjaMovement.chaseBlocksPerTick(attribute)
            : YautjaMovement.walkBlocksPerTick(attribute);

        // Climbs down too when the target is below, so it can leave a tree instead of falling out of it.
        return isTargetBelow(yautja) ? -speed * DESCENT_SPEED_FRACTION : speed;
    }

    /** {@return whether whatever it is chasing is meaningfully below it} With no target it climbs up. */
    private static boolean isTargetBelow(Yautja yautja) {
        var target = yautja.getTarget();

        return target != null && yautja.getY() - target.getY() >= MIN_TARGET_HEIGHT;
    }

    /**
     * {@return whether the yautja wants to be somewhere above it} Generous about horizontal distance, strict about
     * height: prey {@value #MIN_TARGET_HEIGHT} blocks up is something the pathfinder cannot solve.
     */
    private static boolean wantsToClimbToTarget(Yautja yautja) {
        var target = yautja.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (target.getY() - yautja.getY() < MIN_TARGET_HEIGHT) {
            return false;
        }

        var dx = target.getX() - yautja.getX();
        var dz = target.getZ() - yautja.getZ();

        return dx * dx + dz * dz <= MAX_TARGET_HORIZONTAL * MAX_TARGET_HORIZONTAL;
    }

    /**
     * {@return a horizontal direction with something grippable in it, or null} Uses the same sturdy-face test as
     * {@link #wallPosition} and checks all four sides, since a yautja deciding to climb may not face the tree.
     */
    private static @Nullable Direction findAdjacentHold(Yautja yautja) {
        for (var direction : Direction.Plane.HORIZONTAL) {
            var toward = new Vec3(direction.getStepX(), 0.0, direction.getStepZ());
            var candidate = wallPosition(yautja, toward);

            if (candidate != null && wallHeightAbove(yautja, candidate) >= MIN_WALL_HEIGHT) {
                return direction;
            }
        }

        return null;
    }

    /**
     * {@return whether leaves overhead can be climbed through to open air} The block above is a leaf with air within
     * {@value #CANOPY_REACH} above it, so it climbs through a canopy, not into a solid mass of foliage.
     */
    private static boolean canAscendThroughCanopy(Yautja yautja) {
        var level = yautja.level();
        var head = BlockPos.containing(yautja.getX(), yautja.getY() + Yautja.STANDING_HEIGHT, yautja.getZ());

        if (!level.getBlockState(head).is(BlockTags.LEAVES)) {
            return false;
        }

        for (var offset = 1; offset <= CANOPY_REACH; offset++) {
            if (level.getBlockState(head.above(offset)).isAir()) {
                return true;
            }
        }

        return false;
    }

    /** {@return the unit vector the body is facing, flattened} */
    private static Vec3 facing(Yautja yautja) {
        var radians = yautja.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(radians), 0.0, Mth.cos(radians));
    }

    /**
     * {@return whether the navigator is following a route whose next waypoint is not a climb} It has a path, is not
     * done, and is either crawling or heading for a target less than a block above the feet.
     */
    private static boolean isFollowingLevelRoute(Yautja yautja) {
        var navigator = yautja.getPathNavigator();
        var state = navigator.getState();

        if (!state.isNavigating() || state.isDone()) {
            return false;
        }

        if (navigator.getPostureView().shouldCrawl()) {
            return true;
        }

        var target = state.getCurrentTargetCenter();

        return target != null && target.y - yautja.getY() < 1.0;
    }

    /** {@return whether the yautja stands in, or is pressing into, a block in {@code minecraft:climbable}} */
    private static boolean onVanillaClimbable(Yautja yautja) {
        var level = yautja.level();

        if (level.getBlockState(yautja.blockPosition()).is(BlockTags.CLIMBABLE)) {
            return true;
        }

        var facing = facing(yautja);
        var ahead = BlockPos.containing(yautja.getX() + facing.x, yautja.getY() + 0.5, yautja.getZ() + facing.z);

        return level.getBlockState(ahead).is(BlockTags.CLIMBABLE);
    }

    /**
     * {@return the block being held onto, or null if there is no surface in front} Checked at chest height so a step it
     * can walk up does not read as a wall.
     */
    private static BlockPos wallPosition(Yautja yautja, Vec3 facing) {
        var chest = BlockPos.containing(
            yautja.getX() + facing.x,
            yautja.getY() + Yautja.STANDING_HEIGHT * 0.5,
            yautja.getZ() + facing.z
        );

        return isGrippable(yautja, chest, facing) ? chest : null;
    }

    /**
     * {@return whether this block presents a face solid enough to hang off} Uses {@code isFaceSturdy} on the face
     * toward the yautja, not {@code isSolid}, so trapdoors, fence posts, panes, slabs and stairs refuse a grip.
     */
    private static boolean isGrippable(Yautja yautja, BlockPos pos, Vec3 facing) {
        var level = yautja.level();
        var towardYautja = Direction.getNearest(-facing.x, 0.0, -facing.z);

        return level.getBlockState(pos).isFaceSturdy(level, pos, towardYautja);
    }

    /** {@return how many solid blocks continue upward from the wall block} */
    private static int wallHeightAbove(Yautja yautja, BlockPos wall) {
        var height = 0;

        for (var offset = 0; offset < MAX_SCAN_HEIGHT; offset++) {
            if (!yautja.level().getBlockState(wall.above(offset)).isCollisionShapeFullBlock(yautja.level(), wall.above(offset))) {
                break;
            }

            height++;
        }

        return height;
    }

    /**
     * {@return whether the way up is now open} Shuts an open trapdoor overhead, or breaks what
     * {@code YautjaPathing.canBreak} allows when mobGriefing is on. False means a roof it cannot shift.
     */
    private static boolean clearOverhead(Yautja yautja) {
        var level = yautja.level();
        var cleared = false;

        // Every block the head would hit, not only the one above the centre (see isHeadBlocked).
        for (var head : headCells(yautja)) {
            var state = level.getBlockState(head);

            // An open trapdoor above: shut it and stand on it. Only trapdoors a hand can work (not iron), the way a
            // player would; like a villager using a door this is not griefing, so mobGriefing does not gate it. Other
            // blocks with an open state (barrels, fence gates) are left alone.
            if (
                state.is(BlockTags.TRAPDOORS)
                    && !state.is(net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR)
                    && state.hasProperty(BlockStateProperties.OPEN)
                    && state.getValue(BlockStateProperties.OPEN)
            ) {
                level.setBlockAndUpdate(head, state.setValue(BlockStateProperties.OPEN, false));
                PredatorPathDiagnostics.onClimbObstacle(yautja, "closedTrapdoor", head);
                cleared = true;
                continue;
            }

            // The same break rule as the pathfinder, and never when mobGriefing is off.
            if (
                level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                    && YautjaPathing.canBreak(state)
            ) {
                level.destroyBlock(head, false);
                PredatorPathDiagnostics.onClimbObstacle(yautja, "brokeThrough", head);
                cleared = true;
            }
        }

        // Anything left that it may not break falls through to the hop and the traverse on the next pass.
        if (!cleared) {
            PredatorPathDiagnostics.onClimbRefused(yautja, "overheadBlocked");
        }

        return cleared;
    }

    /**
     * {@return whether the thing overhead is exactly one block thick with open air above it} Checks the column over the
     * yautja itself, where a ledge or roof edge juts out.
     */
    private static boolean isOneBlockOverhang(Yautja yautja) {
        var level = yautja.level();
        var head = BlockPos.containing(yautja.getX(), yautja.getY() + Yautja.STANDING_HEIGHT, yautja.getZ());
        var above = head.above();

        var lip = level.getBlockState(head);

        // Leaves are never a lip: the yautja passes up through them, and treating them as one toggled the hang pose
        // (and its shorter hitbox) as its head passed each leaf.
        if (lip.is(BlockTags.LEAVES) || !lip.isCollisionShapeFullBlock(level, head)) {
            return false;
        }

        // Two blocks of overhang is a hard stop.
        return !level.getBlockState(above).isCollisionShapeFullBlock(level, above);
    }

    /**
     * {@return whether the hop's landing side is open} The cell one step further out from the wall, at the lip's
     * height, must not be solid, or the lip is deeper than the hop can carry it.
     */
    private static boolean hopClearsLip(Yautja yautja, Vec3 facing) {
        var level = yautja.level();
        var outward = Direction.getNearest(-facing.x, 0.0, -facing.z);
        var lipOut = BlockPos.containing(yautja.getX(), yautja.getY() + Yautja.STANDING_HEIGHT, yautja.getZ())
            .relative(outward);

        return level.getBlockState(lipOut).getCollisionShape(level, lipOut).isEmpty();
    }

    /** Steps of a shimmy along a wall before it gives up and the climb ends. */
    private static final int MAX_TRAVERSE_STEPS = 8;

    /** Spots examined per search, so a huge wall can never cost much. */
    private static final int MAX_TRAVERSE_NODES = 96;

    /** Ticks between shimmy steps, so it reads as hand over hand, not sliding. */
    private static final int TRAVERSE_STEP_TICKS = 3;

    /** The tick of each yautja's last shimmy step (server thread; weak keys). */
    private static final java.util.Map<Yautja, Integer> LAST_TRAVERSE_STEP = new java.util.WeakHashMap<>();

    /**
     * Shimmies along the wall to a way up. {@return true while it is moving} A breadth-first search over hanging spots
     * (sideways, into inside corners, and round outside corners) for the nearest with open air overhead. One step every
     * few ticks, searching again from its current spot each time. Bounded by {@link #MAX_TRAVERSE_STEPS} steps and
     * {@link #MAX_TRAVERSE_NODES} spots.
     */
    private static boolean traverseToClearColumn(Yautja yautja, Vec3 facing) {
        var level = yautja.level();
        var start = BlockPos.containing(yautja.getX(), yautja.getY(), yautja.getZ());
        var parents = new java.util.HashMap<BlockPos, BlockPos>();
        var depth = new java.util.HashMap<BlockPos, Integer>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        BlockPos goal = null;

        parents.put(start, start);
        depth.put(start, 0);
        queue.add(start);

        while (!queue.isEmpty() && parents.size() < MAX_TRAVERSE_NODES) {
            var current = queue.poll();
            var currentDepth = depth.get(current);

            if (current != start && hasOpenAirOverhead(yautja, current)) {
                goal = current;
                break;
            }

            if (currentDepth >= MAX_TRAVERSE_STEPS) {
                continue;
            }

            for (var next : hangNeighbours(yautja, current)) {
                if (parents.putIfAbsent(next, current) == null) {
                    depth.put(next, currentDepth + 1);
                    queue.add(next);
                }
            }
        }

        if (goal == null) {
            return false;
        }

        var last = LAST_TRAVERSE_STEP.get(yautja);

        // Keep the stall backstop quiet while it shimmies; no height is gained on purpose.
        yautja.setClimbStallTicks(0);
        yautja.fallDistance = 0.0F;

        if (last != null && yautja.tickCount - last < TRAVERSE_STEP_TICKS) {
            yautja.setDeltaMovement(Vec3.ZERO);
            return true;
        }

        var step = goal;

        while (!parents.get(step).equals(start)) {
            step = parents.get(step);
        }

        var wallSide = grippableSide(yautja, step, Direction.getNearest(facing.x, 0.0, facing.z));

        if (wallSide == null) {
            return false;
        }

        yautja.setPos(step.getX() + 0.5, yautja.getY(), step.getZ() + 0.5);
        yautja.setYRot(wallSide.toYRot());
        yautja.yBodyRot = wallSide.toYRot();
        yautja.setDeltaMovement(Vec3.ZERO);
        LAST_TRAVERSE_STEP.put(yautja, yautja.tickCount);
        PredatorPathDiagnostics.onClimbObstacle(yautja, "traversed", step);

        return true;
    }

    /** {@return the hanging spots one shimmy step from this one} */
    private static java.util.List<BlockPos> hangNeighbours(Yautja yautja, BlockPos from) {
        var result = new java.util.ArrayList<BlockPos>(8);

        for (var direction : Direction.Plane.HORIZONTAL) {
            var beside = from.relative(direction);

            if (isHangSpot(yautja, beside)) {
                result.add(beside);
            }

            // Round an outside corner: the diagonal, through whichever side cell the body fits in.
            var diagonal = beside.relative(direction.getClockWise());

            if (
                isHangSpot(yautja, diagonal)
                    && (isBodySpaceClear(yautja, beside) || isBodySpaceClear(yautja, from.relative(direction.getClockWise())))
            ) {
                result.add(diagonal);
            }
        }

        return result;
    }

    /** {@return whether the standing body fits here with a grippable face beside it at chest height} */
    private static boolean isHangSpot(Yautja yautja, BlockPos feet) {
        return isBodySpaceClear(yautja, feet) && grippableSide(yautja, feet, null) != null;
    }

    /**
     * {@return a side of this spot with a grippable face at chest height - the preferred one if it qualifies - or null}
     */
    private static @Nullable Direction grippableSide(Yautja yautja, BlockPos feet, @Nullable Direction preferred) {
        var level = yautja.level();
        var chest = feet.above((int) (Yautja.STANDING_HEIGHT * 0.5));

        if (preferred != null) {
            var wall = chest.relative(preferred);

            if (level.getBlockState(wall).isFaceSturdy(level, wall, preferred.getOpposite())) {
                return preferred;
            }
        }

        for (var direction : Direction.Plane.HORIZONTAL) {
            var wall = chest.relative(direction);

            if (level.getBlockState(wall).isFaceSturdy(level, wall, direction.getOpposite())) {
                return direction;
            }
        }

        return null;
    }

    /** {@return whether the cell over the standing head at this spot is open - the climb can carry on up} */
    private static boolean hasOpenAirOverhead(Yautja yautja, BlockPos feet) {
        var level = yautja.level();
        var aboveHead = feet.above(Mth.ceil(Yautja.STANDING_HEIGHT));

        return level.getBlockState(aboveHead).getCollisionShape(level, aboveHead).isEmpty();
    }

    /** {@return whether the yautja's standing body fits in the column starting at feet} */
    private static boolean isBodySpaceClear(Yautja yautja, BlockPos feet) {
        var level = yautja.level();

        for (var dy = 0; dy < Mth.ceil(Yautja.STANDING_HEIGHT); dy++) {
            var cell = feet.above(dy);

            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Launches the hop: out from the wall to clear the lip, then up to land on its top. The vault suspends the wall
     * checks, and on landing {@link #continueClimb} re-grips whatever face is beside it.
     */
    private static void startVault(Yautja yautja, Vec3 facing) {
        yautja.setClimbVaultTicks(VAULT_TICKS);
        yautja.setDeltaMovement(-facing.x * VAULT_OUT, VAULT_UP, -facing.z * VAULT_OUT);
        yautja.hasImpulse = true;
        yautja.fallDistance = 0.0F;
        com.predator.common.gameplay.entity.living.yautja.YautjaSounds.climb(yautja);

        PredatorPathDiagnostics.onClimbObstacle(
            yautja,
            "vaultedOverhang",
            BlockPos.containing(yautja.getX(), yautja.getY() + Yautja.STANDING_HEIGHT, yautja.getZ())
        );
    }

    /** {@return whether solid wood or stone sits directly over the yautja's head} */
    private static boolean isHeadBlocked(Yautja yautja) {
        // The whole head, not one column: hugging a wall, the body overlaps the next column too.
        return !headCells(yautja).isEmpty();
    }

    /**
     * {@return every block with collision in the half-block just above the yautja's standing head, across its full
     * width} What an upward move would actually hit.
     */
    private static java.util.List<BlockPos> headCells(Yautja yautja) {
        var level = yautja.level();
        var half = yautja.getBbWidth() / 2.0 - 1.0E-4;
        var top = yautja.getY() + Yautja.STANDING_HEIGHT;
        var cells = new java.util.ArrayList<BlockPos>(4);

        for (
            var pos : BlockPos.betweenClosed(
                Mth.floor(yautja.getX() - half),
                Mth.floor(top),
                Mth.floor(yautja.getZ() - half),
                Mth.floor(yautja.getX() + half),
                Mth.floor(top + 0.5),
                Mth.floor(yautja.getZ() + half)
            )
        ) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                cells.add(pos.immutable());
            }
        }

        return cells;
    }

    /**
     * {@return a side of the trunk that is grippable and has clear air above it, or null} The current hold is not
     * returned, since a branch is over it.
     */
    private static @Nullable Direction findHoldWithClearSpaceAbove(Yautja yautja) {
        var level = yautja.level();

        for (var direction : Direction.Plane.HORIZONTAL) {
            var toward = new Vec3(direction.getStepX(), 0.0, direction.getStepZ());

            if (wallPosition(yautja, toward) == null) {
                continue;
            }

            // The cell the body would occupy a block higher, on that side of the trunk.
            var above = BlockPos.containing(
                yautja.getX() - toward.x,
                yautja.getY() + Yautja.STANDING_HEIGHT,
                yautja.getZ() - toward.z
            );

            // Genuinely empty, not merely "not a full cube": a pane counts as in the way.
            if (level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return direction;
            }
        }

        return null;
    }

    /**
     * {@return whether the gripped wall ends at head height, i.e. there is a lip to mantle onto} Probes the wall column
     * itself, not one block ahead, which on a vine-covered trunk hit the vine and read every vine as the top.
     */
    private static boolean isAtTop(Yautja yautja, BlockPos wall) {
        var headY = Mth.floor(yautja.getY() + Yautja.STANDING_HEIGHT);
        var overhead = new BlockPos(wall.getX(), headY, wall.getZ());
        var level = yautja.level();

        if (level.getBlockState(overhead).isSolid() || level.getBlockState(overhead.relative(Direction.UP)).isSolid()) {
            return false;
        }

        // The landing must fit the whole yautja: the first open cell on top of the face needs room for its full
        // standing height, or the mantle lunges into an overhang's underside and the climb repeats.
        var feetY = Mth.floor(yautja.getY());
        var landingY = Integer.MIN_VALUE;

        for (var y = feetY; y <= headY; y++) {
            var cell = new BlockPos(wall.getX(), y, wall.getZ());

            if (level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                landingY = y;
                break;
            }
        }

        if (landingY == Integer.MIN_VALUE) {
            return false;
        }

        // And within hop reach: the mantle is one vanilla-jump hop, so until the top is within MANTLE_REACH of its
        // feet it keeps climbing.
        if (landingY - yautja.getY() > MANTLE_REACH) {
            return false;
        }

        for (var y = landingY; y < landingY + Mth.ceil(Yautja.STANDING_HEIGHT); y++) {
            var cell = new BlockPos(wall.getX(), y, wall.getZ());

            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                return false;
            }
        }

        return true;
    }
}
