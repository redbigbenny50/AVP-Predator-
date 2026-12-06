package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Dec 4 - lets the shackle bands ask a mob's renderer how much it scales its model (a horse 1.1, a cat 0.8), so a band
 * read from the model lands on the leg as it is drawn (ShackleBands.modelScale). Changes nothing: it only calls the
 * renderer's own scale step on a spare pose.
 *
 * @param <T> the mob
 */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererScaleInvoker<T extends LivingEntity> {

    @Invoker("scale")
    void avp_predator$scale(T entity, PoseStack poseStack, float partialTick);
}
