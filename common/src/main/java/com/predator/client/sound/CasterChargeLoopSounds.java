package com.predator.client.sound;

import com.predator.common.gameplay.item.HandCasterItem;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * The hand caster's hold loop, client side; the server plays the separate charge sound when the button goes down. The
 * loop is queued to start once the caster is fully charged and hums while the button is held, following the shooter;
 * released earlier it never starts, released later it fades out in {@code RELEASE_FADE_TICKS} ticks. Driven by the
 * charge state broadcast to everyone tracking the shooter, so nearby players hear it too.
 */
public final class CasterChargeLoopSounds {

    private static final float VOLUME = 0.9F;

    /** Fade-out length after release, ticks. */
    private static final int RELEASE_FADE_TICKS = 4;

    private static final Map<Integer, Loop> LOOPS = new HashMap<>();

    private CasterChargeLoopSounds() {}

    /**
     * A new world or none: stops and drops every loop. Each loop holds its shooter (and so the old world), and the
     * engine's stopAll on disconnect never marks them finished; entity ids are also reused, so a stale entry would mute
     * the next charge of whatever gets that id.
     */
    public static void clear() {
        if (LOOPS.isEmpty()) {
            return;
        }

        var soundManager = Minecraft.getInstance().getSoundManager();

        for (var loop : LOOPS.values()) {
            loop.release();
            soundManager.stop(loop);
        }

        LOOPS.clear();
    }

    /** From the charge-state packet. */
    public static void onCharge(int entityId, boolean charging) {
        onCharge(entityId, charging, -1);
    }

    /**
     * From a charge-state packet that knows how long this caster's charge is; the shoulder caster lives in the
     * gauntlet, so the main-hand item can't say when it is full.
     *
     * @param entityId   the shooter
     * @param charging   whether the button is held
     * @param delayTicks the full-charge time, or -1 to read it from the shooter's main hand
     */
    public static void onCharge(int entityId, boolean charging, int delayTicks) {
        var minecraft = Minecraft.getInstance();

        if (minecraft.level == null) {
            return;
        }

        LOOPS.values().removeIf(Loop::isFinished);
        var loop = LOOPS.get(entityId);

        if (!charging) {
            if (loop != null) {
                loop.release();
            }

            return;
        }

        if (loop != null && !loop.isReleased()) {
            return;
        }

        var entity = minecraft.level.getEntity(entityId);

        if (entity == null) {
            return;
        }

        loop = new Loop(entity);
        LOOPS.put(entityId, loop);
        // Queued, not played: it begins once the charge is full (Quick Charge shortens it). A release before then
        // marks it released, and canPlaySound refuses it when its turn comes.
        var delay = delayTicks >= 0
            ? delayTicks
            : entity instanceof net.minecraft.world.entity.LivingEntity living
                ? HandCasterItem.chargeTicks(living.getMainHandItem(), living)
                : HandCasterItem.CHARGE_TICKS;
        minecraft.getSoundManager().playDelayed(loop, delay);
    }

    private static final class Loop extends AbstractTickableSoundInstance {

        private final Entity shooter;

        private int releaseTicks = -1;

        Loop(Entity shooter) {
            super(PredatorSoundEvents.CASTER_CHARGE_LOOP.get(), SoundSource.PLAYERS, RandomSource.create());
            this.shooter = shooter;
            this.looping = true;
            this.delay = 0;
            this.volume = VOLUME;
            follow();
        }

        void release() {
            if (releaseTicks < 0) {
                releaseTicks = 0;
            }
        }

        boolean isReleased() {
            return releaseTicks >= 0;
        }

        /** Has the sound engine started it (it only ticks once playing)? */
        private boolean started;

        /**
         * Released and faded, or released while still queued (it then never ticks and would sit in the map forever).
         */
        boolean isFinished() {
            return isStopped() || isReleased() && (!started || releaseTicks >= RELEASE_FADE_TICKS);
        }

        private void follow() {
            this.x = shooter.getX();
            this.y = shooter.getEyeY();
            this.z = shooter.getZ();
        }

        /** Checked by the sound engine when the queued loop's turn comes. */
        @Override
        public boolean canPlaySound() {
            return !isReleased() && !shooter.isRemoved();
        }

        @Override
        public void tick() {
            started = true;

            if (shooter.isRemoved()) {
                stop();
                return;
            }

            follow();

            if (releaseTicks >= 0) {
                releaseTicks++;
                this.volume = VOLUME * Math.max(0.0F, 1.0F - (float) releaseTicks / RELEASE_FADE_TICKS);

                if (releaseTicks >= RELEASE_FADE_TICKS) {
                    stop();
                }
            }
        }
    }
}
