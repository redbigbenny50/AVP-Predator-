package com.predator.mixin;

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
 * A fighter cannot use any held item on a block that keeps items (a decorated pot, lectern, jukebox, campfire, any
 * modded block entity): it would outlive the fight there. Plain blocks are untouched. The same holds for a player back
 * from logging out mid-fight until their arena copies are wiped.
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
        // Also anyone back from logging out mid-fight, until their arena copies are wiped.
        if (
            !stack.isEmpty() && level.getBlockEntity(hit.getBlockPos()) != null
                && com.predator.common.gameplay.arena.ArenaContainers.guarded(player)
        ) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED),
                true
            );
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
