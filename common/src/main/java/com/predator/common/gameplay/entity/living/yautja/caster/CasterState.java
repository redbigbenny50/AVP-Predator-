package com.predator.common.gameplay.entity.living.yautja.caster;

/**
 * The five positions of the shoulder plasma caster, one per animation clip.
 * <p>
 * Synced as a byte so the client knows exactly when to play {@code caster.shoot}, a one-shot clip that must not be
 * missed or replayed. The server owns the machine; the client plays the clip on each change.
 *
 * @see com.predator.common.gameplay.entity.living.yautja.goal.YautjaPlasmaCasterGoal
 */
public enum CasterState {

    /** Stowed on the back. {@code caster.idle}, looping. */
    STOWED,

    /** Swinging up over the shoulder. {@code caster.aim}, held on the last frame. */
    DEPLOYING,

    /** Up and tracking, charging between shots. {@code caster.ready}, looping. */
    READY,

    /** The bolt leaves on the first tick of this state. {@code caster.shoot}, once. */
    FIRING,

    /** Folding back down. {@code caster.disarm}, held on the last frame. */
    DISARMING;

    private static final CasterState[] BY_ID = values();

    public static CasterState byId(byte id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : STOWED;
    }

    public byte id() {
        return (byte) ordinal();
    }

    /**
     * {@return whether the caster is off the back}
     * <p>
     * The cloak reads this: a deployed caster means the yautja has shown itself, so the cloak must not come back on.
     */
    public boolean isDeployed() {
        return this != STOWED;
    }
}
