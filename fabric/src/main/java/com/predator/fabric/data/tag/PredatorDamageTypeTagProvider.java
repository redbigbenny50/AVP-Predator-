package com.predator.fabric.data.tag;

import com.predator.common.registry.init.PredatorDamageTypes;
import com.predator.common.registry.tag.PredatorDamageTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;

import java.util.concurrent.CompletableFuture;

/**
 * Damage type tags: the self-destruct's bypass tags, the acid tag that veritanium animal armour reads, and the damage
 * types that never count toward the cloak's break threshold (attrition such as starving, magic or drowning, as opposed
 * to impacts).
 */
public class PredatorDamageTypeTagProvider extends FabricTagProvider<DamageType> {

    public PredatorDamageTypeTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, Registries.DAMAGE_TYPE, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        // The self-destruct kills outright: nothing soaks it, nothing dodges it, nothing is immune. addOptional because
        // plasma_detonation is hand-written JSON that datagen's registry lookup does not know; it resolves at runtime.
        var plasma = PredatorDamageTypes.PLASMA_DETONATION.location();

        getOrCreateTagBuilder(DamageTypeTags.BYPASSES_ARMOR).addOptional(plasma);
        getOrCreateTagBuilder(DamageTypeTags.BYPASSES_INVULNERABILITY).addOptional(plasma);
        getOrCreateTagBuilder(DamageTypeTags.BYPASSES_EFFECTS).addOptional(plasma);
        getOrCreateTagBuilder(DamageTypeTags.IS_EXPLOSION).addOptional(plasma);

        // Xenomorph acid, which veritanium horse and dog armour keep off the animal. Optional: avp_alien's.
        getOrCreateTagBuilder(net.minecraft.tags.TagKey.create(Registries.DAMAGE_TYPE, com.predator.PredatorResources.location("acid")))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_alien", "acid"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_alien", "acid_spit"));

        getOrCreateTagBuilder(PredatorDamageTypeTags.CLOAK_IGNORES)
            .add(DamageTypes.STARVE)
            .add(DamageTypes.MAGIC)
            .add(DamageTypes.WITHER)
            .add(DamageTypes.DROWN)
            .add(DamageTypes.IN_WALL)
            .add(DamageTypes.CRAMMING)
            .add(DamageTypes.DRY_OUT)
            .add(DamageTypes.OUTSIDE_BORDER)
            .add(DamageTypes.GENERIC_KILL)
            .add(DamageTypes.FELL_OUT_OF_WORLD);
    }
}
