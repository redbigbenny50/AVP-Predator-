package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaContainers;
import com.predator.common.gameplay.arena.ArenaFightState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

/**
 * Arena fighters cannot store gear where it would outlive the fight: item-storage containers close as they open and
 * horse / chest-boat inventories never open. Only vanilla's {@code openMenu(MenuProvider)} is hooked (its RETURN sees
 * the final menu on NeoForge too); hooking NeoForge's two-argument form from :common crashes Fabric at launch, so that
 * form is covered by PlayerContainerEvent.Open (PredatorNeoForge) via {@link ArenaContainers#check}. Not initMenu:
 * NeoForge sets containerMenu after it returns.
 */
@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer_ArenaContainers {

    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;", at = @At("RETURN"))
    private void avp_predator$closeArenaStorage(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
        ArenaContainers.check((ServerPlayer) (Object) this);
    }

    @Inject(method = "openHorseInventory", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaHorseStorage(AbstractHorse horse, Container container, CallbackInfo ci) {
        var self = (ServerPlayer) (Object) this;

        if (ArenaFightState.isFighting(self)) {
            ArenaContainers.tell(self);
            ci.cancel();
        }
    }
}
