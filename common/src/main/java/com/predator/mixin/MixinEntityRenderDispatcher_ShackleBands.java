package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.render.shackle.ShackleBands;
import com.predator.common.gameplay.shackle.Shackles;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 29 - the shackle bands, drawn straight after any entity's own renderer, with the pose at its feet. One hook for
 * every renderer: vanilla's, BLib/Az mobs (whose renderer is not a LivingEntityRenderer) and other mods'.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class MixinEntityRenderDispatcher_ShackleBands {

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            shift = At.Shift.AFTER
        )
    )
    private void avp_predator$drawShackles(
        Entity entity,
        double x,
        double y,
        double z,
        float rotationYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        if (entity instanceof LivingEntity living && Shackles.isShackledOnClient(entity.getId())) {
            ShackleBands.render(living, partialTicks, poseStack, buffer, packedLight);
        }
    }
}
