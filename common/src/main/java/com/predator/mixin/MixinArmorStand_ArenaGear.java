package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFightState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - a fighter cannot dress an armour stand in arena-only gear (or take a stand's gear into the fight). Armour
 * stands are reached through their own "interact at" path, not the one the capture rule watches, so they need this.
 */
@Mixin(ArmorStand.class)
public abstract class MixinArmorStand_ArenaGear {

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaGear(Player player, Vec3 at, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!player.level().isClientSide && ArenaFightState.isFighting(player)) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED),
                true
            );
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
