package com.predator.common.gameplay.net;

/**
 * The net state a mob carries on itself, in its own NBT and driven from its own tick: it survives restarts and
 * unloading, and any number of netted mobs costs nothing extra. {@code MixinMob_NettedHold} implements this on every
 * {@code Mob}.
 */
public interface NettedMob {

    boolean avp_predator$isNetted();

    void avp_predator$setNetted(boolean netted);

    /** {@return whether the net has closed for good: no more escape rolls} */
    boolean avp_predator$isCaptured();

    void avp_predator$setCaptured(boolean captured);

    int avp_predator$getFailedRolls();

    void avp_predator$setFailedRolls(int rolls);

    /** Game time of the next struggle/roll. Absolute, so it survives a reload. */
    long avp_predator$getNextRollTime();

    void avp_predator$setNextRollTime(long time);
}
