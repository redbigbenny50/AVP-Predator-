package com.predator.common.gameplay.entity.living.yautja;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;

/**
 * Plays the yautja's animation clips; every method is a no-op on the server (Az commands run client side). Locomotion
 * runs on {@code full_body}, attacks and the spear on {@code attack}, the caster on {@code caster}, so they don't fight
 * over bones. {@code walk} and {@code run} set a speed derived from {@link YautjaMovement} or the feet skate. Looping
 * and held poses are {@code idempotent}; one-shot events are {@code replay} so two in a row both play.
 */
public class YautjaAnimationDispatcher {

    private static final AzCommand<Yautja> IDLE = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.IDLE_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> WALK = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.WALK_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.WALK_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> RUN = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.RUN_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.RUN_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> SWIM = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.SWIM_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    /** Replay: a dodge is an event, and two rolls in a row must both play. */
    private static final AzCommand<Yautja> DODGE = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.DODGE_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    /** Idempotent: raising the bow is a state, and re-sending it must not restart the raise. */
    private static final AzCommand<Yautja> BOW_READY = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.BOW_READY_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .build();

    /** Replay: every shot is its own event. */
    private static final AzCommand<Yautja> BOW_SHOOT = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.BOW_SHOOT_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .build();

    private static final AzCommand<Yautja> BOW_PUTAWAY = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.BOW_PUTAWAY_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .build();

    /** Replay: a roar is an event. Plays once. */
    private static final AzCommand<Yautja> ROAR = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.ROAR_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.ROAR_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> CRAWL = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.CRAWL_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> CLIMB_SLOW = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.CLIMB_SLOW_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> CLIMB_FAST = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.CLIMB_FAST_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> CLIMB_IDLE_LEFT = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.CLIMB_IDLE_LEFT_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .build();

    private static final AzCommand<Yautja> CLIMB_IDLE_RIGHT = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.CLIMB_IDLE_RIGHT_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .build();

    private static final AzCommand<Yautja> JUMP = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.JUMP_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> LAND = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaAnimationRefs.LAND_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    /**
     * Plays any one-shot attack clip on the attack track, as {@code replay} so two swings both play. States its speed
     * explicitly: playback speed is a track property, and the spear deploy leaves the track at 0.8.
     */
    public static void playAttack(Yautja yautja, String clip) {
        playAttack(yautja, clip, YautjaMovement.NORMAL_ANIMATION_SPEED);
    }

    /** As above, at a stated speed; for clips deliberately slowed so they can be read. */
    public static void playAttack(Yautja yautja, String clip, double speed) {
        if (!yautja.level().isClientSide) {
            return;
        }

        AzCommand.<Yautja>replay()
            .play(
                AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
                clip,
                AzPlayBehaviors.PLAY_ONCE
            )
            .setSpeed(
                AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
                speed
            )
            .build()
            .dispatchForEntity(yautja);
    }

    private static final AzCommand<Yautja> CASTER_IDLE = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.CASTER_CONTROLLER_NAME),
            YautjaAnimationRefs.CASTER_IDLE_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .build();

    private static final AzCommand<Yautja> CASTER_AIM = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.CASTER_CONTROLLER_NAME),
            YautjaAnimationRefs.CASTER_AIM_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .build();

    private static final AzCommand<Yautja> CASTER_READY = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.CASTER_CONTROLLER_NAME),
            YautjaAnimationRefs.CASTER_READY_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .build();

    private static final AzCommand<Yautja> CASTER_SHOOT = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.CASTER_CONTROLLER_NAME),
            YautjaAnimationRefs.CASTER_SHOOT_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .build();

    private static final AzCommand<Yautja> CASTER_DISARM = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.CASTER_CONTROLLER_NAME),
            YautjaAnimationRefs.CASTER_DISARM_ANIMATION_NAME,
            AzPlayBehaviors.HOLD_ON_LAST_FRAME
        )
        .build();

    private final Yautja yautja;

    public YautjaAnimationDispatcher(Yautja yautja) {
        this.yautja = yautja;
    }

    public void idle() {
        dispatch(IDLE);
    }

    public void walk() {
        dispatch(WALK);
    }

    public void run() {
        dispatch(RUN);
    }

    public void swim() {
        dispatch(SWIM);
    }

    public void dodge() {
        dispatch(DODGE);
    }

    /** One replay command per evade clip, like {@link #DODGE}, at the clip's own speed. */
    private static final java.util.Map<com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip, AzCommand<Yautja>> EVADES =
        buildEvades();

    private static java.util.Map<com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip, AzCommand<Yautja>> buildEvades() {
        var map = new java.util.EnumMap<com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip, AzCommand<Yautja>>(
            com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.class
        );

        for (var clip : com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.values()) {
            map.put(
                clip,
                AzCommand.<Yautja>replay()
                    .play(AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME), clip.clipName(), AzPlayBehaviors.PLAY_ONCE)
                    .setSpeed(AzTarget.track(YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME), clip.speed())
                    .build()
            );
        }

        return map;
    }

    /** Plays one of the evade clips. Client side, from Yautja.dispatchDodgeAnimation. */
    public void evade(com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip clip) {
        dispatch(EVADES.get(clip));
    }

    /** The spear deploy and stow ride the attack track, so the yautja keeps moving while it extends the weapon. */
    private static final AzCommand<Yautja> SPEAR_OPEN = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.SPEAR_OPEN_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaMovement.SPEAR_DEPLOY_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> SPEAR_CLOSE = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.SPEAR_CLOSE_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaMovement.SPEAR_DEPLOY_ANIMATION_SPEED
        )
        .build();

    /** Idempotent and played once: a pose held while lining up, not re-triggered every tick. */
    private static final AzCommand<Yautja> WRIST_AIM = AzCommand.<Yautja>idempotent()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.WRIST_AIM_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    private static final AzCommand<Yautja> WRIST_FIRE = AzCommand.<Yautja>replay()
        .play(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaAnimationRefs.WRIST_FIRE_ANIMATION_NAME,
            AzPlayBehaviors.PLAY_ONCE
        )
        .setSpeed(
            AzTarget.track(YautjaAnimationRefs.ATTACK_CONTROLLER_NAME),
            YautjaMovement.NORMAL_ANIMATION_SPEED
        )
        .build();

    public void spearOpen() {
        dispatch(SPEAR_OPEN);
    }

    public void spearClose() {
        dispatch(SPEAR_CLOSE);
    }

    public void wristAim() {
        dispatch(WRIST_AIM);
    }

    public void wristFire() {
        dispatch(WRIST_FIRE);
    }

    public void bowReady() {
        dispatch(BOW_READY);
    }

    public void bowShoot() {
        dispatch(BOW_SHOOT);
    }

    public void bowPutaway() {
        dispatch(BOW_PUTAWAY);
    }

    public void roar() {
        dispatch(ROAR);
    }

    public void crawl() {
        dispatch(CRAWL);
    }

    public void climbSlow() {
        dispatch(CLIMB_SLOW);
    }

    public void climbIdleLeft() {
        dispatch(CLIMB_IDLE_LEFT);
    }

    public void climbIdleRight() {
        dispatch(CLIMB_IDLE_RIGHT);
    }

    public void climbFast() {
        dispatch(CLIMB_FAST);
    }

    public void jump() {
        dispatch(JUMP);
    }

    public void land() {
        dispatch(LAND);
    }

    public void casterIdle() {
        dispatch(CASTER_IDLE);
    }

    public void casterAim() {
        dispatch(CASTER_AIM);
    }

    public void casterReady() {
        dispatch(CASTER_READY);
    }

    public void casterShoot() {
        dispatch(CASTER_SHOOT);
    }

    public void casterDisarm() {
        dispatch(CASTER_DISARM);
    }

    private void dispatch(AzCommand<Yautja> command) {
        if (!yautja.level().isClientSide) {
            return;
        }

        command.dispatchForEntity(yautja);
    }
}
