package com.predator.common.gameplay.sacrifice;

import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import com.predator.common.gameplay.wright.piece.SacrificialAltarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Binding a sacrifice (a worshipper or villager on a lead) to a sacrificial altar. The victim lies on its back along
 * the altar through the vanilla sleeping pose, held by {@link #BOUND_TAG} (saved; avp_alien treats it as a preferred
 * facehugger host), NoAI, and the sleeping position on the altar's head block. MixinLivingEntity_SacrificeBound stops
 * vanilla waking it and lays it out here, on binding and every chunk reload.
 */
public final class SacrificeBinding {

    /** On a bound victim. avp_alien checks this exact string; keep the two in step. */
    public static final String BOUND_TAG = "avp_predator.bound_sacrifice";

    /** The altar's slab top: 15 px, between its two rims (a bed's sleeper lies at 11 px). */
    private static final double ALTAR_TOP = 15.0D / 16.0D;

    /** How far a leashed mob may be from the player to be bound: vanilla's leash snap distance. */
    private static final double LEASH_REACH = 10.0D;

    private SacrificeBinding() {
        throw new UnsupportedOperationException();
    }

    /**
     * Whether this mob may be bound: worshippers (the Chosen is a worshipper job) and vanilla villagers.
     *
     * @param mob the mob
     * @return true if it may be laid on an altar
     */
    public static boolean isBindable(Mob mob) {
        return mob instanceof WorshipperEntity || mob instanceof Villager;
    }

    /**
     * Whether this entity is bound to an altar.
     *
     * @param entity any entity
     * @return true if bound
     */
    public static boolean isBound(LivingEntity entity) {
        return entity.getTags().contains(BOUND_TAG);
    }

    /**
     * The nearest bindable mob on this player's lead, within leash reach.
     *
     * @param player the player
     * @return the mob, or null if none
     */
    public static @Nullable Mob leashedBindable(Player player) {
        var box = player.getBoundingBox().inflate(LEASH_REACH);
        Mob best = null;
        var bestDistance = Double.MAX_VALUE;

        for (var mob : player.level().getEntitiesOfClass(Mob.class, box, mob -> mob.getLeashHolder() == player && isBindable(mob))) {
            var distance = mob.distanceToSqr(player);

            if (distance < bestDistance) {
                best = mob;
                bestDistance = distance;
            }
        }

        return best;
    }

    /**
     * The victims bound to this altar (normally one).
     *
     * @param level  the level
     * @param origin the altar's first block
     * @param state  its state
     * @return the bound victims
     */
    public static List<Mob> boundOn(Level level, BlockPos origin, BlockState state) {
        var head = SacrificialAltarBlock.headPos(origin, state);
        return level.getEntitiesOfClass(
            Mob.class,
            new AABB(origin).minmax(new AABB(head)).inflate(2.0D),
            mob -> isBound(mob) && mob.getSleepingPos().map(head::equals).orElse(false)
        );
    }

    /**
     * Lays a leashed mob on the altar: unleashes it (the lead goes back to the player), binds it, lays it down.
     *
     * @param player the player who led it here
     * @param mob    the mob
     * @param origin the altar's first block
     * @param state  its state
     */
    public static void bind(Player player, Mob mob, BlockPos origin, BlockState state) {
        mob.dropLeash(true, false);

        if (!player.getAbilities().instabuild && !player.getInventory().add(new ItemStack(Items.LEAD))) {
            player.drop(new ItemStack(Items.LEAD), false);
        }

        mob.addTag(BOUND_TAG);
        mob.setNoAi(true);
        // A worshipper from an egg or natural spawn may despawn with no player near; a sacrifice stays.
        mob.setPersistenceRequired();
        mob.setTarget(null);
        mob.getNavigation().stop();
        // startSleeping sets the pose and sleeping position and calls setPosToBed, which the mixin routes to layOut, so
        // binding and every reload put the body in the same place.
        mob.startSleeping(SacrificialAltarBlock.headPos(origin, state));
        mob.level().playSound(null, mob.blockPosition(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);
    }

    /**
     * Frees a bound victim: it gets up where it lies and its AI comes back.
     *
     * @param mob the bound mob
     */
    public static void release(Mob mob) {
        // The tag goes first: while it is on, the mixin refuses to let the victim stop sleeping.
        mob.removeTag(BOUND_TAG);
        mob.setNoAi(false);
        mob.stopSleeping();
        mob.level().playSound(null, mob.blockPosition(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 1.2F);
    }

    /**
     * Places a bound victim on the altar whose head block is {@code headPos}: on its back, head at the head end. With
     * no bed, vanilla applies no foot-ward shift and turns a sleeper by body yaw, so the position is set to the shifted
     * point (the feet) and the yaw to the head direction.
     *
     * @param entity  the bound victim
     * @param headPos the altar's head block
     * @return true if it was placed (the head block is an altar); false leaves vanilla's own placement
     */
    public static boolean layOut(LivingEntity entity, BlockPos headPos) {
        var state = entity.level().getBlockState(headPos);

        if (!(state.getBlock() instanceof SacrificialAltarBlock)) {
            return false;
        }

        var dir = SacrificialAltarBlock.headDirection(state);
        // The head rests half a block in from the head end, as on a bed: the altar's middle is half a block back from
        // the
        // head block's centre (sqrt 0.5 on a diagonal).
        var headCentre = Vec3.atBottomCenterOf(headPos);
        var middle = headCentre.subtract(dir.scale(SacrificialAltarBlock.isDiagonal(state) ? Math.sqrt(0.5D) : 0.5D));
        var head = middle.add(dir.scale(0.5D));
        var feet = head.subtract(dir.scale(entity.getEyeHeight(Pose.STANDING) - 0.1D));
        entity.setPos(feet.x, headPos.getY() + ALTAR_TOP, feet.z);

        // Both renderers turn a bedless sleeper Y(yaw), Z(90), Y(270), laying the head along (-cos yaw, 0, sin yaw), so
        // for
        // a head direction (x, z) the yaw is atan2(z, -x).
        var yaw = (float) Math.toDegrees(Math.atan2(dir.z, -dir.x));
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        entity.yRotO = yaw;
        entity.yBodyRotO = yaw;
        entity.yHeadRotO = yaw;
        entity.setXRot(0.0F);
        return true;
    }

    /**
     * Frees every victim bound to an altar that is being removed.
     *
     * @param level  the level
     * @param origin the altar's first block
     * @param state  its state
     */
    public static void releaseAll(Level level, BlockPos origin, BlockState state) {
        for (var mob : boundOn(level, origin, state)) {
            release(mob);
        }
    }

    /**
     * A unit vector along a horizontal direction.
     *
     * @param direction the direction
     * @return its unit vector
     */
    public static Vec3 unit(Direction direction) {
        return new Vec3(direction.getStepX(), 0.0D, direction.getStepZ());
    }
}
