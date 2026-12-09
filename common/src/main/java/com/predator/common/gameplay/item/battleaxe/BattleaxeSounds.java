package com.predator.common.gameplay.item.battleaxe;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Every battleaxe sound and when it plays. Each strike is started its peak-ticks before the combat code's impact frame
 * ({@link YautjaAttackAnimation#impactTicks()}), so its loudest moment lands on the hit; the player slam's starts from
 * the leap's computed landing. Strikes play whether or not the blow connects, and each swing's pitch wobbles by
 * {@link #STRIKE_PITCH_SPREAD}. The slam downswing reuses strike 2 at 0.9 pitch (sounds.json).
 */
public final class BattleaxeSounds {

    /** Ticks from the start of each strike file to its loudest point. */
    public static int HORIZONTAL_PEAK_TICKS = 6;

    public static int LEFT_PEAK_TICKS = 6;

    public static int RIGHT_PEAK_TICKS = 4;

    /** Strike 2 at 0.9 pitch: 0.30 s / 0.9 = 0.33 s. */
    public static int SLAM_SWING_PEAK_TICKS = 7;

    /** Plus or minus 5% per swing, so a repeated combo does not sound canned. */
    public static float STRIKE_PITCH_SPREAD = 0.05F;

    /** Vanilla's air physics for a living entity (LivingEntity.travel): gravity, then drag. */
    private static final double GRAVITY = 0.08D;

    private static final double AIR_DRAG = 0.98D;

    /**
     * A yautja's strike sound waiting for its start tick, server side. Weak keys. A newer swing replaces an older one.
     */
    private static final Map<Yautja, Pending> PENDING = new WeakHashMap<>();

    /** Remembers the weapon too, so a yautja that swapped weapons in the wait never plays the old one's swing. */
    private record Pending(
        int tick,
        SoundEvent sound,
        Item weapon
    ) {}

    private BattleaxeSounds() {
        throw new UnsupportedOperationException();
    }

    /** {@return the strike for one step of the yautja's battleaxe combo, or null for anything that is not one} */
    public static @Nullable SoundEvent strikeFor(YautjaAttackAnimation step) {
        return switch (step) {
            case BATTLEAXE_HORIZONTAL -> PredatorSoundEvents.BATTLEAXE_STRIKE_HORIZONTAL.get();
            case BATTLEAXE_LEFT -> PredatorSoundEvents.BATTLEAXE_STRIKE_LEFT.get();
            case BATTLEAXE_RIGHT -> PredatorSoundEvents.BATTLEAXE_STRIKE_RIGHT.get();
            default -> null;
        };
    }

    private static int peakTicks(YautjaAttackAnimation step) {
        return switch (step) {
            case BATTLEAXE_HORIZONTAL -> HORIZONTAL_PEAK_TICKS;
            case BATTLEAXE_LEFT -> LEFT_PEAK_TICKS;
            case BATTLEAXE_RIGHT -> RIGHT_PEAK_TICKS;
            default -> 0;
        };
    }

    /**
     * Queues the swing sound for a battleaxe step the yautja has just started, timed so its peak lands on the impact
     * frame. Does nothing for a step that is not a battleaxe swing.
     */
    public static void scheduleYautjaStrike(Yautja yautja, YautjaAttackAnimation step) {
        var sound = strikeFor(step);

        if (sound == null || yautja.level().isClientSide) {
            return;
        }

        schedule(yautja, sound, step.impactTicks(), peakTicks(step));
    }

    /**
     * Queues any yautja weapon swing so its loudest point ({@code peakTicks} into the file) lands on the impact frame
     * ({@code impactTicks} after the clip starts). The plasma sword uses it too. One pending swing per yautja.
     */
    public static void schedule(Yautja yautja, SoundEvent sound, int impactTicks, int peakTicks) {
        if (yautja.level().isClientSide) {
            return;
        }

        var delay = Math.max(0, impactTicks - peakTicks);

        if (delay == 0) {
            play(yautja, sound, varied(yautja));

            return;
        }

        PENDING.put(yautja, new Pending(yautja.tickCount + delay, sound, yautja.getMainHandItem().getItem()));
    }

    /** Plays a queued swing once its tick arrives. Called every server tick from YautjaCombat.tickPendingStrike. */
    public static void tickYautja(Yautja yautja) {
        var pending = PENDING.get(yautja);

        if (pending == null || yautja.tickCount < pending.tick()) {
            return;
        }

        PENDING.remove(yautja);

        // A yautja that died or put the weapon away in the wait does not swing it.
        if (!yautja.isAlive() || !yautja.getMainHandItem().is(pending.weapon())) {
            return;
        }

        play(yautja, pending.sound(), varied(yautja));
    }

    /** {@return ticks after the slam clip starts at which the downswing sound begins} */
    public static int yautjaSlamSwingTick(int impactTicks) {
        return Math.max(0, impactTicks - SLAM_SWING_PEAK_TICKS);
    }

    /**
     * {@return airborne ticks after a player's slam leap at which the downswing sound begins} Worked out from
     * {@link BattleaxeItem#LEAP_VELOCITY} with vanilla's air physics, so retuning the leap keeps the sound on the
     * landing.
     */
    public static int playerSlamSwingTick() {
        var velocity = BattleaxeItem.LEAP_VELOCITY;
        var height = 0.0D;
        var ticks = 0;

        do {
            height += velocity;
            velocity = (velocity - GRAVITY) * AIR_DRAG;
            ticks++;
        } while (height > 0.0D && ticks < 40);

        return Math.max(1, ticks - SLAM_SWING_PEAK_TICKS);
    }

    /** The slam's downswing, for whoever is swinging. */
    public static void playSlamSwing(LivingEntity user) {
        play(user, PredatorSoundEvents.BATTLEAXE_SLAM_SWING.get(), 1.0F);
    }

    /**
     * A player's connecting swing: any of the three strikes. Hits only, like vanilla's swing sounds: a miss only sends
     * an arm-swing packet, which is also sent while mining.
     */
    public static void playPlayerStrike(LivingEntity player) {
        var sound = switch (player.getRandom().nextInt(3)) {
            case 0 -> PredatorSoundEvents.BATTLEAXE_STRIKE_HORIZONTAL.get();
            case 1 -> PredatorSoundEvents.BATTLEAXE_STRIKE_LEFT.get();
            default -> PredatorSoundEvents.BATTLEAXE_STRIKE_RIGHT.get();
        };

        play(player, sound, varied(player));
    }

    /** Taking the axe out ({@code drawn}) or putting it away. */
    public static void playEquip(LivingEntity user, boolean drawn) {
        play(
            user,
            drawn ? PredatorSoundEvents.BATTLEAXE_EQUIP.get() : PredatorSoundEvents.BATTLEAXE_PUTAWAY.get(),
            varied(user) * 0.5F + 0.5F
        );
    }

    /** A per-swing pitch: 1.0 give or take {@link #STRIKE_PITCH_SPREAD}. */
    public static float varied(LivingEntity user) {
        return 1.0F + (user.getRandom().nextFloat() - user.getRandom().nextFloat()) * STRIKE_PITCH_SPREAD;
    }

    /** Server side only; heard from the user's position, on the user's own sound source (Players or Hostile). */
    public static void play(LivingEntity user, SoundEvent sound, float pitch) {
        if (user.level().isClientSide || user.isSilent()) {
            return;
        }

        user.level().playSound(null, user.getX(), user.getY(), user.getZ(), sound, user.getSoundSource(), 1.0F, pitch);
    }
}
