package com.predator.common.gameplay.wright.display;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * What a display piece is: its footprint in blocks (width runs to the piece's right as you face its front, height up),
 * where its items sit, and either which items players may put on it ({@code accepts}) or the items it always shows
 * ({@code fixed}, for relics - nothing can be added or taken).
 */
public record DisplayLayout(
    int width,
    int height,
    List<DisplaySlot> slots,
    @Nullable TagKey<Item> accepts,
    List<Supplier<ItemStack>> fixed
) {

    public static DisplayLayout holder(int width, int height, TagKey<Item> accepts, DisplaySlot... slots) {
        return new DisplayLayout(width, height, List.of(slots), accepts, List.of());
    }

    public static DisplayLayout relic(List<Supplier<ItemStack>> fixed, DisplaySlot... slots) {
        return new DisplayLayout(1, 1, List.of(slots), null, fixed);
    }

    public boolean isRelic() {
        return !fixed.isEmpty();
    }
}
