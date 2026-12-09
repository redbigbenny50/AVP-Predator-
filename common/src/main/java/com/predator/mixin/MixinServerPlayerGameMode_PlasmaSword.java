package com.predator.mixin;

import com.predator.common.gameplay.item.PlasmaSwordItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The plasma sword lights blocks it hits. Hooked here because the server does not call Item.canAttackBlock when a
 * player starts hitting a block, and this action carries the struck face. The guards live in
 * PlasmaSwordItem.igniteBlock.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class MixinServerPlayerGameMode_PlasmaSword {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Shadow
    protected ServerLevel level;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"))
    private void avp_predator$plasmaSwordIgnites(
        BlockPos pos,
        ServerboundPlayerActionPacket.Action action,
        Direction face,
        int maxBuildHeight,
        int sequence,
        CallbackInfo ci
    ) {
        if (
            action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK && player.getMainHandItem()
                .getItem() instanceof PlasmaSwordItem
        ) {
            PlasmaSwordItem.igniteBlock(level, player, pos, face);
        }
    }
}
