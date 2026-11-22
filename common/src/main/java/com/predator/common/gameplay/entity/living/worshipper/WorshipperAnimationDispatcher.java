package com.predator.common.gameplay.entity.living.worshipper;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;

/**
 * Nov 8 - plays the worshipper clips (animations/entity/worshipper.animation.json). Client side only, like the yautja's
 * dispatcher: the entity calls it from its client tick. Two tracks - the loop the body is in (idle / walk, or the
 * warrior's ready versions), and the action played over it (the spear combo, the throw, the sword, the bow draw).
 */
public class WorshipperAnimationDispatcher {

    public static final String BASE_TRACK = "base";

    public static final String ACTION_TRACK = "action";

    private static AzCommand<WorshipperEntity> loop(String clip) {
        return AzCommand.<WorshipperEntity>idempotent().play(AzTarget.track(BASE_TRACK), clip, AzPlayBehaviors.LOOP).build();
    }

    private static AzCommand<WorshipperEntity> once(String clip) {
        return AzCommand.<WorshipperEntity>replay().play(AzTarget.track(ACTION_TRACK), clip, AzPlayBehaviors.PLAY_ONCE).build();
    }

    private static final AzCommand<WorshipperEntity> IDLE = loop("idle");

    private static final AzCommand<WorshipperEntity> WALK = loop("walk");

    private static final AzCommand<WorshipperEntity> WARRIOR_IDLE = loop("warrior.idle");

    private static final AzCommand<WorshipperEntity> WARRIOR_WALK = loop("warrior.walk");

    private static final AzCommand<WorshipperEntity> SWIPE = once("attack.spear.swipe");

    private static final AzCommand<WorshipperEntity> STAB = once("attack.spear.stab");

    private static final AzCommand<WorshipperEntity> THROW = once("attack.spear.throw");

    private static final AzCommand<WorshipperEntity> SWORD = once("attack.sword");

    private static final AzCommand<WorshipperEntity> AIM =
        AzCommand.<WorshipperEntity>idempotent().play(AzTarget.track(ACTION_TRACK), "bow.aim", AzPlayBehaviors.LOOP).build();

    private static final AzCommand<WorshipperEntity> STOP_ACTION = AzCommand.<WorshipperEntity>idempotent()
        .cancel(AzTarget.track(ACTION_TRACK))
        .build();

    private final WorshipperEntity worshipper;

    private boolean aiming;

    public WorshipperAnimationDispatcher(WorshipperEntity worshipper) {
        this.worshipper = worshipper;
    }

    public void idle() {
        IDLE.dispatchForEntity(worshipper);
    }

    public void walk() {
        WALK.dispatchForEntity(worshipper);
    }

    public void warriorIdle() {
        WARRIOR_IDLE.dispatchForEntity(worshipper);
    }

    public void warriorWalk() {
        WARRIOR_WALK.dispatchForEntity(worshipper);
    }

    public void aim(boolean now) {
        if (now && !aiming) {
            AIM.dispatchForEntity(worshipper);
        } else if (!now && aiming) {
            STOP_ACTION.dispatchForEntity(worshipper);
        }
        aiming = now;
    }

    public void attack(int clip) {
        switch (clip) {
            case WorshipperEntity.CLIP_SWIPE -> SWIPE.dispatchForEntity(worshipper);
            case WorshipperEntity.CLIP_STAB -> STAB.dispatchForEntity(worshipper);
            case WorshipperEntity.CLIP_THROW -> THROW.dispatchForEntity(worshipper);
            case WorshipperEntity.CLIP_SWORD -> SWORD.dispatchForEntity(worshipper);
            default -> {}
        }
    }
}
