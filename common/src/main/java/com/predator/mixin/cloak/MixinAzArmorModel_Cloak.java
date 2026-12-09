package com.predator.mixin.cloak;

import com.blib.api.client.render.v1.armor.model.AzArmorModel;
import com.predator.client.cloak.PredatorCloakRendering;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Routes BLib-rendered armour through the cloak's buffer swap: {@code AzArmorModel.renderToBuffer} ignores the buffer
 * source it is handed and uses the level's buffer source directly. No {@code @Shadow}: shadowed fields went stale after
 * a jar hot-swap; the wearer comes from {@code MixinEntityRenderDispatcher_Cloak}'s render-thread context.
 * {@code remap = false}: this targets a mod class.
 */
@Mixin(value = AzArmorModel.class, remap = false)
public abstract class MixinAzArmorModel_Cloak {

    @ModifyVariable(method = "renderToBuffer", at = @At("STORE"), ordinal = 0, remap = false)
    private MultiBufferSource predator$routeCloakedArmour(MultiBufferSource value) {
        var wearer = PredatorCloakRendering.currentEntity();
        return wearer == null ? value : PredatorCloakRendering.wrapArmour(value, wearer);
    }
}
