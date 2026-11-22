package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFightState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - a fighter cannot use an arena-only item on a block that keeps items (a decorated pot, a chiseled bookshelf, a
 * lectern, a jukebox, a campfire, any modded block entity): it would outlive the fight there. Using it on plain blocks,
 * and using ordinary items, is untouched.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class MixinServerPlayerGameMode_ArenaItems {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noArenaItemsInBlocks(
        ServerPlayer player,
        Level level,
        ItemStack stack,
        InteractionHand hand,
        BlockHitResult hit,
        CallbackInfoReturnable<InteractionResult> cir
    ) {
        // Whatever they hold: something crafted from arena gear carries no mark but is just as much arena gear.
        if (ArenaFightState.isFighting(player) && !stack.isEmpty() && level.getBlockEntity(hit.getBlockPos()) != null) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED),
                true
            );
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
