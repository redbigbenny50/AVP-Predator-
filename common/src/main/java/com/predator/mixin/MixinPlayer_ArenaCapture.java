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
 * Nov 8 - [stated] "mobs are not able to be captured in anyway inside the ring ... If a player tries to use a capture
 * device like the mob capture tool specimen net whatever industrial foregoing uses it wont work and gives an error
 * saying arena mobs cant be captured." Every item used ON a mob - capture tools, nets, chains, cords, leads, name tags,
 * syringes and gene readers - goes through this one call, so refusing it here covers every mod at once. The predator
 * net is a thrown projectile, not a use-on, so it still works as a weapon.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_ArenaCapture {

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaCapture(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var player = (Player) (Object) this;

        // Nov 8 - a fighter interacts with nothing but the round's mobs: no item frame, allay, mount, villager or
        // animal - whatever they hold (arena gear, or something crafted from it) would outlive the fight there.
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
