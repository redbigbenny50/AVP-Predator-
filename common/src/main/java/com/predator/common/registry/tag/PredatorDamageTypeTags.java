package com.predator.common.registry.tag;

import com.predator.PredatorResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

public class PredatorDamageTypeTags {

    /**
     * Damage types that never count toward the cloak's four-heart break threshold: the field shorts on impacts, not
     * attrition (starvation, poison, wither, drowning). A tag so modpacks can decide for their own damage sources.
     */
    public static final TagKey<DamageType> CLOAK_IGNORES = create("cloak_ignores");

    private static TagKey<DamageType> create(String path) {
        return TagKey.create(Registries.DAMAGE_TYPE, PredatorResources.location(path));
    }

    private PredatorDamageTypeTags() {
        throw new UnsupportedOperationException();
    }
}
