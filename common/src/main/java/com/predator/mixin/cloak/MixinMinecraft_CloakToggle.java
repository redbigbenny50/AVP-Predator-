package com.predator.mixin.cloak;

import com.predator.Predator;
import com.predator.common.gameplay.item.CloakingDeviceItem;
import com.predator.common.network.packet.C2SToggleCloakPayload;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Left-click while holding the cloaking device toggles the cloak. Needed because a left click on air never reaches the
 * server; cancelling {@code startAttack} also stops the device mining or hitting.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft_CloakToggle {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void predator$toggleCloakOnLeftClick(CallbackInfoReturnable<Boolean> cir) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        // A spectator's left click stays vanilla's (spectating an entity); the server refuses their toggle anyway.
        if (player == null || player.isSpectator() || !(player.getMainHandItem().getItem() instanceof CloakingDeviceItem)) {
            return;
        }

        Predator.MOD.networking().sendToServer(C2SToggleCloakPayload.INSTANCE);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        cir.setReturnValue(false);
    }
}
