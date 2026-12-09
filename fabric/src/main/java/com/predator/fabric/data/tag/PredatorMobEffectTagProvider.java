package com.predator.fabric.data.tag;

import com.blib.api.common.tag.v1.BLibMobEffectTags;
import com.predator.common.registry.init.PredatorMobEffects;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;

import java.util.concurrent.CompletableFuture;

/**
 * Mob-effect tags from AVP-Predator: the mud cloak is in {@link BLibMobEffectTags#MILK_IMMUNE} (water washes mud off,
 * milk does not) and {@link BLibMobEffectTags#NO_PARTICLES} (a particle swirl would defeat the cloak).
 */
public class PredatorMobEffectTagProvider extends FabricTagProvider<MobEffect> {

    public PredatorMobEffectTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, Registries.MOB_EFFECT, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        addMilkImmune();
        addNoParticles();
    }

    private void addMilkImmune() {
        getOrCreateTagBuilder(BLibMobEffectTags.MILK_IMMUNE)
            .add(PredatorMobEffects.getMudHolder().unwrapKey().orElseThrow());
    }

    private void addNoParticles() {
        getOrCreateTagBuilder(BLibMobEffectTags.NO_PARTICLES)
            .add(PredatorMobEffects.getMudHolder().unwrapKey().orElseThrow());
    }
}
