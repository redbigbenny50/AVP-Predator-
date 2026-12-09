package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Draws a helmet on a display or shelf as it looks worn rather than as its flat item icon. An invisible armor stand
 * wears it, so the armor layer draws vanilla, AzureLib and other mods' helmets exactly as worn on both loaders.
 * <p>
 * The pose's origin is where the helmet's base rests (a peg top, a shelf surface), facing north (front toward -z).
 */
public final class WornHelmetRenderer {

    /** An armor stand's head bottom above its feet: 24 pixels. */
    private static final double HEAD_BOTTOM = 24.0D / 16.0D;

    /**
     * Held weakly: the stand references its level, so a strong field would keep the old client level alive after
     * leaving a world. It is rebuilt the next time a helmet is drawn.
     */
    private static java.lang.ref.WeakReference<ArmorStand> wearerRef = new java.lang.ref.WeakReference<>(null);

    private WornHelmetRenderer() {}

    /** True for a helmet that should be drawn worn. */
    public static boolean handles(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.HEAD;
    }

    public static void render(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, Level level) {
        if (level == null) {
            return;
        }

        var wearer = wearerRef.get();

        if (wearer == null || wearer.level() != level) {
            wearer = new ArmorStand(EntityType.ARMOR_STAND, level);
            wearerRef = new java.lang.ref.WeakReference<>(wearer);
            wearer.setInvisible(true);
            // Facing north. Every rotation and its previous-tick value, so nothing interpolates.
            wearer.setYRot(180.0F);
            wearer.yRotO = 180.0F;
            wearer.setYBodyRot(180.0F);
            wearer.yBodyRotO = 180.0F;
            wearer.setYHeadRot(180.0F);
            wearer.yHeadRotO = 180.0F;
        }

        wearer.setItemSlot(EquipmentSlot.HEAD, stack);
        pose.pushPose();
        pose.translate(0.0D, -HEAD_BOTTOM, 0.0D);
        // The entity's own renderer, not the dispatcher: no shadow, fire or hitbox drawn at the stand's world origin.
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(wearer).render(wearer, 180.0F, 0.0F, pose, buffers, light);
        pose.popPose();
        wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
    }
}
