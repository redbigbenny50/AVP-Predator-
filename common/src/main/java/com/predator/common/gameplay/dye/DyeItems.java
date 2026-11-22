package com.predator.common.gameplay.dye;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** The sixteen dye buckets: {@code <color>_dye_bucket}. */
public final class DyeItems {

    private static final BLibRegistry<Item> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final Map<DyeColor, BLibHolder<DyeBucketItem>> BUCKETS = new EnumMap<>(DyeColor.class);

    static {
        for (var color : DyeColor.values()) {
            BUCKETS.put(
                color,
                REGISTRY.createHolder(color.getName() + "_dye_bucket", () -> new DyeBucketItem(color, new Item.Properties()))
            );
        }
    }

    private DyeItems() {}

    public static BLibHolder<DyeBucketItem> bucket(DyeColor color) {
        return BUCKETS.get(color);
    }

    public static Collection<BLibHolder<DyeBucketItem>> buckets() {
        return Collections.unmodifiableCollection(BUCKETS.values());
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
