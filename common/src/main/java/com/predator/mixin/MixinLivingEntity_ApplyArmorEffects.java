package com.predator.mixin;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_ApplyArmorEffects extends Entity {

    protected MixinLivingEntity_ApplyArmorEffects(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(at = @At("HEAD"), method = "tick")
    public void tick(CallbackInfo callbackInfo) {
        var self = LivingEntity.class.cast(this);

        // Server only (effects sync on their own), and the cheap empty-helmet test first: this runs for every living
        // thing, every tick.
        if (self.level().isClientSide || self.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()) {
            return;
        }

        if (isWearingFullPredatorArmor(self)) {
            avp_predator$keep(self, MobEffects.JUMP);
            avp_predator$keep(self, MobEffects.DAMAGE_BOOST);
        }
    }

    /**
     * Topped up only when nearly out, not every tick, to avoid an effect update packet per tick. A stronger or longer
     * one from elsewhere (a potion) is left alone. Lapses within a second of a piece coming off.
     */
    @Unique
    private static void avp_predator$keep(LivingEntity self, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        var current = self.getEffect(effect);

        if (current == null || current.getAmplifier() <= 0 && current.endsWithin(5)) {
            self.addEffect(new MobEffectInstance(effect, 20, 0, true, false, true));
        }
    }

    @Unique
    private boolean isWearingFullPredatorArmor(LivingEntity self) {
        return BLibEntityPredicates.hasFullArmorSetMatching(self, (itemStack -> itemStack.is(PredatorItemTags.PREDATOR_ARMORS)));
    }
}
