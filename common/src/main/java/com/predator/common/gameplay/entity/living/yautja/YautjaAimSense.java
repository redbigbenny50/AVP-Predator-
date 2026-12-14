package com.predator.common.gameplay.entity.living.yautja;

import com.predator.PredatorResources;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A yautja senses a weapon held on it. If a player holding a gun (any mod), drawn bow or loaded crossbow keeps it under
 * the crosshair in line of sight within {@link #MAX_RANGE} for {@link #MIN_AIM_TICKS}-{@link #MAX_AIM_TICKS} ticks, it
 * turns on them with the 60 s grudge of {@code YautjaProvocation}.
 * <p>
 * Its follow range is stretched to reach the shooter for the grudge, or the targeting checks would drop a distant
 * target at once. Only armed players are checked, every {@code SCAN_INTERVAL} ticks.
 */
public final class YautjaAimSense {

    /** Blocks: a sniper's reach, the grudge's escape distance, and the cap on the stretched follow range. */
    public static double MAX_RANGE = 128.0D;

    /** 2-3 seconds of aim; re-rolled for each new yautja and after each notice. */
    public static int MIN_AIM_TICKS = 40;

    public static int MAX_AIM_TICKS = 60;

    /** A slip off target shorter than this keeps the count. */
    public static int GRACE_TICKS = 6;

    private static final int SCAN_INTERVAL = 2;

    /** How long the stretched awareness lasts: the grudge's own 60 s. */
    private static final int REACH_TICKS = YautjaProvocation.PROVOKED_TICKS;

    private static final ResourceLocation REACH_MODIFIER = PredatorResources.location("aim_sense_reach");

    /** avp_human's own gun tag, named by string so this mod needs no compile dependency on it. */
    private static final TagKey<Item> HUMAN_GUNS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("avp_human", "guns")
    );

    /** TACZ's gun interface, implemented by every TACZ gun item. */
    private static final String TACZ_GUN = "com.tacz.guns.api.item.IGun";

    /**
     * Point Blank's projectile item base, the class this mod's Point Blank hit hook targets. Its source is not public,
     * so "every gun extends it, and only guns" is inferred.
     */
    private static final String POINT_BLANK_GUN = "com.vicmatskiv.pointblank.item.HurtingItem";

    /** Per item type: is it a TACZ or Point Blank gun? The class walk runs once per item, ever. */
    private static final Map<Item, Boolean> GUN_CLASS_CACHE = new HashMap<>();

    private static final class Aim {

        @Nullable
        UUID yautja;

        int heldTicks;

        int neededTicks;

        long lastOnTargetTick;
    }

    /** Weak keys, so a player who logs out is not kept alive. */
    private static final Map<Player, Aim> AIMS = new WeakHashMap<>();

    /** Yautja whose awareness was stretched, and the game time it shrinks back. */
    private static final Map<Yautja, Long> STRETCHED = new WeakHashMap<>();

    /**
     * Server-side yautja, added as each joins a level; removed ones are dropped at the next scan. Weak keys. Kept so a
     * scan never walks every entity in the dimension just to find the few yautja.
     */
    private static final java.util.Set<Yautja> LOADED = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private YautjaAimSense() {
        throw new UnsupportedOperationException();
    }

    /** Entity-load hook: remembers each server-side yautja for the scan. */
    public static void onEntityLoad(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof Yautja yautja && !yautja.level().isClientSide) {
            LOADED.add(yautja);
        }
    }

    /** {@return the living yautja loaded in this level} Prunes removed ones as it goes. */
    private static java.util.List<Yautja> loadedIn(ServerLevel level) {
        var result = new java.util.ArrayList<Yautja>();
        var iterator = LOADED.iterator();

        while (iterator.hasNext()) {
            var yautja = iterator.next();

            if (yautja.isRemoved()) {
                iterator.remove();
            } else if (yautja.level() == level && yautja.isAlive()) {
                result.add(yautja);
            }
        }

        return result;
    }

    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var now = serverLevel.getGameTime();

        if (now % 20 == 0 && !STRETCHED.isEmpty()) {
            shrinkExpired(now);
        }

        if (now % SCAN_INTERVAL != 0) {
            return;
        }

        // Loaded yautja are listed once per scan, and only if somebody is aiming.
        java.util.List<? extends Yautja> loaded = null;

        for (var player : serverLevel.players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator() || !isAiming(player)) {
                AIMS.remove(player);
                continue;
            }

            if (loaded == null) {
                loaded = loadedIn(serverLevel);
            }

            tickPlayer(serverLevel, player, now, loaded);
        }
    }

    private static void tickPlayer(ServerLevel level, ServerPlayer player, long now, java.util.List<? extends Yautja> loaded) {
        var yautja = loaded.isEmpty() ? null : yautjaUnderCrosshair(level, player, loaded);
        var aim = AIMS.computeIfAbsent(player, p -> new Aim());

        if (yautja == null) {
            // Off target: the count survives a slip, not a look away.
            if (now - aim.lastOnTargetTick > GRACE_TICKS) {
                aim.yautja = null;
                aim.heldTicks = 0;
            }

            return;
        }

        // It cannot feel a weapon held on it by a player hidden in mud (YautjaMudSense).
        if (YautjaMudSense.hidden(yautja, player)) {
            return;
        }

        if (!yautja.getUUID().equals(aim.yautja) || now - aim.lastOnTargetTick > GRACE_TICKS) {
            aim.yautja = yautja.getUUID();
            aim.heldTicks = 0;
            aim.neededTicks = MIN_AIM_TICKS + player.getRandom().nextInt(MAX_AIM_TICKS - MIN_AIM_TICKS + 1);
        }

        aim.lastOnTargetTick = now;
        aim.heldTicks += SCAN_INTERVAL;

        if (aim.heldTicks >= aim.neededTicks) {
            notice(yautja, player, now);
            // Holding on keeps the grudge fresh, every 2-3 s.
            aim.heldTicks = 0;
            aim.neededTicks = MIN_AIM_TICKS + player.getRandom().nextInt(MAX_AIM_TICKS - MIN_AIM_TICKS + 1);
        }
    }

    /** It feels the weapon on it: turn, click, hunt. */
    private static void notice(Yautja yautja, ServerPlayer player, long now) {
        var alreadyOnHim = yautja.getTarget() == player;

        YautjaProvocation.aimedAtBy(yautja, player, MAX_RANGE);
        stretchReach(yautja, player, now);

        if (!alreadyOnHim) {
            yautja.setTarget(player);
            yautja.getLookControl().setLookAt(player, 180.0F, 90.0F);
            yautja.level().playSound(null, yautja.blockPosition(), PredatorSoundEvents.YAUTJA_CLICK.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        }
    }

    /**
     * Stretches its follow range to reach the shooter plus 16 blocks (at most {@link #MAX_RANGE}) for the grudge's
     * length. Only ever up: a Hunter's longer base range is left alone.
     */
    private static void stretchReach(Yautja yautja, Player player, long now) {
        var attribute = yautja.getAttribute(Attributes.FOLLOW_RANGE);

        if (attribute == null) {
            return;
        }

        var wanted = Math.min(MAX_RANGE, yautja.distanceTo(player) + 16.0D);
        var extra = wanted - attribute.getBaseValue();

        attribute.removeModifier(REACH_MODIFIER);

        if (extra > 0.0D) {
            attribute.addTransientModifier(new AttributeModifier(REACH_MODIFIER, extra, AttributeModifier.Operation.ADD_VALUE));
            STRETCHED.put(yautja, now + REACH_TICKS);
        }
    }

    private static void shrinkExpired(long now) {
        var iterator = STRETCHED.entrySet().iterator();

        while (iterator.hasNext()) {
            var entry = iterator.next();

            if (now >= entry.getValue() || entry.getKey().isRemoved()) {
                var attribute = entry.getKey().getAttribute(Attributes.FOLLOW_RANGE);

                if (attribute != null) {
                    attribute.removeModifier(REACH_MODIFIER);
                }

                iterator.remove();
            }
        }
    }

    /**
     * {@return the yautja under this player's crosshair, out to the first block in the way, or null}
     * <p>
     * Cheap first: each loaded yautja in range gets a box test against the line of sight, and one block ray is cast
     * only to the nearest hit. A box sweep along the whole sight line was far too costly.
     */
    private static @Nullable Yautja yautjaUnderCrosshair(ServerLevel level, Player player, java.util.List<? extends Yautja> loaded) {
        var eye = player.getEyePosition();
        var look = player.getViewVector(1.0F);
        var end = eye.add(look.scale(MAX_RANGE));
        Yautja nearest = null;
        var nearestDistanceSqr = Double.MAX_VALUE;
        net.minecraft.world.phys.Vec3 nearestHit = null;

        for (var yautja : loaded) {
            if (yautja.distanceToSqr(eye) > MAX_RANGE * MAX_RANGE) {
                continue;
            }

            var hit = yautja.getBoundingBox().inflate(yautja.getPickRadius()).clip(eye, end);

            if (hit.isPresent()) {
                var distanceSqr = eye.distanceToSqr(hit.get());

                if (distanceSqr < nearestDistanceSqr) {
                    nearest = yautja;
                    nearestDistanceSqr = distanceSqr;
                    nearestHit = hit.get();
                }
            }
        }

        if (nearest == null) {
            return null;
        }

        // The first block stops the look: no sensing through walls.
        var block = level.clip(new ClipContext(eye, nearestHit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        return block.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? nearest : null;
    }

    /** {@return whether the player is holding a weapon "on" something: a gun, a drawn bow, a loaded crossbow} */
    private static boolean isAiming(Player player) {
        var stack = player.getMainHandItem();

        if (stack.isEmpty()) {
            return false;
        }

        if (stack.getItem() instanceof BowItem) {
            return player.isUsingItem() && player.getUseItem() == stack;
        }

        if (stack.getItem() instanceof CrossbowItem) {
            return CrossbowItem.isCharged(stack);
        }

        return isGun(stack);
    }

    private static boolean isGun(ItemStack stack) {
        if (stack.is(HUMAN_GUNS)) {
            return true;
        }

        return GUN_CLASS_CACHE.computeIfAbsent(stack.getItem(), YautjaAimSense::isGunClass);
    }

    /** Walks the item's classes and interfaces for TACZ's or Point Blank's gun type by name; neither mod is needed. */
    private static boolean isGunClass(Item item) {
        for (Class<?> type = item.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            if (type.getName().equals(POINT_BLANK_GUN)) {
                return true;
            }

            for (var anInterface : type.getInterfaces()) {
                if (anInterface.getName().equals(TACZ_GUN)) {
                    return true;
                }
            }
        }

        return false;
    }
}
