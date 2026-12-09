package com.predator.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts a Gigeresque facehugger latched onto a yautja or unmasked worshipper on its face. Gigeresque only places huggers
 * for hosts in its own head-data table and otherwise leaves them atop the hitbox, above the head. This uses avp_alien's
 * yautja head numbers (copied, so avp_alien isn't needed) and Gigeresque's own face math, so it follows head turns.
 * {@code @Pseudo}, {@code require = 0}: no-op without Gigeresque. Typed method and bridge both match; the first places
 * the hugger and cancels.
 */
@Pseudo
@Mixin(targets = "mods.cybercat.gigeresque.client.entity.model.FacehuggerModelRenderer", remap = false)
public abstract class MixinGigFacehuggerModelRenderer_YautjaFace {

    @Inject(method = "applyRotations", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void avp_predator$placeOnHostFace(
        @Coerce Entity facehugger,
        PoseStack poseStack,
        float ageInTicks,
        float rotationYaw,
        float partialTick,
        float nativeScale,
        CallbackInfo ci
    ) {
        if (!facehugger.isPassenger() || !(facehugger.getVehicle() instanceof net.minecraft.world.entity.LivingEntity host)) {
            return;
        }

        var head = com.predator.compatibility.gigeresque.GigeresqueHostHeads.of(host);

        if (head == null) {
            return;
        }

        var bodyYaw = Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot);
        var headYaw = Mth.rotLerp(partialTick, host.yHeadRotO, host.yHeadRot) - bodyYaw;
        var headPitch = Mth.rotLerp(partialTick, host.getXRot(), host.xRotO);

        poseStack.mulPose(Axis.YN.rotationDegrees(bodyYaw));
        poseStack.translate(head.pivotX(), head.pivotY() - host.getBbHeight(), -head.pivotZ());
        poseStack.mulPose(Axis.YN.rotationDegrees(headYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(headPitch));
        poseStack.translate(-head.pivotX(), -head.pivotY() + host.getBbHeight(), head.pivotZ());
        // A Gigeresque hugger is a little taller than avp_alien's (0.3 vs 0.25): out by the difference.
        poseStack.translate(
            0.0,
            head.vertical(),
            head.face() + facehugger.getBbHeight() - com.predator.compatibility.gigeresque.GigeresqueHostHeads.REFERENCE_HUGGER_HEIGHT
        );

        ci.cancel();
    }
}
