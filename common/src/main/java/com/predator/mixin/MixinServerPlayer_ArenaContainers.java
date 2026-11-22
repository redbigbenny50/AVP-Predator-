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
 * Nov 8 - a fighter cannot put arena-only gear away anywhere it would outlive the fight: an item-storage container
 * (chests, barrels, ender chests, shulker boxes, hoppers, droppers, dispensers, furnaces, brewing stands, crafters) is
 * closed again the moment it opens, and horse / chest-boat inventories never open. Other screens (the gauntlet, a
 * crafting table) are left alone.
 * <p>
 * ⚠ Only vanilla's {@code openMenu(MenuProvider)} is hooked here. On NeoForge it hands off to NeoForge's two-argument
 * form and returns afterwards, so this RETURN check still sees the final menu. NeoForge's two-argument form must NOT be
 * hooked from :common: on Fabric that selector fell back onto the one-argument method and Mixin refused the mismatched
 * handler, crashing the game at launch. Mods that call the two-argument form directly are covered on the NeoForge side
 * by PlayerContainerEvent.Open (PredatorNeoForge), which calls the same {@link ArenaContainers#check} rule.
 * <p>
 * ⚠ initMenu is NOT a safe hook: NeoForge sets containerMenu AFTER initMenu returns, which would undo a close made
 * there.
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
