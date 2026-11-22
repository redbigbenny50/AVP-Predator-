package com.predator.common.gameplay.wright.display;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.Predator;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * The Honour set's display pieces: the three holders players put real items on, and the four relics.
 * <p>
 * Every displayed item's placement is one {@link DisplaySlot} line here (model pixels from the centre of the origin
 * block, facing north), so tuning them after a look in game is a one-number edit.
 */
public final class DisplayBlocks {

    /** What each holder takes. Data tags: a pack can widen them. */
    public static final TagKey<Item> SKULL_RACK_HEADS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "skull_rack_heads")
    );

    public static final TagKey<Item> BIOMASKS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "biomasks")
    );

    public static final TagKey<Item> RACK_WEAPONS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "rack_weapons")
    );

    private static final List<BLibHolder<? extends Block>> ALL_LIST = new ArrayList<>();

    public static final List<BLibHolder<? extends Block>> ALL = Collections.unmodifiableList(ALL_LIST);

    /** 2 wide x 2 tall: six heads, three on each rail (the rails are at y 10 and 21; a head is 8 high). */
    public static final BLibHolder<DisplayBlock> SKULL_RACK = create(
        "skull_rack",
        wood(),
        DisplayLayout.holder(
            2,
            2,
            SKULL_RACK_HEADS,
            // [stated] Nov 8 - heads at 80%: at full size the 8px heads, 8px apart, touched.
            DisplaySlot.at(0, 14, 0, 0.8F),
            DisplaySlot.at(8, 14, 0, 0.8F),
            DisplaySlot.at(16, 14, 0, 0.8F),
            DisplaySlot.at(0, 25, 0, 0.8F),
            DisplaySlot.at(8, 25, 0, 0.8F),
            DisplaySlot.at(16, 25, 0, 0.8F)
        ),
        Shapes.block()
    );

    /** One yautja helmet on the post (post top at y 15). */
    public static final BLibHolder<DisplayBlock> BIOMASK_STAND = create(
        "biomask_stand",
        stone(),
        DisplayLayout.holder(1, 1, BIOMASKS, DisplaySlot.at(0, 20, 0, 1.0F)),
        Block.box(3, 0, 3, 13, 16, 13)
    );

    /** 2 wide: three weapons standing against the rails. */
    public static final BLibHolder<DisplayBlock> WEAPON_RACK = create(
        "weapon_rack",
        wood(),
        DisplayLayout.holder(
            2,
            1,
            RACK_WEAPONS,
            DisplaySlot.at(0, 11, -2, 1.0F).rotated(0, 0, 45),
            DisplaySlot.at(8, 11, -2, 1.0F).rotated(0, 0, 45),
            DisplaySlot.at(16, 11, -2, 1.0F).rotated(0, 0, 45)
        ),
        Block.box(0, 0, 4, 16, 16, 12)
    );

    public static final BLibHolder<DisplayBlock> CROSSED_COMBISTICKS = create(
        "crossed_combisticks",
        stone(),
        DisplayLayout.relic(
            List.of(item("combi_stick"), item("combi_stick")),
            DisplaySlot.at(0, 14, 0, 1.6F).rotated(0, 0, 28),
            DisplaySlot.at(0, 14, 0.6F, 1.6F).rotated(0, 0, -28)
        ),
        Block.box(1, 0, 1, 15, 16, 15)
    );

    public static final BLibHolder<DisplayBlock> GAUNTLET_RELIC = create(
        "gauntlet_relic",
        stone(),
        DisplayLayout.relic(List.of(item("gauntlet")), DisplaySlot.at(0, 17, 0, 0.9F).rotated(0, 0, 90)),
        Block.box(3, 0, 3, 13, 16, 13)
    );

    public static final BLibHolder<DisplayBlock> BATTLEAXE_STAND = create(
        "battleaxe_stand",
        stone(),
        DisplayLayout.relic(List.of(item("battleaxe")), DisplaySlot.at(0, 15, 0, 1.4F).rotated(0, 0, 180)),
        Block.box(2, 0, 2, 14, 16, 14)
    );

    public static final BLibHolder<DisplayBlock> HAND_CASTER_SHRINE = create(
        "hand_caster_shrine",
        stone(),
        DisplayLayout.relic(List.of(item("hand_caster")), DisplaySlot.at(0, 14, 0, 1.0F)),
        Block.box(0, 0, 2, 16, 14, 14)
    );

    /** Nov 7 - the twelve skin displays (1 leather each at the Wright Table). */
    private static final java.util.Map<Skin, BLibHolder<SkinDisplayBlock>> SKINS = skins();

    private static java.util.Map<Skin, BLibHolder<SkinDisplayBlock>> skins() {
        var map = new java.util.EnumMap<Skin, BLibHolder<SkinDisplayBlock>>(Skin.class);

        for (var skin : Skin.values()) {
            BLibHolder<SkinDisplayBlock> holder = PredatorBlocks.REGISTRY.createHolder(
                skin.blockId(),
                () -> new SkinDisplayBlock(skin, wood())
            );
            ALL_LIST.add(holder);
            map.put(skin, holder);
        }

        return java.util.Collections.unmodifiableMap(map);
    }

    public static BLibHolder<SkinDisplayBlock> skin(Skin skin) {
        return SKINS.get(skin);
    }

    private DisplayBlocks() {}

    /** Loading this class queues every holder; called before the block registry flushes. */
    public static void bootstrap() {}

    private static Supplier<ItemStack> item(String path) {
        // Looked up when drawn, so the holder never touches the item registry before it exists.
        return () -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, path)));
    }

    private static BLibHolder<DisplayBlock> create(
        String path,
        BlockBehaviour.Properties properties,
        DisplayLayout layout,
        VoxelShape shape
    ) {
        BLibHolder<DisplayBlock> holder = PredatorBlocks.REGISTRY.createHolder(path, () -> new DisplayBlock(layout, shape, properties));
        ALL_LIST.add(holder);
        return holder;
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion();
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .requiresCorrectToolForDrops()
            .strength(1.5F, 6.0F)
            .sound(SoundType.STONE)
            .noOcclusion();
    }
}
