package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.client.input.CombiStickCharge;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The first-person combi stick stab and charge pose, injected at the TAIL of {@code applyItemArmTransform} so the item
 * turns where it already sits (before that, the whole frame rotated and the spear never turned in place). Already
 * inside vanilla's push, so no push/pop. Y is not flipped here (third person's renderer scales by -1), so positive is
 * up. Timing windows must match {@link MixinHumanoidModel_CombiStickPose}.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer_CombiStickStab {

    /**
     * Degrees at peak. Negative here, positive in third person (the same Y flip as the lift); with the wrong sign the
     * bottom of the shaft swings out like a golf swing. The sign is the dial, not the magnitude.
     */
    private static float AVP_FP_STAB_ROTATION = -55.0F;

    /** Positive is up here, unlike the third-person twin. */
    private static float AVP_FP_LIFT = 0.30F;

    /** Forward drive in blocks. */
    private static float AVP_FP_EXTEND = 0.55F;

    /**
     * How far the spear draws back during the wind-up, in blocks (positive Z is toward the camera), so the thrust has
     * something to drive from.
     */
    private static float AVP_FP_DRAW = 0.28F;

    /**
     * Degrees the tip drops during the wind-up. Shares a sign with the stab rotation, so most of the turn is done
     * before the thrust and the drive is nearly pure translation; too little and the point arcs like a swipe.
     */
    private static float AVP_FP_DRAW_ROTATION = 40.0F;

    /** How far the item winds back at full throw charge; scales the charge pose's offsets and tilt. */
    private static float AVP_FP_MAX_LIFT = 1.15F;

    /** Must equal AVP_WINDUP_END in the pose mixin. */
    private static float AVP_WINDUP_END = 0.15F;

    /** Must equal AVP_THRUST_END in the pose mixin. */
    private static float AVP_THRUST_END = 0.24F;

    /**
     * Removes vanilla's first-person swing while an extended combi stick is held; otherwise vanilla's transform lands
     * over ours and the stab reads as a sword swipe.
     */
    @Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
    private void avp_predator$suppressVanillaSwing(
        PoseStack poseStack,
        HumanoidArm arm,
        float swingProgress,
        CallbackInfo callback
    ) {
        var player = Minecraft.getInstance().player;

        if (player != null && CombiStickItem.isExtendedInHand(player)) {
            callback.cancel();
        }
    }

    /**
     * Applies the stab and the charge pose after vanilla has placed the item. {@code applyItemArmTransform} runs for
     * both hands, so the arm is checked against the main arm and the off hand doesn't inherit the motion.
     */
    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void avp_predator$stab(PoseStack poseStack, HumanoidArm arm, float equippedProgress, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;

        if (player == null || arm != player.getMainArm() || !CombiStickItem.isExtendedInHand(player)) {
            return;
        }

        var side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        avp_predator$applyCharge(poseStack, side);

        var partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        var attackTime = player.getAttackAnim(partialTick);

        if (attackTime <= 0.0F) {
            return;
        }

        // Identical terms to the third-person mixins: one motion, two views.
        var thrust = Mth.clamp(Mth.inverseLerp(attackTime, AVP_WINDUP_END, AVP_THRUST_END), 0.0F, 1.0F);

        thrust = thrust * thrust;

        var settle = Mth.clamp(Mth.inverseLerp(attackTime, 0.4F, 1.0F), 0.0F, 1.0F);

        if (settle < 0.5F) {
            settle = settle == 0.0F ? 0.0F : (float) (Math.pow(2.0, 20.0 * settle - 10.0) / 2.0);
        } else {
            settle = settle == 1.0F ? 1.0F : (float) ((2.0 - Math.pow(2.0, -20.0 * settle + 10.0)) / 2.0);
        }

        // The wind-up term: peaks as the thrust begins and is gone at full drive, so the spear draws back then goes
        // forward.
        var windUp = -(Mth.cos(
            Mth.PI * Mth.clamp(Mth.inverseLerp(attackTime, 0.0F, AVP_WINDUP_END), 0.0F, 1.0F)
        ) - 1.0F) / 2.0F;

        var draw = windUp * (1.0F - thrust);
        var drive = thrust - settle;

        poseStack.translate(
            0.0F,
            AVP_FP_LIFT * drive,
            AVP_FP_DRAW * draw - AVP_FP_EXTEND * drive
        );

        poseStack.mulPose(
            Axis.XP.rotationDegrees((AVP_FP_STAB_ROTATION * drive - AVP_FP_DRAW_ROTATION * draw) * side)
        );
    }

    /** The charge wind-back, folded in from the old charge mixin so both live inside vanilla's single push. */
    private void avp_predator$applyCharge(PoseStack poseStack, float side) {
        var player = net.minecraft.client.Minecraft.getInstance().player;

        if (!CombiStickCharge.charging(player)) {
            return;
        }

        var charge = Mth.clamp(
            CombiStickCharge.charge(player)
                / (float) com.predator.common.gameplay.item.combistick.CombiStickItem.FULL_CHARGE_TICKS,
            0.0F,
            1.0F
        );

        // Eased, not linear: a linear lift snaps at the start of the hold.
        var lift = AVP_FP_MAX_LIFT * (charge * charge * (3.0F - 2.0F * charge));

        poseStack.translate(side * lift * 0.16F, lift * 0.22F, lift * 0.30F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-lift * 34.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * lift * 12.0F));
    }
}
