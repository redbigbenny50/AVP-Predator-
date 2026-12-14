package com.predator.mixin;

import com.predator.common.gameplay.whip.WhipItem;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cracks the whip on a left click. {@code Item.onEntitySwing} is NeoForge-only, so the swing is caught on
 * {@code LivingEntity.swing}, which also fires for a click at air.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_WhipSwing {

    /** When each player last had a right-click interaction swing. Weak, so a player who leaves is dropped. */
    @org.spongepowered.asm.mixin.Unique
    private static final java.util.Map<Player, Long> avp_predator$INTERACTED =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"))
    private void avp_predator$crackWhip(InteractionHand hand, boolean updateSelf, CallbackInfo callback) {
        if (hand != InteractionHand.MAIN_HAND || !((Object) this instanceof Player player)) {
            return;
        }

        // A right-click interaction (a door, a chest, a villager) makes the server swing with updateSelf true, and the
        // client then sends its own swing packet for the same click, which arrives as updateSelf false. Note the
        // server's swing, and skip the client's swing that follows it in the same tick; only a swing with no
        // interaction before it (a left click, a click at air) cracks the whip.
        if (updateSelf) {
            avp_predator$INTERACTED.put(player, player.level().getGameTime());
            return;
        }
        var interactedAt = avp_predator$INTERACTED.get(player);
        if (interactedAt != null && player.level().getGameTime() - interactedAt <= 1L) {
            return;
        }

        var stack = player.getMainHandItem();

        if (stack.is(PredatorItems.WHIP.get())) {
            WhipItem.onSwing(player, stack);
        }
    }
}
