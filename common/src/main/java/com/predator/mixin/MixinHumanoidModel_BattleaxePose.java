package com.predator.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Both hands on the battleaxe in third person. At the tail of setupAnim, after vanilla poses the main arm and its
 * swing, the off arm follows it, turned inward so the hands meet on the haft; out of a swing both take a two-handed
 * carry. Players only: a yautja uses its own animations.
 */
@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModel_BattleaxePose {

    /** Carry pose: how far forward both arms reach, radians (negative is forward). */
    private static final float AVP_CARRY_PITCH = -0.85F;

    /** How far the main arm turns inward toward the haft. */
    private static final float AVP_MAIN_INWARD = 0.30F;

    /** How far the off arm reaches across to the haft - further than the main, since it crosses the body. */
    private static final float AVP_OFF_INWARD = 0.55F;

    /** The slam, RAISED: arms up and back over the head. */
    private static final float AVP_SLAM_RAISED_PITCH = -2.9F;

    /** The slam, struck: the carry pitch plus 45 degrees, so the axe head reaches the ground in front. */
    private static final float AVP_SLAM_STRIKE_PITCH = AVP_CARRY_PITCH + (float) Math.toRadians(45.0D);

    @Shadow
    public ModelPart rightArm;

    @Shadow
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void avp_predator$twoHandBattleaxe(
        LivingEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        CallbackInfo callback
    ) {
        // A tag, not instanceof, so the combistick and data packs get the same two-handed carry.
        if (
            !(entity instanceof Player player)
                || !player.getMainHandItem().is(com.predator.common.registry.tag.PredatorItemTags.TWO_HANDED)
        ) {
            return;
        }

        var rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        var main = rightHanded ? rightArm : leftArm;
        var off = rightHanded ? leftArm : rightArm;

        // Inward is negative yRot for the right arm and positive for the left (as vanilla's crossbow hold), so it is
        // derived
        // per arm.
        var mainInward = rightHanded ? -AVP_MAIN_INWARD : AVP_MAIN_INWARD;
        var offInward = rightHanded ? AVP_OFF_INWARD : -AVP_OFF_INWARD;

        // The slam overrides everything else, vanilla's swing included, for as long as it runs.
        var slam = com.predator.common.gameplay.item.battleaxe.BattleaxeSlamPose.of(
            player.getMainHandItem(),
            (double) player.level().getGameTime() + (ageInTicks - net.minecraft.util.Mth.floor(ageInTicks)),
            player
        );

        if (slam.active()) {
            main.xRot = AVP_CARRY_PITCH
                + slam.raise() * (AVP_SLAM_RAISED_PITCH - AVP_CARRY_PITCH)
                + slam.strike() * (AVP_SLAM_STRIKE_PITCH - AVP_CARRY_PITCH);
            main.yRot = mainInward;
            main.zRot = 0.0F;
        } else if (player.attackAnim <= 0.0F) {
            // Out of a swing: both hands carrying the axe across the body.
            main.xRot = AVP_CARRY_PITCH;
            main.yRot = mainInward;
            main.zRot = 0.0F;
        }

        // The off arm follows the main arm - through a swing too - reaching across to the haft.
        off.xRot = main.xRot;
        off.yRot = main.yRot - mainInward + offInward;
        off.zRot = -main.zRot;
    }
}
