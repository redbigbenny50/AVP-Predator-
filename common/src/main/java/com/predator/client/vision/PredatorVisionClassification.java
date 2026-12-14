package com.predator.client.vision;

import com.predator.common.gameplay.cloak.PredatorCloak;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.gameplay.effect.PredatorMud;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Classifies an entity for the vision post-effect, per mode. The mixin uses this to decide which background-flag lanes
 * to push (BLib lane A = background under oldMode, lane B = background under newMode) and whether to push the
 * per-bone-light context. During a {@link PredatorVisionTransition} each side of the wipe line can differ, so each lane
 * carries its own decision. Lives outside {@code com.predator.mixin.*} because mixin packages cannot hold classes the
 * mixin code loads.
 */
public final class PredatorVisionClassification {

    public enum Result {
        /**
         * The mode does not classify this entity in either direction (e.g. the mode is
         * {@link PredatorVisionMode#REGULAR}).
         */
        NONE,
        /** The mode treats this entity as a foreground / highlighted entity. */
        VISIBLE,
        /** The mode treats this entity as background - render through the mode's world-coloring branch. */
        BACKGROUND,
    }

    /**
     * Per-mode classification for a single entity. {@code underOld} corresponds to the shader's {@code oldMode} (right
     * of the wipe line during a transition); {@code underNew} corresponds to {@code newMode} (left of the line).
     * Outside a transition the two values are equal.
     */
    public record Classification(
        Result underOld,
        Result underNew
    ) {

        public boolean anyVisible() {
            return underOld == Result.VISIBLE || underNew == Result.VISIBLE;
        }

        public boolean isBackgroundUnderOld() {
            return underOld == Result.BACKGROUND;
        }

        public boolean isBackgroundUnderNew() {
            return underNew == Result.BACKGROUND;
        }

        /** {@code true} when neither mode actively classifies this entity (both REGULAR - no vision running). */
        public boolean isInactive() {
            return underOld == Result.NONE && underNew == Result.NONE;
        }

        /** {@return the shared instance for this pair} Every pair is made once, so classifying allocates nothing. */
        public static Classification of(Result underOld, Result underNew) {
            return ALL_PAIRS[underOld.ordinal() * 3 + underNew.ordinal()];
        }
    }

    /** One record per (old, new) pair, indexed by {@code old.ordinal() * 3 + new.ordinal()}. */
    private static final Classification[] ALL_PAIRS = buildAllPairs();

    private static final Classification INACTIVE = Classification.of(Result.NONE, Result.NONE);

    private static Classification[] buildAllPairs() {
        var results = Result.values();
        var pairs = new Classification[results.length * results.length];

        for (var old : results) {
            for (var next : results) {
                pairs[old.ordinal() * results.length + next.ordinal()] = new Classification(old, next);
            }
        }

        return pairs;
    }

    private PredatorVisionClassification() {
        throw new UnsupportedOperationException();
    }

    /**
     * Classify {@code entity} under the active old/new modes. Outside a transition both halves use the helmet's current
     * mode; inside one they use {@link PredatorVisionTransition#oldMode()} and
     * {@link PredatorVisionTransition#newMode()}, matching the uniforms the shader gets from
     * {@link PredatorVisionPostEffects}.
     */
    public static Classification classify(LivingEntity entity) {
        var old = activeOldMode();
        var next = activeNewMode();

        // Nothing to sort (no vision shown): the shared inactive result, so no allocation per entity per frame.
        if (!old.classifiesEntities() && !next.classifiesEntities()) {
            return INACTIVE;
        }

        return Classification.of(classifyUnder(old, entity), classifyUnder(next, entity));
    }

    /** {@return whether either side of the view sorts entities (thermal or EM, wipe included)} */
    public static boolean isClassifying() {
        return activeOldMode().classifiesEntities() || activeNewMode().classifiesEntities();
    }

    /**
     * For non-living entities and block entities, which carry no visibility tag: BACKGROUND under any active mode, NONE
     * under REGULAR.
     */
    public static Classification nonLivingClassification() {
        return Classification.of(
            !activeOldMode().classifiesEntities() ? Result.NONE : Result.BACKGROUND,
            !activeNewMode().classifiesEntities() ? Result.NONE : Result.BACKGROUND
        );
    }

    /**
     * @return the {@link PredatorVisionMode} that classifies {@code entity} as visible (used to look up that mode's
     *         hot-tag for the per-bone-light floor), or {@code null} if no active mode considers it visible. Prefers
     *         {@code newMode} when both modes consider the entity visible, since that's the mode the player is
     *         transitioning into.
     */
    public static @Nullable PredatorVisionMode visibleMode(LivingEntity entity) {
        var old = activeOldMode();
        var next = activeNewMode();

        if (isVisibleUnder(next, entity)) {
            return next;
        }

        if (old != next && isVisibleUnder(old, entity)) {
            return old;
        }

        return null;
    }

    /**
     * The mode on the shader's old side: the wipe's old mode during a transition, else the mask's mode. REGULAR when
     * the wearer isn't looking through the mask (third person, spectator, another entity's camera), so the vision
     * mixins do no per-entity work then.
     */
    private static PredatorVisionMode activeOldMode() {
        if (!PredatorVisionAccessor.isLookingThroughMask()) {
            return PredatorVisionMode.REGULAR;
        }

        return PredatorVisionTransition.isActive()
            ? PredatorVisionTransition.oldMode()
            : PredatorVisionAccessor.currentVisionMode();
    }

    /** The mode on the shader's new side; see {@link #activeOldMode()}. */
    private static PredatorVisionMode activeNewMode() {
        if (!PredatorVisionAccessor.isLookingThroughMask()) {
            return PredatorVisionMode.REGULAR;
        }

        return PredatorVisionTransition.isActive()
            ? PredatorVisionTransition.newMode()
            : PredatorVisionAccessor.currentVisionMode();
    }

    private static Result classifyUnder(PredatorVisionMode mode, LivingEntity entity) {
        // Regular and night vision classify nothing.
        if (mode == null || !mode.classifiesEntities()) {
            return Result.NONE;
        }

        // Cloak: an engaged field defeats thermal but radiates under EM, even for a type without the em_visible tag.
        // Checked before the visible-tag gate for that reason.
        if (PredatorCloak.isConcealed(entity)) {
            if (mode == PredatorVisionMode.ELECTROMAGNETIC) {
                return Result.VISIBLE;
            }

            if (mode == PredatorVisionMode.THERMAL) {
                return Result.BACKGROUND;
            }
        }

        if (!isVisibleUnder(mode, entity)) {
            return Result.BACKGROUND;
        }

        // Mud insulates heat: a muddy thermal-tagged mob reads as background in thermal only; other modes are
        // unaffected.
        if (mode == PredatorVisionMode.THERMAL && PredatorMud.isMuddy(entity)) {
            return Result.BACKGROUND;
        }

        return Result.VISIBLE;
    }

    private static boolean isVisibleUnder(PredatorVisionMode mode, LivingEntity entity) {
        var visibleTag = mode.visibleTag();
        return visibleTag != null && entity.getType().is(visibleTag);
    }
}
