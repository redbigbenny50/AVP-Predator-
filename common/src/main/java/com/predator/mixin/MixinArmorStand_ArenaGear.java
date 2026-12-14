package com.predator.mixin;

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
 * A fighter cannot dress an armour stand in arena-only gear (or take a stand's gear into the fight). Armour stands use
 * their own "interact at" path, which the capture rule does not watch. The same holds for a player back from logging
 * out mid-fight until their arena copies are wiped.
 */
@Mixin(ArmorStand.class)
public abstract class MixinArmorStand_ArenaGear {

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaGear(Player player, Vec3 at, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (
            player instanceof net.minecraft.server.level.ServerPlayer server
                && com.predator.common.gameplay.arena.ArenaContainers.guarded(server)
        ) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED),
                true
            );
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
