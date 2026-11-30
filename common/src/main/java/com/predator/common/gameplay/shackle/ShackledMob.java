package com.predator.common.gameplay.shackle;

/** Nov 29 - the shackle state every mob carries (added by MixinMob_ShackledHold). Server side only. */
public interface ShackledMob {

    boolean avp_predator$isShackled();

    void avp_predator$setShackled(boolean shackled);
}
