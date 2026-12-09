package com.predator.mixin;

import com.blib.internal.client.animation.AzAnimatorAccessor;
import com.predator.common.gameplay.item.GauntletItem;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Raises the gauntlet arm into the ready pose in third person while a caster shot is being charged. The pose is
 * relative to the body, not the head, with vanilla's idle sway, and follows the rig arm's clip pitch so the recoil
 * shows (rig and vanilla X run opposite ways, hence the subtraction). Runs at setupAnim TAIL, listed after the combi
 * stick pose so the stab can't drag this arm. Dials are non-final so they can be hot-swapped; -1.5708 rad is
 * horizontal.
 */
@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModel_GauntletReadyPose extends EntityModel<LivingEntity> {

    /** How far the forearm comes up: -1.35 rad is about 77 degrees, raised and forward. */
    private static float AVP_READY_PITCH = -1.35F;

    /**
     * The rig's own ready pitch (rig radians, positive = raised); anything the rig arm does beyond it is added to
     * AVP_READY_PITCH. Matches the .ready keyframe (90 degrees); move this if that clip changes.
     */
    private static float AVP_RIG_READY_PITCH = Mth.HALF_PI;

    /** Inward yaw toward the body's centre line, radians, relative to the body. */
    private static float AVP_READY_YAW = 0.4F;

    /** Idle wobble amplitude, the multiplier vanilla's own {@code bobModelPart} takes (1.0 = a hanging arm's sway). */
    private static float AVP_READY_BOB = 0.6F;

    @Shadow
    public ModelPart rightArm;

    @Shadow
    public ModelPart leftArm;

    /** Winding up a caster shot (synced per player). */
    private static boolean avp_predator$isFiring(Player player) {
        return com.predator.client.handcaster.CasterChargeClientState.isCharging(player);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void avp_predator$poseGauntletArm(
        LivingEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        CallbackInfo callback
    ) {
        if (!(entity instanceof Player player) || GauntletItem.equipped(player).isEmpty()) {
            return;
        }

        // The arm comes up only while a shot is being wound up. This is the third-person model every other player
        // sees, so the charge state is synced per player; first person is a separate path and left alone.
        if (!avp_predator$isFiring(player)) {
            return;
        }

        // Poses vanilla owns outright are left alone: a raised arm mid-glide or mid-swim looks broken.
        if (player.isFallFlying() || player.isVisuallySwimming() || player.isSleeping()) {
            return;
        }

        var left = GauntletItem.arm(player) == HumanoidArm.LEFT;
        var arm = left ? leftArm : rightArm;
        var side = left ? 1.0F : -1.0F;

        arm.xRot = AVP_READY_PITCH - (rigPitch(GauntletItem.equipped(player), left) - AVP_RIG_READY_PITCH);
        arm.yRot = side * AVP_READY_YAW;
        arm.zRot = 0.0F;

        // Vanilla's own idle sway, scaled down. bobArms passes +1 for the RIGHT arm and -1 for the LEFT, so -side.
        AnimationUtils.bobModelPart(arm, ageInTicks, -side * AVP_READY_BOB);
    }

    /** {@return the rig arm bone's current X rotation, or the ready pitch when nothing can be read} */
    private static float rigPitch(ItemStack stack, boolean left) {
        var animator = AzAnimatorAccessor.<java.util.UUID, ItemStack>getOrNull(stack);

        if (animator == null) {
            return AVP_RIG_READY_PITCH;
        }

        var model = animator.context().boneCache().getBakedModel();

        if (model == null) {
            return AVP_RIG_READY_PITCH;
        }

        var bone = model.getBoneOrNull(left ? "leftArm" : "rightArm");

        // A bone at exactly 0 has not been posed by any clip yet (first frame); treat it as ready, not a 90 degree
        // recoil.
        return bone == null || bone.getRotX() == 0.0F ? AVP_RIG_READY_PITCH : bone.getRotX();
    }
}
