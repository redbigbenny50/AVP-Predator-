package com.predator.client.render.entity;

import com.predator.common.gameplay.entity.projectile.FirePelletProjectile;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Drawn like a ghast fireball (the item sprite as a camera-facing billboard, full-bright), at half item size. */
public class FirePelletRenderer extends ThrownItemRenderer<FirePelletProjectile> {

    public FirePelletRenderer(EntityRendererProvider.Context context) {
        super(context, 0.5F, true);
    }
}
