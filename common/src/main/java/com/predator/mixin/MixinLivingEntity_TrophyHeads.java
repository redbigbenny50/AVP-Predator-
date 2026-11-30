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
 * Nov 29 - mob heads and Trophy Hunter. The rules live in {@link TrophyHeads}.
 * <p>
 * Runs straight after the mob's own loot ({@code dropCustomDeathLoot}) inside {@code dropAllDeathLoot}, the same call
 * on both loaders (vanilla, and NeoForge's patch, read in its source): so the head only drops when doMobLoot is on, and
 * on NeoForge it is inside the captured drops that LivingDropsEvent hands to other mods. Hooking the call site rather
 * than {@code dropCustomDeathLoot} itself means a mob that overrides that method without calling super still gets its
 * head. Players die through the same method, so their heads come through here too.
 * </p>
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
