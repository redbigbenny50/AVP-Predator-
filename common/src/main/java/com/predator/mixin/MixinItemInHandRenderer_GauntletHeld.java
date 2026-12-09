package com.predator.mixin;

import com.blib.mod.common.registry.init.BLibDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.animation.item.GauntletHeldGuard;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Two first-person jobs for the gauntlet. A gauntlet held in the main hand has its clips stopped first
 * ({@link GauntletHeldGuard}). And the worn gauntlet doesn't re-equip when its contents change (every shot): if the
 * remembered and current offhand stacks are gauntlets with the same {@code AZ_ID}, the remembered one is swapped in
 * before vanilla compares them. Works on both loaders.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer_GauntletHeld {

    @Shadow
    private ItemStack offHandItem;

    @Inject(method = "tick", at = @At("HEAD"))
    private void avp_predator$keepWornGauntletEquipped(CallbackInfo callback) {
        var player = Minecraft.getInstance().player;

        if (player == null || offHandItem == null) {
            return;
        }

        var current = player.getOffhandItem();

        if (
            current != offHandItem
                && current.is(PredatorItems.GAUNTLET.get())
                && offHandItem.is(PredatorItems.GAUNTLET.get())
                && avp_predator$gauntletSameIdentity(current, offHandItem)
        ) {
            offHandItem = current;
        }
    }

    /** Unique name: both hand mixins target the same class, and a shared private name would conflict. */
    @org.spongepowered.asm.mixin.Unique
    private static boolean avp_predator$gauntletSameIdentity(ItemStack a, ItemStack b) {
        var idA = a.get(BLibDataComponents.AZ_ID.get());

        return idA != null && idA.equals(b.get(BLibDataComponents.AZ_ID.get()));
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void avp_predator$stopHeldGauntlet(
        AbstractClientPlayer player,
        float partialTick,
        float pitch,
        InteractionHand hand,
        float swingProgress,
        ItemStack stack,
        float equipProgress,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        GauntletHeldGuard.stopIfNotWorn(player, stack);
    }
}
