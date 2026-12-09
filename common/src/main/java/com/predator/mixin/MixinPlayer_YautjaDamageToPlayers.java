package com.predator.mixin;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Yautja hit players 20% softer than anything else. Every yautja damage to a player ends in Player.hurt with the yautja
 * as the source entity (thrown and fired projectiles included), so this one check covers every weapon. Applied at the
 * head of hurt, before difficulty scaling and armour.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_YautjaDamageToPlayers {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float avp_predator$softenYautjaDamage(float amount, DamageSource source, float original) {
        return source.getEntity() instanceof Yautja ? amount * Yautja.DAMAGE_TO_PLAYERS_MULTIPLIER : amount;
    }
}
