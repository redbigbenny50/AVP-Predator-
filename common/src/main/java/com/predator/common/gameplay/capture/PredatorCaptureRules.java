package com.predator.common.gameplay.capture;

import com.blib.api.common.capture.v1.CaptureRules;
import com.blib.api.common.capture.v1.FreezeRules;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.shackle.Shackles;
import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.world.entity.Mob;

/**
 * Nov 30 - avp_predator's part of BLib's shared capture and freeze rules. [stated]
 * <ul>
 * <li>"make it so only the shackles can catch yautja make the others say 'this binding is too weak'" - a lead, capture
 * cord or capture chain on a yautja that isn't shackled is refused with "This binding is too weak". On a shackled one
 * they are allowed, to move it (BLib lets any hold onto a mob that is already held). [stated] "leads, cords, and chains
 * still attach to frozen yautja ... without a shackle" - a frozen yautja takes any of them, at any health. When it
 * thaws they come off unless it is shackled (Yautja.checkThaw).</li>
 * <li>The shackles catch a yautja at 15% health or under ("raise the capture from 10% to 15% health with only boots").
 * Otherwise: "This yautja hasn't been weakened".</li>
 * <li>"hunters and champions cant be caught because champions are hunters just a different type. also they cant be
 * frozen solid. they take damage from the cold but they dont fully freeze." - "This yautja cannot be caught".</li>
 * <li>"a yautja that is frozen can be captured and moved at any health" - and breaks out if it thaws above 15%
 * (Yautja.checkThaw).</li>
 * <li>Cryo freezes a yautja at 15% or under, to match ("Move to 15%").</li>
 * <li>The shackles are a binding, so a thawing yautja breaks out of them too.</li>
 * </ul>
 */
public final class PredatorCaptureRules {

    public static final String HUNTER_KEY = "message.avp_predator.shackles.yautja_hunter";

    public static final String WEAK_KEY = "message.avp_predator.shackles.yautja_weak";

    public static final String TOO_WEAK_BINDING_KEY = "message.avp_predator.capture.binding_too_weak";

    private PredatorCaptureRules() {}

    public static void register() {
        CaptureRules.register((mob, tool) -> {
            if (!(mob instanceof Yautja yautja)) {
                return null;
            }

            if (yautja.isUncatchable()) {
                return HUNTER_KEY;
            }

            // Frozen solid: anything can take hold of it, at any health.
            if (FreezeRules.isFrozen(yautja)) {
                return null;
            }

            if (!CaptureRules.TOOL_SHACKLES.equals(tool)) {
                return TOO_WEAK_BINDING_KEY;
            }

            if (yautja.isWeakenedForCapture()) {
                return null;
            }

            return WEAK_KEY;
        });

        CaptureRules.registerBinding(new CaptureRules.Binding() {

            @Override
            public boolean holds(Mob mob) {
                return Shackles.isShackled(mob);
            }

            @Override
            public void breakOut(Mob mob) {
                Shackles.release(mob, null);
            }
        });

        FreezeRules.registerSolidImmunity(entity -> entity instanceof Yautja yautja && yautja.isUncatchable());
        FreezeRules.registerHealthFraction(entity -> entity instanceof Yautja ? Yautja.CAPTURE_HEALTH : null);
        // The freeze grenade's own stand-in, used when avp_human is not installed.
        FreezeRules.registerFrozenCheck(entity -> entity.hasEffect(PredatorMobEffects.getFrozenSolidHolder()));
    }
}
