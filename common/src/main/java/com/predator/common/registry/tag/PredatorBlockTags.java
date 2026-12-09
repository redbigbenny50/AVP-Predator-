package com.predator.common.registry.tag;

import com.predator.Predator;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class PredatorBlockTags {

    private PredatorBlockTags() {
        throw new UnsupportedOperationException();
    }

    /**
     * Blocks a yautja must never break even though they sit inside its hardness window. Only the hand-picked part:
     * metal, block entities, doors and every avp_human block are refused in code (YautjaPathing.isBlacklisted). Add to
     * it in PredatorBlockTagProvider.
     */
    public static final TagKey<Block> YAUTJA_UNBREAKABLE = TagKey.create(
        Registries.BLOCK,
        Predator.MOD.resources().createLocation("yautja_unbreakable")
    );

    /** Every Wright bed; the worshipper entity finds its bed through this tag. */
    public static final TagKey<Block> WORSHIPPER_BEDS = TagKey.create(
        Registries.BLOCK,
        Predator.MOD.resources().createLocation("worshipper_beds")
    );

    /**
     * Blocks a xenomorph should seek out and break, as it treats a sentry gun (avp_predator lists the placed gauntlet).
     */
    public static final TagKey<Block> XENOMORPH_THREAT_BLOCKS = TagKey.create(
        Registries.BLOCK,
        Predator.MOD.resources().createLocation("xenomorph_threat_blocks")
    );
}
