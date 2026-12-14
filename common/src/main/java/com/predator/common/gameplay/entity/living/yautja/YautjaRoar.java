package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.registry.init.PredatorMobEffects;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * The roar a yautja gives when its mask comes off ({@code Yautja.checkMask}, below half health): the roar sound plus a
 * short stun on everything nearby, like the queen's scream. The cooldown is mostly theoretical since a mask breaks only
 * once, but stops any future second trigger chain-stunning. {@code YautjaAnimator} already hides the mask bones.
 */
public final class YautjaRoar {

    /** 90 seconds. */
    public static final int COOLDOWN_TICKS = 1800;

    /** Length of the roar.maskless clip in yautja_jungle.animation.json, in seconds at normal speed. */
    private static final double ROAR_CLIP_SECONDS = 1.4;

    /**
     * How long the roar clip runs before the body returns to normal locomotion: the 1.4 s clip played at
     * ROAR_ANIMATION_SPEED (0.5), so 56 ticks. The server and the client both hold the body this long.
     */
    public static final int ROAR_TICKS = (int) Math.round(ROAR_CLIP_SECONDS * 20.0 / YautjaMovement.ROAR_ANIMATION_SPEED);

    /** How long the stun holds: 3 s, a little longer than the 2.8 s roar. */
    private static final int STUN_TICKS = 60;

    /** Blocks. Every living thing except yautja inside this is stunned; half the queen's 32. */
    private static final double RADIUS = 16.0;

    private YautjaRoar() {
        throw new UnsupportedOperationException();
    }

    /** Roars: plays the sound and stuns everything in {@code RADIUS} except other yautja. */
    public static void roar(ServerLevel level, Yautja yautja) {
        level.playSound(
            null,
            yautja.getX(),
            yautja.getY(),
            yautja.getZ(),
            PredatorSoundEvents.YAUTJA_ROAR.get(),
            SoundSource.HOSTILE,
            2.0F,
            1.0F
        );

        var victims = level.getEntitiesOfClass(
            LivingEntity.class,
            yautja.getBoundingBox().inflate(RADIUS),
            candidate -> candidate != yautja
                && candidate.isAlive()
                && !(candidate instanceof Yautja)
        );

        for (var victim : victims) {
            victim.addEffect(
                new MobEffectInstance(
                    PredatorMobEffects.getRoarStunHolder(),
                    STUN_TICKS,
                    0,
                    false,
                    true,
                    true
                )
            );
        }
    }
}
