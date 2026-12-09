package com.predator.common.gameplay.entity.projectile;

/**
 * Marker for a projectile that passes through leaves instead of stopping in a canopy, so shots can reach prey in trees.
 * A marker lets a new projectile opt in where it is declared rather than in a mixin elsewhere.
 */
public interface LeafPiercing {}
