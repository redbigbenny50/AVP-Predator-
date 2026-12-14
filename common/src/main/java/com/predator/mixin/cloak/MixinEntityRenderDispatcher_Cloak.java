package com.predator.mixin.cloak;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.cloak.PredatorCloakRendering;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swaps the buffer source for a cloaked entity's whole render. Hooked on {@link EntityRenderDispatcher} because
 * {@code AzEntityRenderer} is not a {@code LivingEntityRenderer}, so this one hook covers players, vanilla mobs and
 * BLib mobs. Replacing the buffer source (not just the body render type, as vanilla invisibility does) carries body,
 * armour and other mods' layers along; held weapons are cloaked with the wearer. The handler must capture the full
 * argument list after the value, or Mixin silently never binds it.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class MixinEntityRenderDispatcher_Cloak {

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource predator$routeCloakedDraws(
        MultiBufferSource value,
        Entity entity,
        double x,
        double y,
        double z,
        float rotationYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight
    ) {
        PredatorCloakRendering.beginEntity(entity);
        return PredatorCloakRendering.wrap(value, entity, partialTicks);
    }

    /** Clears the render-thread entity context once this entity's whole render (layers and armour included) is done. */
    @Inject(method = "render", at = @At("RETURN"))
    private void predator$clearCloakContext(
        Entity entity,
        double x,
        double y,
        double z,
        float rotationYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callbackInfo
    ) {
        PredatorCloakRendering.endEntity();
    }
}
