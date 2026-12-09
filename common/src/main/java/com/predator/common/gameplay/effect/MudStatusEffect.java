package com.predator.common.gameplay.effect;

import com.blib.api.common.color.v1.Color;
import com.predator.Predator;
import com.predator.common.network.packet.S2CMudStatePayload;
import com.predator.common.registry.init.PredatorMobEffects;
import com.predator.mixin.MobEffectInstanceDurationAccessor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Mud hides the wearer from thermal vision: {@link com.predator.client.vision.PredatorVisionClassification} treats them
 * as background under thermal only, so EM still sees them. No particles and no milk cure (via the
 * {@code BLibMobEffectTags} NO_PARTICLES and MILK_IMMUNE tags). Going underwater washes it off at once.
 */
public class MudStatusEffect extends MobEffect {

    public MudStatusEffect() {
        super(MobEffectCategory.NEUTRAL, Color.ofOpaque(0x6B4226).getColor());
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // Every tick, so the mud washes off the instant the wearer dives in.
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isUnderWater()) {
            // Removing mid-iteration of tickEffects can throw a CME, but tickEffects catches exactly that.
            entity.removeEffect(PredatorMobEffects.getMudHolder());
            broadcast(entity, 0);
            return true;
        }

        var washingFast = drainFaster(entity);
        broadcastPeriodically(entity, washingFast);
        return true;
    }

    /**
     * Rain and shallow water rinse mud off at double speed: one extra tick off here on top of vanilla's own. Being
     * under water is handled above and removes it at once.
     *
     * @return {@code true} when the mud is being washed away faster than normal
     */
    private boolean drainFaster(LivingEntity entity) {
        if (entity.level().isClientSide || !entity.isInWaterOrRain()) {
            return false;
        }

        var instance = entity.getEffect(PredatorMobEffects.getMudHolder());

        // Leave the last tick alone and let vanilla expire it normally, rather than racing it to zero.
        if (instance == null || instance.isInfiniteDuration() || instance.getDuration() <= 1) {
            return false;
        }

        ((MobEffectInstanceDurationAccessor) instance).predator$setDuration(instance.getDuration() - 1);
        return true;
    }

    /**
     * Broadcasts mud to tracking clients by hand: vanilla never sends mob effects to trackers, so an observer's thermal
     * vision would not know the mob is muddy. Only muddy entities reach this tick, so no sweep is needed.
     */
    private void broadcastPeriodically(LivingEntity entity, boolean washingFast) {
        if (entity.level().isClientSide) {
            return;
        }

        var instance = entity.getEffect(PredatorMobEffects.getMudHolder());

        if (instance == null) {
            return;
        }

        // Halve the interval while washing off fast, or the client's expiry estimate runs long between refreshes.
        var interval = washingFast ? PredatorMud.SYNC_INTERVAL_TICKS / 2 : PredatorMud.SYNC_INTERVAL_TICKS;

        // Offset by entity id so a herd of muddy mobs spreads its packets across the interval instead of spiking.
        var phase = Math.floorMod(entity.getId(), interval);

        if (Math.floorMod(entity.level().getGameTime(), interval) != phase) {
            return;
        }

        broadcast(entity, instance.getDuration());
    }

    private void broadcast(LivingEntity entity, int remainingTicks) {
        if (entity.level().isClientSide) {
            return;
        }

        var payload = new S2CMudStatePayload(entity.getId(), remainingTicks);
        Predator.MOD.networking().sendToAllClientsTrackingEntity(entity, payload);

        // Trackers exclude the entity itself, and a muddy player needs their own copy for the screen overlay ramp.
        if (entity instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            Predator.MOD.networking().sendToClient(serverPlayer, payload);
        }
    }
}
