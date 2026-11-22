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
 * Nov 8 - a helmet on a display or shelf shown as it looks WORN, not as its inventory icon ([stated] "the bionask stand
 * is supposed to show the model not a 2d image").
 * <p>
 * A helmet's real 3D shape is its armor model, drawn on a head; its item model is usually a flat icon (the yautja
 * biomask's is). So the helmet is worn by an invisible armor stand: vanilla's armor layer still draws armor on an
 * invisible stand (only the body is skipped, base plate included), and it is where both loaders draw AzureLib armor -
 * NeoForge through its armor-model extension, Fabric through BLib's armor-layer mixin - so vanilla, AzureLib and other
 * mods' helmets all look exactly as worn. Skulls are not ArmorItems and stay on the item path: they are 3D already.
 * <p>
 * The pose's origin is where the helmet's BASE rests (a peg top, a shelf surface), facing north: the front faces -z,
 * the frame both the display and shelf renderers draw in.
 */
public final class WornHelmetRenderer {

    /** An armor stand's head bottom above its feet: 24 pixels. */
    private static final double HEAD_BOTTOM = 24.0D / 16.0D;

    /**
     * Nov 9 - held weakly. The stand keeps the level it was made in; a strong static field kept that whole client level
     * (chunks included) alive after leaving a world, until a helmet was drawn in the next one. Weak, it is freed with
     * the level and simply rebuilt the next time a helmet is drawn.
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
