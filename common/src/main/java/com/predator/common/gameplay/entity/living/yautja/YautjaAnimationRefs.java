package com.predator.common.gameplay.entity.living.yautja;

public class YautjaAnimationRefs {

    public static final String FULL_BODY_CONTROLLER_NAME = "full_body";

    // -----------------------------------------------------------------------------------------------------------
    // Locomotion, on the full body track. These animate the arms and legs, so YautjaAnimator has no procedural swing.
    // -----------------------------------------------------------------------------------------------------------

    /** 7.24s loop, long and slow so it reads as a hunter waiting. */
    public static final String IDLE_ANIMATION_NAME = "idle";

    /** 1.44s loop. */
    public static final String WALK_ANIMATION_NAME = "walk";

    /** 0.72s loop, twice the walk cadence. */
    public static final String RUN_ANIMATION_NAME = "run";

    /**
     * 2.88s loop, authored as a surface stroke with the head kept level. Underwater the model is also pitched to its
     * travel direction ({@code YautjaAnimator.applySwimPitch}).
     */
    public static final String SWIM_ANIMATION_NAME = "swim";

    /**
     * 0.72s loop, the run's cadence with a shorter reach (arms swing 15 degrees against the quick climb's 45). Authored
     * facing the wall, so the body only needs its normal yaw.
     */
    public static final String CLIMB_SLOW_ANIMATION_NAME = "climb.normal";

    /** 0.72s loop, three times the arm reach of the slow climb. */
    public static final String CLIMB_FAST_ANIMATION_NAME = "climb.quick";

    /** Holding on to a wall without climbing, such as while firing at something behind it. */
    public static final String CLIMB_IDLE_LEFT_ANIMATION_NAME = "climb.idleleft";

    public static final String CLIMB_IDLE_RIGHT_ANIMATION_NAME = "climb.idleright";

    /** 0.4s, holds its last frame so the pose lasts through the whole arc. */
    public static final String JUMP_ANIMATION_NAME = "jump";

    /** 0.5s, holds its last frame. */
    public static final String LAND_ANIMATION_NAME = "land";

    /** 0.96s loop, authored low to the ground. */
    public static final String CRAWL_ANIMATION_NAME = "crawl";

    /**
     * The unmasked roar, played once when the mask breaks (the helmet is already gone by then). A wrong clip name fails
     * silently: the yautja just stands still.
     */
    public static final String ROAR_ANIMATION_NAME = "roar.maskless";

    /** Unused so far; kept for a future taunt or challenge roar. */
    public static final String ROAR_MASKED_ANIMATION_NAME = "roar.masked";

    /** The combi stick telescoping out on the yautja's body. Pairs with the ITEM's own {@code combi.open}. */
    public static final String SPEAR_OPEN_ANIMATION_NAME = "attack.spear.open";

    public static final String SPEAR_CLOSE_ANIMATION_NAME = "attack.spear.close";

    public static final String SPEAR_SWIPE_ANIMATION_NAME = "attack.spear.swipe";

    public static final String SPEAR_STAB_ANIMATION_NAME = "attack.spear.stab";

    public static final String SPEAR_THROW_ANIMATION_NAME = "attack.spear.throw";

    /** Gauntlet: the aim is held while lining a shot up, the fire is the release. */
    public static final String WRIST_AIM_ANIMATION_NAME = "attack.wrist.aim";

    public static final String WRIST_FIRE_ANIMATION_NAME = "attack.wrist.fire";

    /** 1s, plays once — the dodge roll. */
    public static final String DODGE_ANIMATION_NAME = "evade.roll";

    /** Raising the bow. Holds its last frame, so the yautja stays at the ready between shots. */
    public static final String BOW_READY_ANIMATION_NAME = "attack.bow.ready";

    /** Loosing an arrow. Plays once, 0.75s. */
    public static final String BOW_SHOOT_ANIMATION_NAME = "attack.bow.shoot";

    /** Lowering the bow when the shooting is done. */
    public static final String BOW_PUTAWAY_ANIMATION_NAME = "attack.bow.putaway";

    /**
     * The attack track, separate from the body and caster tracks so a yautja can swing while walking: the swing takes
     * the arms for its duration and hands them back.
     */
    public static final String ATTACK_CONTROLLER_NAME = "attack";

    /**
     * The caster's own track, layered over {@link #FULL_BODY_CONTROLLER_NAME}. Safe because {@code caster.*} clips only
     * animate {@code gCasterMount}, {@code gCasterArm} and {@code gCaster}; no other clip may touch a {@code gCaster*}
     * bone.
     */
    public static final String CASTER_CONTROLLER_NAME = "caster";

    /** Stowed on the back, looping. */
    public static final String CASTER_IDLE_ANIMATION_NAME = "caster.idle";

    /** Idle into ready: 0.5s, holds its last frame. */
    public static final String CASTER_AIM_ANIMATION_NAME = "caster.aim";

    /** The loop it charges and fires from. */
    public static final String CASTER_READY_ANIMATION_NAME = "caster.ready";

    /** The shot itself: 0.375s, plays once. */
    public static final String CASTER_SHOOT_ANIMATION_NAME = "caster.shoot";

    /** Ready back into idle: 0.5s, holds its last frame. */
    public static final String CASTER_DISARM_ANIMATION_NAME = "caster.disarm";
}
