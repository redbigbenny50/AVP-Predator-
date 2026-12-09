package com.predator.common.gameplay.entity.living.yautja.animation;

/**
 * The one-shot attack clips and their combo order. Attacks are decided on the server but clips play on the client, and
 * unlike locomotion an attack cannot be inferred client-side, so the server writes it to synched data. Yautja pairs it
 * with a sequence counter so two identical attacks in a row still replay.
 */
public enum YautjaAttackAnimation {

    /** Nothing playing. The initial value, never dispatched. */
    NONE("", 0.0F),

    /** {@code attack.melee.slash}, a diagonal slash: the combo's opening blows. */
    SLASH("attack.melee.slash", 1.0F),

    /** {@code attack.melee.stab}, wrist blades driven in: the combo's finisher, ignoring 10% of armour. */
    STAB("attack.melee.stab", 1.0F),

    /** {@code attack.melee.bare}, an off-hand punch: the weakest step, a beat between combos. */
    BARE("attack.melee.bare", 0.75F),

    /**
     * {@code attack.melee.weapon}, a swing with a sword or axe in hand. Replaces the whole combo, since the combo clips
     * animate wrist blades.
     */
    WEAPON("attack.melee.weapon", 1.0F),

    /** {@code attack.throw.shuriken}: reaching into the belt and throwing. */
    THROW_SHURIKEN("attack.throw.shuriken", 0.0F),

    /** {@code attack.throw.smartdisc}: the same reach, thrown flat. */
    THROW_SMARTDISC("attack.throw.smartdisc", 0.0F),

    /** Combi stick sweep. Two of these then a stab. */
    SPEAR_SWIPE("attack.spear.swipe", 1.0F),

    /** Combi stick thrust: the spear combo's finisher, with knockback that resets the distance. */
    SPEAR_STAB("attack.spear.stab", 1.15F),

    SPEAR_THROW("attack.spear.throw", 1.0F),

    /** Zero damage: the gauntlet fires, and whatever it launches carries the damage. */
    WRIST_AIM("attack.wrist.aim", 0.0F),

    WRIST_FIRE("attack.wrist.fire", 0.0F),

    /**
     * The battleaxe's three swings in combo order: horizontal, left diagonal, right diagonal. Multiplier 1.0, since the
     * axe's weight is already in the yautja's weapon damage.
     */
    BATTLEAXE_HORIZONTAL("attack.battleaxe.horizontal", 1.0F),

    BATTLEAXE_LEFT("attack.battleaxe.leftdiagonal", 1.0F),

    BATTLEAXE_RIGHT("attack.battleaxe.rightdiagonal", 1.0F),

    /** The ground slam. Its damage is applied by BattleaxeSlam, not by this multiplier. */
    BATTLEAXE_SLAM("specialattack.battleaxe.downwardslam", 0.0F),

    /**
     * {@code attack.swim}: every swimming yautja's melee, armed or not, at full weapon damage. Kept last so no other
     * clip's ordinal (the synced attack id) moves.
     */
    SWIM("attack.swim", 1.0F);

    /** The melee combo, cycling: two slashes, the armour-piercing stab, then the off-hand punch. */
    private static final YautjaAttackAnimation[] MELEE_COMBO = { SLASH, SLASH, STAB, BARE };

    /** The combi stick combo: two swipes then the knockback stab, so every cycle resets the distance. */
    private static final YautjaAttackAnimation[] SPEAR_COMBO = { SPEAR_SWIPE, SPEAR_SWIPE, SPEAR_STAB };

    private static final YautjaAttackAnimation[] BY_ID = values();

    private final String clip;

    private final float damageMultiplier;

    YautjaAttackAnimation(String clip, float damageMultiplier) {
        this.clip = clip;
        this.damageMultiplier = damageMultiplier;
    }

    public static YautjaAttackAnimation meleeStep(int step) {
        return MELEE_COMBO[Math.floorMod(step, MELEE_COMBO.length)];
    }

    private static final YautjaAttackAnimation[] BATTLEAXE_COMBO = {
        BATTLEAXE_HORIZONTAL,
        BATTLEAXE_LEFT,
        BATTLEAXE_RIGHT
    };

    /** {@return the battleaxe swing for this step of the combo} */
    public static YautjaAttackAnimation battleaxeStep(int step) {
        return BATTLEAXE_COMBO[Math.floorMod(step, BATTLEAXE_COMBO.length)];
    }

    public static YautjaAttackAnimation spearStep(int step) {
        return SPEAR_COMBO[Math.floorMod(step, SPEAR_COMBO.length)];
    }

    public static YautjaAttackAnimation byId(int id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : NONE;
    }

    public String clip() {
        return clip;
    }

    /** Scales the attack-damage attribute for this step. */
    public float damageMultiplier() {
        return damageMultiplier;
    }

    /** {@return the fraction of the target's armour this step ignores} */
    public float armourPiercing() {
        return this == STAB ? 0.10F : 0.0F;
    }

    /**
     * Playback speed for this clip: spear stab and throw 0.5, combo steps 0.8, battleaxe swings 0.85, heavy single
     * blows (weapon swing, throws, slam) 0.65, everything else 1.0. Slowing a clip moves its impact frame, so
     * {@link #impactTicks()} is derived from this.
     */
    public float playbackSpeed() {
        return switch (this) {
            case SPEAR_STAB, SPEAR_THROW -> SPEAR_SPEED;
            case BARE, SLASH, STAB, SPEAR_SWIPE -> COMBO_SPEED;
            case BATTLEAXE_HORIZONTAL, BATTLEAXE_LEFT, BATTLEAXE_RIGHT -> BATTLEAXE_SPEED;
            case WEAPON, THROW_SHURIKEN, THROW_SMARTDISC, BATTLEAXE_SLAM -> HEAVY_SPEED;
            default -> 1.0F;
        };
    }

    /**
     * Ticks from the clip's start to the moment it connects or lets go, at its playback speed. Each value is read from
     * the clip's keyframes (seconds at normal speed), at the arm's fastest movement toward the target. Zero means frame
     * 0, only for the instant wrist shots.
     */
    public int impactTicks() {
        var seconds = switch (this) {
            case BARE, STAB -> 0.25F;
            case WEAPON -> 0.32F;
            case SLASH -> 0.30F;
            case SPEAR_SWIPE -> 0.45F;
            case SPEAR_STAB -> 0.42F;
            case SPEAR_THROW -> 0.75F;
            case BATTLEAXE_HORIZONTAL -> 0.46F;
            case BATTLEAXE_LEFT -> 0.44F;
            case BATTLEAXE_RIGHT -> 0.30F;
            case BATTLEAXE_SLAM -> 0.54F;
            case THROW_SHURIKEN -> 0.48F;
            case THROW_SMARTDISC -> 0.40F;
            // attack.swim: the right arm comes down from overhead between 0 and 0.29 s.
            case SWIM -> 0.29F;
            default -> 0.0F;
        };

        return Math.round(seconds * 20.0F / playbackSpeed());
    }

    private static final float SPEAR_SPEED = 0.5F;

    private static final float COMBO_SPEED = 0.8F;

    private static final float BATTLEAXE_SPEED = 0.85F;

    private static final float HEAVY_SPEED = 0.65F;

    /**
     * {@return the knockback this attack applies, in vanilla knockback units} Only the spear stab has any; more would
     * shove targets out of the yautja's own reach.
     */
    public float knockback() {
        return this == SPEAR_STAB ? 0.9F : 0.0F;
    }

    public boolean isMelee() {
        return this == SLASH || this == STAB || this == BARE || this == SPEAR_SWIPE || this == SPEAR_STAB;
    }
}
