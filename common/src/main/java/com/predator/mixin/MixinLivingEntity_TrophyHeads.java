package com.predator.mixin;

import com.predator.common.gameplay.wright.skull.TrophyHeads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mob heads and Trophy Hunter; the rules live in {@link TrophyHeads}. Runs right after the mob's own loot inside
 * {@code dropAllDeathLoot} on both loaders, so heads respect doMobLoot, join NeoForge's captured drops, and still drop
 * for mobs that override {@code dropCustomDeathLoot} without calling super. Players' heads come through here too.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_TrophyHeads {

    @Shadow
    protected int lastHurtByPlayerTime;

    @Inject(
        method = "dropAllDeathLoot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;dropCustomDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V",
            shift = At.Shift.AFTER
        )
    )
    private void avp_predator$trophyHeads(ServerLevel level, DamageSource source, CallbackInfo callback) {
        // The same "killed by a player" flag vanilla passes to the loot table one line earlier.
        TrophyHeads.dropHeads(level, (LivingEntity) (Object) this, source, lastHurtByPlayerTime > 0);
    }
}
