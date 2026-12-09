package com.predator.mixin;

import com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Plasma caster bolts count only 20% of armour and none of the toughness; against players, 50% of each. Uses vanilla's
 * armour formula, so armour still wears down, and Protection still applies afterwards. Yautja override this step with
 * their tier armour; the veritanium arrow's full bypass is a separate mixin.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_PlasmaArmor {

    private static final float ARMOR_COUNTED = 0.2F;

    private static final float TOUGHNESS_COUNTED = 0.0F;

    private static final float PLAYER_ARMOR_COUNTED = 0.5F;

    private static final float PLAYER_TOUGHNESS_COUNTED = 0.5F;

    @Shadow
    protected abstract void hurtArmor(DamageSource source, float amount);

    @Shadow
    public abstract int getArmorValue();

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void avp_predator$plasmaPiercesArmor(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (!(source.getDirectEntity() instanceof PlasmaBoltProjectile) || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        var self = (LivingEntity) (Object) this;
        hurtArmor(source, amount);
        var player = self instanceof net.minecraft.world.entity.player.Player;
        var armor = getArmorValue() * (player ? PLAYER_ARMOR_COUNTED : ARMOR_COUNTED);
        var toughness = (float) self.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS)
            * (player ? PLAYER_TOUGHNESS_COUNTED : TOUGHNESS_COUNTED);
        cir.setReturnValue(CombatRules.getDamageAfterAbsorb(self, amount, source, armor, toughness));
    }
}
