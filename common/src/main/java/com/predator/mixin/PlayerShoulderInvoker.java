package com.predator.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Nov 8 - clears a player's shoulder once its parrot has hopped onto a perch or into a cage (vanilla's setter is
 * protected).
 */
@Mixin(Player.class)
public interface PlayerShoulderInvoker {

    @Invoker("setShoulderEntityLeft")
    void avp_predator$setShoulderLeft(CompoundTag tag);

    @Invoker("setShoulderEntityRight")
    void avp_predator$setShoulderRight(CompoundTag tag);
}
