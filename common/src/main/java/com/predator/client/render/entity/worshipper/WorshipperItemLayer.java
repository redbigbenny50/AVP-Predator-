package com.predator.client.render.entity.worshipper;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzBlockAndItemLayer;
import com.mojang.math.Axis;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * What a worshipper holds, drawn at the hand bones ({@code gRightItem} main hand, {@code gLeftItem} off hand) the way
 * avp_human's marines hold theirs.
 */
public class WorshipperItemLayer extends AzBlockAndItemLayer<UUID, WorshipperEntity> {

    @Override
    public ItemStack itemStackForBone(AzBone bone, WorshipperEntity animatable) {
        return switch (bone.getName()) {
            case "gRightItem" -> animatable.getItemBySlot(EquipmentSlot.MAINHAND);
            case "gLeftItem" -> animatable.getItemBySlot(EquipmentSlot.OFFHAND);
            default -> null;
        };
    }

    @Override
    protected ItemDisplayContext getTransformTypeForStack(AzBone bone, ItemStack stack, WorshipperEntity animatable) {
        return "gLeftItem".equals(bone.getName()) ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    @Override
    protected void renderItemForBone(
        AzRendererPipelineContext<UUID, WorshipperEntity> context,
        AzBone bone,
        ItemStack itemStack,
        WorshipperEntity animatable
    ) {
        // Lay the item out of the fist along the arm's forward direction.
        context.poseStack().mulPose(Axis.XP.rotationDegrees(270));
        context.poseStack().translate(0.0D, 0.1D, -0.1D);
        // Drawn here instead of through super: AzBlockAndItemLayer always passes leftHand=false, so off-hand items got
        // the right hand's display angles. Vanilla mirrors left-hand items through this flag.
        var displayContext = getTransformTypeForStack(bone, itemStack, animatable);
        net.minecraft.client.Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                animatable,
                itemStack,
                displayContext,
                displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                context.poseStack(),
                context.multiBufferSource(),
                animatable.level(),
                context.packedLight(),
                context.packedOverlay(),
                animatable.getId()
            );
    }
}
