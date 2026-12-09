package com.predator.mixin;

import com.predator.client.render.layer.NetOverlayLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives every living-entity renderer the net overlay layer by injecting at the TAIL of {@code LivingEntityRenderer}'s
 * constructor, so mobs from any mod are covered with no list to maintain (Gigeresque's approach). Acceptable only
 * because the layer returns immediately when nothing is netted.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer_NetOverlay<T extends LivingEntity, M extends EntityModel<T>> {

    @Shadow
    protected abstract boolean addLayer(RenderLayer<T, M> layer);

    @SuppressWarnings("unchecked")
    @Inject(method = "<init>", at = @At("TAIL"))
    private void avp_predator$addNetOverlay(
        EntityRendererProvider.Context context,
        M model,
        float shadowRadius,
        CallbackInfo callback
    ) {
        this.addLayer(new NetOverlayLayer<>((RenderLayerParent<T, M>) this));
    }
}
