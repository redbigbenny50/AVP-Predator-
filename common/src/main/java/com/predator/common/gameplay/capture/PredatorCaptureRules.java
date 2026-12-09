package com.predator.common.gameplay.capture;

import com.blib.api.common.capture.v1.CaptureRules;
import com.blib.api.common.capture.v1.FreezeRules;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.shackle.Shackles;
import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.world.entity.Mob;

/**
 * avp_predator's part of BLib's shared capture and freeze rules. Only shackles catch a yautja, at 15% health or under;
 * other bindings are refused as too weak. A frozen yautja takes any binding at any health, and breaks out when it thaws
 * unless shackled (Yautja.checkThaw). Hunters and Champions cannot be caught or frozen solid. Cryo freezes a yautja at
 * the same 15%.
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
