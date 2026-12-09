package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.animation.item.GauntletHeldGuard;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips the third-person in-hand render of a worn gauntlet: {@code GauntletArmLayer} draws it on the arm. When it is
 * not worn, this is also where the held gauntlet's clips are stopped ({@link GauntletHeldGuard}). Cancelling at HEAD is
 * safe with {@code MixinItemInHandLayer_CombiStickStab}, whose push only happens for a combi stick.
 */
@Mixin(ItemInHandLayer.class)
public abstract class MixinItemInHandLayer_GauntletWorn {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void avp_predator$skipWornGauntlet(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        HumanoidArm arm,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        if (
            entity instanceof Player player
                && stack.is(PredatorItems.GAUNTLET.get())
                && arm == GauntletItem.arm(player)
                && GauntletItem.isEquipped(player, stack)
        ) {
            callback.cancel();

            return;
        }

        // Not worn: a held gauntlet must not still be running the worn clips; see the guard.
        GauntletHeldGuard.stopIfNotWorn(entity, stack);
    }
}
