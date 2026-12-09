package com.predator.mixin;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.projectile.LeafPiercing;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A yautja pushes through leaves but still stands on them, the same checks in the same order as avp_alien's {@code
 * MixinBlockBehaviour_XenomorphsIgnoreLeaves}. The collision box is kept only when the entity is above the block.
 * Pathfinding still treats leaves as solid (BLib uses {@code isCollisionShapeFullBlock}, which has no entity), so
 * routes go over a canopy and this only stops snagging.
 */
@Mixin(BlockBehaviour.class)
public class MixinBlockBehaviour_YautjaIgnoreLeaves {

    @Inject(
        method = "getCollisionShape(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void avp_predator$yautjaPushThroughLeaves(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        CollisionContext context,
        CallbackInfoReturnable<VoxelShape> callback
    ) {
        if (!state.is(BlockTags.LEAVES)) {
            return;
        }

        if (!(context instanceof EntityCollisionContext entityContext)) {
            return;
        }

        var entity = entityContext.getEntity();

        // Every predator projectile passes through unconditionally: flying weapons stand on nothing, and a canopy would
        // otherwise detonate caster bolts or bounce the returning disc.
        if (entity instanceof LeafPiercing) {
            callback.setReturnValue(Shapes.empty());

            return;
        }

        if (!(entity instanceof Yautja yautja)) {
            return;
        }

        // Standing on the canopy keeps the block solid, unless it is dropping out of a tree it was stuck in
        // (Yautja.tickLeafEscape).
        if (!yautja.isDroppingThroughLeaves() && entityContext.isAbove(Shapes.block(), pos, false)) {
            return;
        }

        // Pushing in from the side: no collision.
        callback.setReturnValue(Shapes.empty());
    }
}
