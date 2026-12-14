package com.predator.client.render.layer;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzBlockAndItemLayer;
import com.mojang.math.Axis;
import com.predator.client.cloak.PredatorCloakRendering;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class YautjaItemLayer extends AzBlockAndItemLayer<UUID, Yautja> {

    /**
     * The bone the main-hand item is drawn on. {@code gLeftHoldWeapon} is correct: in this model the "Right" bones sit
     * at negative x and render on the entity's left. {@code attack.melee.weapon} swings {@code gLeftArm} hardest, so
     * the clip and weapon hand agree.
     */
    private static final String WEAPON_HAND = "gLeftHoldWeapon";

    // Battleaxe grip: puts the axe's gGrabHere point on the hand bone by undoing the item display translation,
    // vanilla's
    // -0.5 centring and BLib's useNewOffset shift. BLib bakes pivots with X negated, so the grab X is mirrored.
    // DISPLAY_Y_PX must match models/item/battleaxe.json's thirdperson_righthand translation.

    /** gGrabHere's pivot in the geo, in pixels, exactly as authored. */
    private static final float GRAB_X_PX = 0.1F;

    private static final float GRAB_Y_PX = 0.5F;

    private static final float GRAB_Z_PX = -0.1F;

    /**
     * The item model's thirdperson_righthand translation Y, pixels. Keep in step with battleaxe.json; the yautja undoes
     * it, so changing the player's grip does not move the yautja's.
     */
    private static final float DISPLAY_Y_PX = 7.5F;

    /** Net Y shift of vanilla's -0.5 centring plus BLib's useNewOffset (which adds nothing on Y), blocks. */
    private static final float PIPELINE_Y = -0.5F;

    /** Turns the haft to lie along the hand. Same family as the flat weapons' 270 so it starts from a known pose. */
    public static float BATTLEAXE_ROT_X = 270.0F;

    public static float BATTLEAXE_ROT_Y = 0.0F;

    public static float BATTLEAXE_ROT_Z = 0.0F;

    /** Extra nudge AFTER the grab alignment, in blocks, for fine adjustment. Zero means "grab point on the bone". */
    public static float BATTLEAXE_NUDGE_X = 0.0F;

    public static float BATTLEAXE_NUDGE_Y = 0.0F;

    public static float BATTLEAXE_NUDGE_Z = 0.0F;

    /** Size. The alignment is scale-invariant, so changing this does not move the grab point. */
    public static float BATTLEAXE_SCALE = 1.0F;

    private static void alignBattleaxe(AzRendererPipelineContext<UUID, Yautja> context) {
        var pose = context.poseStack();

        pose.mulPose(Axis.XP.rotationDegrees(BATTLEAXE_ROT_X));
        pose.mulPose(Axis.YP.rotationDegrees(BATTLEAXE_ROT_Y));
        pose.mulPose(Axis.ZP.rotationDegrees(BATTLEAXE_ROT_Z));
        pose.scale(BATTLEAXE_SCALE, BATTLEAXE_SCALE, BATTLEAXE_SCALE);

        // The grab point as BLib bakes it - X mirrored - in blocks.
        var grabX = -GRAB_X_PX / 16.0F;
        var grabY = GRAB_Y_PX / 16.0F;
        var grabZ = GRAB_Z_PX / 16.0F;

        // Undo the display translation, the pipeline centring and the grab offset, so the grab lands on the bone.
        pose.translate(-grabX, -(DISPLAY_Y_PX / 16.0F + PIPELINE_Y + grabY), -grabZ);
        pose.translate(BATTLEAXE_NUDGE_X, BATTLEAXE_NUDGE_Y, BATTLEAXE_NUDGE_Z);
    }

    @Override
    public ItemStack itemStackForBone(AzBone bone, Yautja animatable) {
        return switch (bone.getName()) {
            case WEAPON_HAND -> animatable.getItemBySlot(EquipmentSlot.MAINHAND);
            default -> null;
        };
    }

    @Override
    protected ItemDisplayContext getTransformTypeForStack(AzBone bone, ItemStack stack, Yautja animatable) {
        return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    @Override
    protected void renderItemForBone(
        AzRendererPipelineContext<UUID, Yautja> context,
        AzBone bone,
        ItemStack itemStack,
        Yautja animatable
    ) {
        if (itemStack.getItem() instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem) {
            alignBattleaxe(context);
        } else {
            context.poseStack().mulPose(Axis.XP.rotationDegrees(270));
            context.poseStack().mulPose(Axis.YP.rotationDegrees(0));
            context.poseStack().mulPose(Axis.ZP.rotationDegrees(0f));
            context.poseStack().translate(0.0D, 0.1D, -0.1D);
        }

        // Mark the held-item draw. The weapon itself is still cloaked with the body (owner's ruling); the mark only
        // keeps an entity drawn from inside the item draw from being cloaked twice.
        // try/finally so a throw cannot leave every later entity uncloakable.
        PredatorCloakRendering.beginHeldItem();

        try {
            super.renderItemForBone(context, bone, itemStack, animatable);
        } finally {
            PredatorCloakRendering.endHeldItem();
        }
    }
}
