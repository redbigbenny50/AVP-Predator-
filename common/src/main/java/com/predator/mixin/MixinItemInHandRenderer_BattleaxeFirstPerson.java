package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.common.gameplay.item.battleaxe.BattleaxeItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the off-hand arm in first person while the battleaxe is held. First person only: in third person the worn
 * gauntlet is drawn by the arm rig, which this doesn't touch.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer_BattleaxeFirstPerson {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void avp_predator$hideOffHandWhileTwoHanded(
        AbstractClientPlayer player,
        float partialTick,
        float pitch,
        InteractionHand hand,
        float swingProgress,
        ItemStack stack,
        float equipProgress,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo callback
    ) {
        if (hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof BattleaxeItem) {
            callback.cancel();
        }
    }

    /** First person, raised: the axe tips back over the shoulder. */
    private static final float AVP_FP_RAISE_DEGREES = 50.0F;

    /** First person, struck: driven down, negative X, the same direction as vanilla's own chop. */
    private static final float AVP_FP_STRIKE_DEGREES = -45.0F;

    /**
     * The slam pose in first person: raised while airborne, slammed down on landing. Hooked at the end of
     * applyItemArmTransform, where the pose sits at the hand, so the axe turns about the grip.
     */
    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void avp_predator$slamFirstPerson(
        PoseStack poseStack,
        net.minecraft.world.entity.HumanoidArm arm,
        float equipProgress,
        CallbackInfo callback
    ) {
        var player = net.minecraft.client.Minecraft.getInstance().player;

        if (player == null || arm != player.getMainArm() || !(player.getMainHandItem().getItem() instanceof BattleaxeItem)) {
            return;
        }

        var partial = net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        var slam = com.predator.common.gameplay.item.battleaxe.BattleaxeSlamPose.of(
            player.getMainHandItem(),
            (double) player.level().getGameTime() + partial,
            player
        );

        if (!slam.active()) {
            return;
        }

        poseStack.translate(0.0F, 0.12F * slam.raise(), 0.0F);
        poseStack.mulPose(
            com.mojang.math.Axis.XP.rotationDegrees(slam.raise() * AVP_FP_RAISE_DEGREES + slam.strike() * AVP_FP_STRIKE_DEGREES)
        );
    }
}
