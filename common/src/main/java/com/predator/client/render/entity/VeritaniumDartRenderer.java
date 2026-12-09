package com.predator.client.render.entity;

import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.projectile.VeritaniumDartProjectile;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the dart with vanilla's arrow model; only the texture is supplied. A differently shaped dart would need its own
 * geo model and renderer. The texture is a placeholder, not a copy of Mojang's {@code arrow.png}.
 */
public class VeritaniumDartRenderer extends ArrowRenderer<VeritaniumDartProjectile> {

    private static final ResourceLocation TEXTURE = PredatorResources.entityTextureLocation("veritanium_dart");

    public VeritaniumDartRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull VeritaniumDartProjectile entity) {
        return TEXTURE;
    }
}
