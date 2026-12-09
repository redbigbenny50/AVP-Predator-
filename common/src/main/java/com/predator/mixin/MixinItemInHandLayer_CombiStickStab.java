package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rotates the combi stick (and spears) itself during a stab in third person, so the tip comes down and drives forward
 * while the arm comes up; without it the spear stays in its carry pose. Driven by the same {@code (thrust - settle)}
 * term as {@code MixinHumanoidModel_CombiStickPose}, so retune both together. Uses {@code rotateAround} about a pivot
 * at the grip (a plain mulPose tilts the whole spear) and {@code Axis.XP} (XN tipped the handle forward).
 */
@Mixin(ItemInHandLayer.class)
// Tuning constants are deliberately not final: javac inlines static final primitives, which defeats HotSwap.
public abstract class MixinItemInHandLayer_CombiStickStab {

    /** Degrees at peak thrust; flip the sign if the tip swings the wrong way. */
    private static float AVP_STAB_ROTATION = 45.0F;

    /**
     * Pivot of the stab rotation. Away from the grip the handle swings out of the fist; at (0, 0, 0) it rotates in the
     * hand. Raise Y to lever the tip down harder; push Z negative to draw the shaft back.
     */
    private static float AVP_PIVOT_Y = 0.0F;

    /** See {@link #AVP_PIVOT_Y}. Negative draws the shaft back toward the shoulder. */
    private static float AVP_PIVOT_Z = 0.0F;

    /** How far the spear drives forward at full thrust, in blocks. */
    private static float AVP_EXTEND = 0.4F;

    /**
     * A small constant lift on the grip during the drive, in blocks. Not a hand-follow: vanilla already attaches the
     * item to the fist, and a follow caused a one-frame 0.75-block jump.
     */
    private static float AVP_LIFT = -0.15F;

    /** Must equal AVP_WINDUP_END in MixinHumanoidModel_CombiStickPose. */
    private static float AVP_WINDUP_END = 0.15F;

    /** Must equal AVP_THRUST_END in MixinHumanoidModel_CombiStickPose. */
    private static float AVP_THRUST_END = 0.24F;

    /**
     * Pushes the stab transform; the matching pop is {@code avp_predator$popStabRotation}. This HEAD inject runs
     * outside vanilla's own push, once per hand, so without the pop the main-hand rotation leaks onto the off-hand
     * item.
     */
    @Inject(
        method = "renderArmWithItem",
        at = @At("HEAD")
    )
    private void avp_predator$stabRotation(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        HumanoidArm arm,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        if (!avp_predator$shouldStab(entity, stack)) {
            return;
        }

        var attackTime = ((net.minecraft.world.entity.player.Player) entity).getAttackAnim(
            net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)
        );

        // Same terms and windows as MixinHumanoidModel_CombiStickPose (duplicated: a mixin can't read another
        // mixin's fields); if they drift the spear and arm move at different moments.
        var thrust = Mth.clamp(Mth.inverseLerp(attackTime, AVP_WINDUP_END, AVP_THRUST_END), 0.0F, 1.0F);

        thrust = thrust * thrust;

        var settle = Mth.clamp(Mth.inverseLerp(attackTime, 0.4F, 1.0F), 0.0F, 1.0F);

        if (settle < 0.5F) {
            settle = settle == 0.0F ? 0.0F : (float) (Math.pow(2.0, 20.0 * settle - 10.0) / 2.0);
        } else {
            settle = settle == 1.0F ? 1.0F : (float) ((2.0 - Math.pow(2.0, -20.0 * settle + 10.0)) / 2.0);
        }

        var drive = thrust - settle;

        // Arm space, not item space: this runs before the display transform, so forward is -Z. Rotation and drive use
        // (thrust - settle) only. No hand-follow: the stack is already at the fist. Push first; the RETURN inject pops.
        poseStack.pushPose();

        poseStack.translate(0.0F, AVP_LIFT * drive, -AVP_EXTEND * drive);

        poseStack.rotateAround(
            Axis.XP.rotationDegrees(AVP_STAB_ROTATION * drive),
            0.0F,
            AVP_PIVOT_Y,
            AVP_PIVOT_Z
        );
    }

    /**
     * Points a spear's blade forward while a throw is charged: the cocked arm swings a single-bladed spear back over
     * the shoulder, so the item turns 180 degrees about its grip. Injected inside vanilla's own push/pop so it can't
     * leak. Local player only, like the arm pose it matches.
     */
    @Inject(
        method = "renderArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
        )
    )
    private void avp_predator$pointChargedThrowForward(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        HumanoidArm arm,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        var local = net.minecraft.client.Minecraft.getInstance().player;

        if (entity != local || local == null || !(stack.getItem() instanceof CombiStickItem) || stack != local.getUseItem()) {
            return;
        }

        if (!com.predator.client.input.CombiStickCharge.charging(local)) {
            return;
        }

        poseStack.rotateAround(Axis.XP.rotationDegrees(180.0F), 0.0F, 0.75F / 16.0F - 0.5F, 1.0F / 16.0F);
    }

    /** Pops the matrix pushed in the HEAD inject; without it the main-hand transform leaks onto the off-hand item. */
    @Inject(
        method = "renderArmWithItem",
        at = @At("RETURN")
    )
    private void avp_predator$popStabRotation(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        HumanoidArm arm,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        if (avp_predator$shouldStab(entity, stack)) {
            poseStack.popPose();
        }
    }

    /** Shared guard for the push and the pop: if only one fires, the pose stack goes out of balance. */
    private static boolean avp_predator$shouldStab(LivingEntity entity, ItemStack stack) {
        // Spears are CombiStickItems too, so they get the item's half of the stab as well as the arm's.
        if (!(stack.getItem() instanceof CombiStickItem)) {
            return false;
        }

        if (
            !(entity instanceof net.minecraft.world.entity.player.Player player)
                || !CombiStickItem.isExtendedInHand(player)
        ) {
            return false;
        }

        return player.getAttackAnim(
            net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)
        ) > 0.0F;
    }
}
