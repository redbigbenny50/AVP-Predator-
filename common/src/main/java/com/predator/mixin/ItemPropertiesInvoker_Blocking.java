package com.predator.mixin;

import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens vanilla's private item-property registration on both loaders: shield blocking, dye colours, bow pull stages and
 * the whip's extended sprite. The same invoker avp_alien uses for its head shields, under this mod's own name.
 */
@Mixin(ItemProperties.class)
public interface ItemPropertiesInvoker_Blocking {

    @Invoker("register")
    static void avp_predator$register(Item item, ResourceLocation id, ClampedItemPropertyFunction property) {
        throw new AssertionError();
    }
}
