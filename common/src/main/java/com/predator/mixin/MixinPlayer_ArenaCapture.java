package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Arena mobs cannot be captured: every item used on a mob (capture tools, nets, chains, leads, name tags, syringes,
 * gene readers, from any mod) goes through this call, so it is refused here with a message. The predator net is a
 * thrown projectile, so it still works as a weapon.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_ArenaCapture {

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaCapture(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var player = (Player) (Object) this;

        // A fighter interacts with nothing but the round's mobs: whatever they hold would outlive the fight in an item
        // frame,
        // allay, mount, villager or animal.
        if (
            !player.level().isClientSide && com.predator.common.gameplay.arena.ArenaFightState.isFighting(player)
                && !ArenaFights.isArenaMob(target)
        ) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED),
                true
            );
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        if (ArenaFights.isArenaMob(target)) {
            var self = (Player) (Object) this;

            if (!self.level().isClientSide) {
                self.displayClientMessage(
                    Component.translatable("message.avp_predator.arena.no_capture").withStyle(ChatFormatting.RED),
                    true
                );
            }

            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
