package com.predator.client.vision;

import com.predator.common.gameplay.effect.PredatorMud;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;

/**
 * Packs a creature's heat into the material-ID byte the thermal shader reads: the tier (from {@code avp_predator:heat/}
 * entity tags) in the low nibble, and a size step 1-15 (from the bounding box, or {@code heat/size} tags) in the high
 * nibble. 0 in the high nibble means "nothing pushed" and reads as a large body. State triggers (burning, a swelling
 * creeper) shift the tier, by default to {@link #BURNING}. A mob in no tier reads at ambient, which is deliberate.
 */
public final class PredatorHeatMaterials {

    /** Large mammal body heat, the hottest ordinary signature. Tier 3, +0.55. */
    public static final int WARM_BLOODED_LARGE = 3;

    /** Ordinary mammal and bird warmth. Tier 1, +0.45. */
    public static final int WARM_BLOODED = 1;

    /** Small-bodied warmth: less mass, less signature. Tier 2, +0.30. */
    public static final int WARM_BLOODED_SMALL = 2;

    /** Not warm-blooded, not dead: a faint reading rather than none. Tier 5, +0.25. */
    public static final int COLD_BLOODED = 5;

    /** The faintest reading there is. Tier 4, +0.20, below {@link #COLD_BLOODED}. */
    public static final int COLD_BLOODED_AQUATIC = 4;

    /** Made of fire. Tier 6, +1.10, past the top of the gradient, so these read white-hot. */
    public static final int BURNING = 6;

    /**
     * Size at or below which a body counts as fully small, in blocks. Measured as {@code max(width, height)}: by width
     * alone a player (0.6 wide) would count as small.
     */
    private static final float SIZE_SMALL = 0.7F;

    /** Size at or above which a body counts as fully large, in blocks. */
    private static final float SIZE_LARGE = 1.4F;

    /** Tier names as they appear in {@code heat/state_shift/<trigger>/<tier>} paths, indexed by tier value. */
    private static final String[] TIER_NAMES = {
        "ambient",
        "warm_blooded",
        "warm_blooded_small",
        "warm_blooded_large",
        "cold_blooded_aquatic",
        "cold_blooded",
        "burning"
    };

    private PredatorHeatMaterials() {
        throw new UnsupportedOperationException();
    }

    /**
     * @return the packed material ID (tier low nibble, size step high nibble), or 0 when it has no thermal signature
     */
    public static int materialIdFor(Entity entity) {
        var tier = tierFor(entity);

        if (tier == 0) {
            // Ambient: no band and no bonus, so the size dial has nothing to act on.
            return 0;
        }

        return tier | (sizeStepFor(entity) << 4);
    }

    /** The heat tier alone, before packing. State triggers are checked first and override the entity's own tier. */
    private static int tierFor(Entity entity) {
        // Mud is a thermal cloak and wins over everything. The classification already hides the mob; zeroing the ID
        // too keeps it hidden in every shader branch.
        if (entity instanceof LivingEntity living && PredatorMud.isMuddy(living)) {
            return 0;
        }

        // An engaged cloak blocks thermal (it still shows on EM, which the classification handles). Zeroed for the
        // same reason as mud.
        if (entity instanceof LivingEntity concealedCheck && com.predator.common.gameplay.cloak.PredatorCloak.isConcealed(concealedCheck)) {
            return 0;
        }

        // Anything alight, such as a burning arrow or mob. Goes cold when it stops.
        if (entity.isOnFire()) {
            return stateShiftTier(entity, "on_fire");
        }

        // A creeper reads as nothing until it swells; that is thermal's only warning. Any Creeper subclass counts.
        if (entity instanceof Creeper creeper && creeper.getSwelling(0.0F) > 0.0F) {
            return stateShiftTier(entity, "swelling");
        }

        // A ghast is a gasbag until it lights one. isCharging is synced for the red-eyes model, so it is free to read.
        if (entity instanceof Ghast ghast && ghast.isCharging()) {
            return stateShiftTier(entity, "charging");
        }

        // Players are not in a tag: they are the fixed reference the rest of the scale is judged against.
        if (entity instanceof Player) {
            return WARM_BLOODED_LARGE;
        }

        var type = entity.getType();

        if (type.is(PredatorEntityTypeTags.HEAT_BURNING)) {
            return BURNING;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_WARM_BLOODED_LARGE)) {
            return WARM_BLOODED_LARGE;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_WARM_BLOODED)) {
            return WARM_BLOODED;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_WARM_BLOODED_SMALL)) {
            return WARM_BLOODED_SMALL;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_COLD_BLOODED)) {
            return COLD_BLOODED;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_COLD_BLOODED_AQUATIC)) {
            return COLD_BLOODED_AQUATIC;
        }

        return 0;
    }

    /**
     * Which tier a triggered mob shifts to: {@link #BURNING} unless a {@code heat/state_shift/<trigger>/<tier>} tag
     * says otherwise. Only runs while a trigger is firing.
     */
    private static int stateShiftTier(Entity entity, String trigger) {
        var type = entity.getType();

        for (var tier = 0; tier < TIER_NAMES.length; tier++) {
            if (type.is(PredatorEntityTypeTags.heatStateShift(trigger, TIER_NAMES[tier]))) {
                return tier;
            }
        }

        return BURNING;
    }

    /**
     * 1-15, how large this body reads: 15 is a cow or a player, 1 a chicken with a much gentler falloff. Never 0, which
     * means "nothing was pushed".
     */
    private static int sizeStepFor(Entity entity) {
        var factor = sizeFactorFor(entity);

        return 1 + Math.round(factor * 14.0F);
    }

    /** 0 fully small, 1 fully large. Tag overrides first, then the live bounding box. */
    private static float sizeFactorFor(Entity entity) {
        var type = entity.getType();

        if (type.is(PredatorEntityTypeTags.HEAT_SIZE_TINY)) {
            return 0.0F;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_SIZE_SMALL)) {
            return 1.0F / 3.0F;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_SIZE_MEDIUM)) {
            return 2.0F / 3.0F;
        }

        if (type.is(PredatorEntityTypeTags.HEAT_SIZE_LARGE)) {
            return 1.0F;
        }

        var largest = Math.max(entity.getBbWidth(), entity.getBbHeight());

        return Math.max(0.0F, Math.min(1.0F, (largest - SIZE_SMALL) / (SIZE_LARGE - SIZE_SMALL)));
    }
}
