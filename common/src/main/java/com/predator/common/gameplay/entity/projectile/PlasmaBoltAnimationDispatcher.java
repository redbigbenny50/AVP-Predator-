package com.predator.common.gameplay.entity.projectile;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;

/**
 * Plays the bolt's one clip. {@code bolt.fire} is the model's transform, not decoration: it scales {@code root} to 0.3
 * and offsets {@code gBolt} by -27 on Y, so the bolt is about 0.6 blocks long and sits on the muzzle. Kept as a clip
 * because that is how it was authored, so a Blockbench re-export keeps working.
 */
public class PlasmaBoltAnimationDispatcher {

    /** Its own track name; the bolt shares no rig with anything else. */
    public static final String BOLT_CONTROLLER_NAME = "bolt";

    public static final String FIRE_ANIMATION_NAME = "bolt.fire";

    private static final AzCommand<PlasmaBoltProjectile> FIRE = AzCommand.<PlasmaBoltProjectile>idempotent()
        .play(
            AzTarget.track(BOLT_CONTROLLER_NAME),
            FIRE_ANIMATION_NAME,
            AzPlayBehaviors.LOOP
        )
        .build();

    private final PlasmaBoltProjectile bolt;

    public PlasmaBoltAnimationDispatcher(PlasmaBoltProjectile bolt) {
        this.bolt = bolt;
    }

    public void fire() {
        if (!bolt.level().isClientSide) {
            return;
        }

        FIRE.dispatchForEntity(bolt);
    }
}
