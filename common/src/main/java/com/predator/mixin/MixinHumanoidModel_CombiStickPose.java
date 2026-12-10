package com.predator.mixin;

import com.predator.client.input.CombiStickCharge;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The combi stick's arm pose for players: a forward thrust on attack and a wind-back while charging a throw. Modelled
 * on a spear mod's mixin, including aligning the arms' yaw to the body so the thrust travels along the look direction.
 * Applied at TAIL, since vanilla rewrites the arm every frame.
 */
@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModel_CombiStickPose extends EntityModel<LivingEntity> {

    /**
     * Degrees the arm rebounds during the wind-up. The reference's 90 made the spear flash vertical; 0 removes the
     * wind-up entirely.
     */
    private static float AVP_WINDUP_DEGREES = 35.0F;

    /**
     * How long the wind-up takes, as a fraction of the swing; long enough (about three ticks) for the eye to follow.
     */
    private static float AVP_WINDUP_END = 0.15F;

    /**
     * Where the thrust finishes, as a fraction of the swing. The thrust starts at AVP_WINDUP_END, so move the two
     * together (keep about 0.1-0.15 between them) or the thrust snaps.
     */
    private static float AVP_THRUST_END = 0.24F;

    /** Degrees the arm settles back by at the end of the swing; also feeds the derived thrust angle. */
    private static float AVP_SETTLE_DEGREES = 30.0F;

    /** Unused: an earlier charge pose's wind-back window. */
    private static final float AVP_CHARGE_WIND_BACK_END = 0.3F;

    /** Unused: an earlier charge pose's thrust window. */
    private static final float AVP_CHARGE_PUSH_END = 0.6F;

    @Shadow
    public ModelPart rightArm;

    @Shadow
    public ModelPart leftArm;

    @Shadow
    public ModelPart body;

    @Shadow
    public ModelPart head;

    // attackTime is inherited by extending EntityModel rather than shadowed: @Shadow only resolves against the target
    // class itself, and attackTime is declared on EntityModel.

    /**
     * Cancels vanilla's attack animation while an extended combi stick is in hand, so it does not fight the thrust over
     * the same arm. Every other item keeps vanilla's swing.
     */
    @Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void avp_predator$replaceSwingWithThrust(LivingEntity entity, float ageInTicks, CallbackInfo callback) {
        if (entity instanceof Player player && CombiStickItem.isExtendedInHand(player)) {
            callback.cancel();
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void avp_predator$poseCombiStick(
        LivingEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        CallbackInfo callback
    ) {
        if (!(entity instanceof Player player) || !CombiStickItem.isExtendedInHand(player)) {
            return;
        }

        var arm = player.getMainArm() == HumanoidArm.RIGHT ? rightArm : leftArm;
        var side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        if (attackTime > 0.0F) {
            thrust(player, arm);

            return;
        }

        // Reads vanilla's item-use state (see CombiStickCharge), which is synced for every player: the one being drawn,
        // not the local player (whose charge used to cock every other player's arm back).
        if (CombiStickCharge.charging(player)) {
            windBack(player, arm, side);
        }
    }

    /**
     * The stab, after the reference mod's curve: a cosine wind-up to AVP_WINDUP_END, a squared thrust to AVP_THRUST_END
     * and an exponential settle from 40% to the end, blended in degrees. Arm yaw is corrected by body yaw (not
     * assigned), and the wrapped head yaw steers the arm during the thrust.
     */
    private void thrust(LivingEntity entity, ModelPart arm) {
        // Both arms get the yaw correction; it only cancels body rotation and does not pose the off hand.
        rightArm.yRot -= body.yRot;
        leftArm.yRot -= body.yRot;

        // The reference also did leftArm.xRot -= body.yRot (a yaw subtracted from a pitch), which swung the off-hand
        // arm backwards; left out on purpose.

        var windUp = -(Mth.cos(
            Mth.PI * Mth.clamp(Mth.inverseLerp(attackTime, 0.0F, AVP_WINDUP_END), 0.0F, 1.0F)
        ) - 1.0F) / 2.0F;

        // The thrust starts where the wind-up ends, so the two never overlap.
        var thrust = Mth.clamp(Mth.inverseLerp(attackTime, AVP_WINDUP_END, AVP_THRUST_END), 0.0F, 1.0F);

        thrust = thrust * thrust;

        var settle = Mth.clamp(Mth.inverseLerp(attackTime, 0.4F, 1.0F), 0.0F, 1.0F);

        if (settle < 0.5F) {
            settle = settle == 0.0F ? 0.0F : (float) (Math.pow(2.0, 20.0 * settle - 10.0) / 2.0);
        } else {
            settle = settle == 1.0F ? 1.0F : (float) ((2.0 - Math.pow(2.0, -20.0 * settle + 10.0)) / 2.0);
        }

        // The three coefficients must sum to zero, or the arm ends off rest and snaps back when attackTime resets.
        // So the thrust angle is derived from the other two.
        var thrustDegrees = AVP_WINDUP_DEGREES + AVP_SETTLE_DEGREES;

        arm.xRot += (AVP_WINDUP_DEGREES * windUp - thrustDegrees * thrust + AVP_SETTLE_DEGREES * settle)
            * Mth.DEG_TO_RAD;

        var headYaw = head.yRot;

        while (headYaw >= Mth.TWO_PI) {
            headYaw -= Mth.TWO_PI;
        }

        while (headYaw <= -Mth.TWO_PI) {
            headYaw += Mth.TWO_PI;
        }

        arm.yRot += headYaw * (thrust - settle);
    }

    /** Holding right click to charge a throw: the arm cocks back over the shoulder and follows the look. */
    private void windBack(Player player, ModelPart arm, float side) {
        var charge = Mth.clamp(
            CombiStickCharge.charge(player)
                / (float) com.predator.common.gameplay.item.combistick.CombiStickItem.FULL_CHARGE_TICKS,
            0.0F,
            1.0F
        );

        // -2.2 at rest lifts the arm to shoulder height; a full charge takes it back past vertical.
        arm.xRot = head.xRot * 0.5F - 2.2F - charge * 1.4F;
        arm.yRot = body.yRot + side * 0.35F;
        arm.zRot = side * -0.2F * charge;
    }
}
