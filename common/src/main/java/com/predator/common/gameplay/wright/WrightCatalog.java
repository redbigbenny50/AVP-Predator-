package com.predator.common.gameplay.wright;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Everything the Wright Table can make, in catalog order.
 * <p>
 * Phase 1 holds the Honour pieces that are plain block models. Each later phase adds its set here; nothing else in the
 * table, the menu, the screen or the recipe viewers needs to change when it does.
 * <h2>Costs</h2> A cost line is an exact item and a count, checked when crafting starts and paid when each piece
 * finishes. They come from the four material groups he named (dyes and colourful items, the village stone, stripped
 * jungle logs, jungle planks) plus bone, leather, wool and the metals and gems where a piece shows them.
 */
public final class WrightCatalog {

    /** The most cost lines any design has. The menu syncs one HAVE count per line, so this sizes its data slots. */
    public static final int MAX_PARTS = 6;

    /** Ticks to make one piece. */
    public static final int CRAFT_TICKS = 60;

    public record Cost(
        Supplier<? extends ItemLike> item,
        int count
    ) {

        public Item asItem() {
            return item.get().asItem();
        }

        public ItemStack stack() {
            return new ItemStack(asItem(), count);
        }
    }

    /**
     * @param label     the screen's short upper-case name - it must fit beside the footprint above the preview, so it
     *                  is reworded short rather than ever drawn smaller (the GUI text rule)
     * @param footprint shown right of the label: {@code 1X1}, {@code 2X1} or {@code WALL}
     */
    /**
     * One thing a catalog table can make.
     * <p>
     * Nov 8 - shared by every catalog table (Wright, Armorer, Mason; see {@link CatalogKind}), so the result is any
     * item, not only a furniture block, and the set is an index into that table's own set list.
     *
     * @param set an index into {@link CatalogKind#setLabels()} of the table that makes it
     */
    public record Design(
        int index,
        String id,
        int set,
        Supplier<? extends ItemLike> item,
        List<Cost> costs,
        String label,
        String footprint
    ) {

        public ItemStack result() {
            return new ItemStack(item.get().asItem());
        }
    }

    private static final List<Design> DESIGNS = new ArrayList<>();

    private static final List<Design> VIEW = Collections.unmodifiableList(DESIGNS);

    private WrightCatalog() {}

    private static Cost cost(Supplier<? extends ItemLike> item, int count) {
        return new Cost(item, count);
    }

    private static Cost cost(ItemLike item, int count) {
        return new Cost(() -> item, count);
    }

    private static void add(String id, WrightSet set, Supplier<? extends Block> block, String label, String footprint, Cost... costs) {
        if (costs.length > MAX_PARTS) {
            throw new IllegalStateException("Wright design " + id + " has more than " + MAX_PARTS + " cost lines");
        }

        DESIGNS.add(new Design(DESIGNS.size(), id, set.ordinal(), block, List.of(costs), label, footprint));
    }

    static {
        add(
            "spine_trophy",
            WrightSet.HONOUR,
            WrightBlocks.SPINE_TROPHY,
            "SPINE TROPHY",
            "WALL",
            cost(Items.BONE, 6),
            cost(Items.GOLD_NUGGET, 2)
        );
        add(
            "warrior_mask_wall",
            WrightSet.HONOUR,
            WrightBlocks.WARRIOR_MASK_WALL,
            "MASK WALL",
            "WALL",
            cost(PredatorBlocks.RED_VILLAGE_STONE.base(), 2),
            cost(Items.JUNGLE_PLANKS, 4),
            cost(Items.GOLD_NUGGET, 3),
            cost(Items.RED_DYE, 2),
            cost(Items.CYAN_DYE, 1),
            cost(Items.FEATHER, 4)
        );
        add(
            "blooding_stone",
            WrightSet.HONOUR,
            WrightBlocks.BLOODING_STONE,
            "BLOODING STONE",
            "1X1",
            cost(PredatorBlocks.RED_VILLAGE_STONE.base(), 4),
            cost(Items.RED_DYE, 2),
            cost(Items.LIME_DYE, 1)
        );
        add(
            "hunt_tally_board",
            WrightSet.HONOUR,
            WrightBlocks.HUNT_TALLY_BOARD,
            "TALLY BOARD",
            "1X1",
            cost(Items.JUNGLE_PLANKS, 3),
            cost(Items.SKELETON_SKULL, 1)
        );
        add(
            "pelt_hanging",
            WrightSet.HONOUR,
            WrightBlocks.PELT_HANGING,
            "PELT HANGING",
            "WALL",
            cost(Items.LEATHER, 4),
            cost(Items.YELLOW_DYE, 1),
            cost(Items.BLACK_DYE, 1),
            cost(Items.STRIPPED_JUNGLE_LOG, 1)
        );
        add(
            "honour_banner",
            WrightSet.HONOUR,
            WrightBlocks.HONOUR_BANNER,
            "HONOUR BANNER",
            "WALL",
            cost(Items.RED_WOOL, 3),
            cost(Items.GOLD_NUGGET, 3),
            cost(Items.STRIPPED_JUNGLE_LOG, 1)
        );
        add(
            "champions_pedestal",
            WrightSet.HONOUR,
            WrightBlocks.CHAMPIONS_PEDESTAL,
            "CHAMPION PLINTH",
            "1X1",
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
            cost(Items.GOLD_INGOT, 2),
            cost(Items.EMERALD, 1)
        );
        add(
            "necklace_stand",
            WrightSet.HONOUR,
            WrightBlocks.NECKLACE_STAND,
            "NECKLACE STAND",
            "1X1",
            cost(Items.JUNGLE_PLANKS, 2),
            cost(Items.STRIPPED_JUNGLE_LOG, 1),
            cost(Items.BONE, 3),
            cost(Items.GOLD_NUGGET, 3)
        );

        // Nov 7 - holders that take real items, and the relics (which show their own).
        add(
            "skull_rack",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.display.DisplayBlocks.SKULL_RACK,
            "HEAD RACK",
            "2X2",
            cost(Items.STRIPPED_JUNGLE_LOG, 4),
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
        );
        add(
            "biomask_stand",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.display.DisplayBlocks.BIOMASK_STAND,
            "BIOMASK STAND",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
            cost(Items.STRIPPED_JUNGLE_LOG, 1)
        );
        add(
            "weapon_rack",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.display.DisplayBlocks.WEAPON_RACK,
            "WEAPON RACK",
            "2X1",
            cost(Items.STRIPPED_JUNGLE_LOG, 3),
            cost(Items.JUNGLE_PLANKS, 3)
        );
        add(
            "crossed_combisticks",
            WrightSet.RELICS,
            com.predator.common.gameplay.wright.display.DisplayBlocks.CROSSED_COMBISTICKS,
            "CROSSED STICKS",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
            cost(Items.IRON_INGOT, 2)
        );
        add(
            "gauntlet_relic",
            WrightSet.RELICS,
            com.predator.common.gameplay.wright.display.DisplayBlocks.GAUNTLET_RELIC,
            "GAUNTLET RELIC",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
            cost(Items.GOLD_INGOT, 1),
            cost(Items.RED_WOOL, 1),
            cost(Items.IRON_INGOT, 2)
        );
        add(
            "battleaxe_stand",
            WrightSet.RELICS,
            com.predator.common.gameplay.wright.display.DisplayBlocks.BATTLEAXE_STAND,
            "AXE STAND",
            "1X1",
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
            cost(Items.OBSIDIAN, 1),
            cost(Items.IRON_INGOT, 2)
        );
        add(
            "hand_caster_shrine",
            WrightSet.RELICS,
            com.predator.common.gameplay.wright.display.DisplayBlocks.HAND_CASTER_SHRINE,
            "CASTER SHRINE",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
            cost(Items.EMERALD, 1),
            cost(Items.IRON_INGOT, 2)
        );

        // Nov 7 - skin displays: one leather each, pick the skin.
        for (var skin : com.predator.common.gameplay.wright.display.Skin.values()) {
            add(
                skin.blockId(),
                WrightSet.HONOUR,
                com.predator.common.gameplay.wright.display.DisplayBlocks.skin(skin),
                skin.label(),
                skin.footprint(),
                cost(Items.LEATHER, 1)
            );
        }

        // Nov 7 - skull stands: a polished village-stone plinth and an iron post, one size per skull group.
        // Nov 8 - the stone and ornate pieces (Temple, Homes, Village, Ornate).
        for (var entry : com.predator.common.gameplay.wright.piece.StonePieces.CATALOG) {
            add(entry.id(), entry.set(), entry.block(), entry.label(), entry.footprint(), entry.costs());
        }

        // Nov 8 - the arena: made at the Wright Table, in the Temple set.
        add(
            "arena_altar",
            WrightSet.TEMPLE,
            com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR,
            "ARENA ALTAR",
            "3X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 8),
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 6),
            cost(Items.GOLD_INGOT, 4),
            cost(Items.PRISMARINE_SHARD, 4)
        );
        add(
            "arena_totem",
            WrightSet.TEMPLE,
            com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM,
            "ARENA TOTEM",
            "1X2",
            cost(Items.BONE_BLOCK, 2),
            cost(Items.GOLD_INGOT, 1),
            cost(Items.FEATHER, 4),
            cost(Items.RED_DYE, 1),
            cost(Items.CYAN_DYE, 1)
        );
        // Nov 10 - the ovomorph pedestal: the altar's stone, terracotta-trimmed, with an iron lid and lift.
        add(
            "ovomorph_pedestal",
            WrightSet.TEMPLE,
            com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL,
            "EGG PEDESTAL",
            "3X3",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 6),
            cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 3),
            cost(Items.IRON_INGOT, 3),
            cost(Items.REDSTONE, 2)
        );

        add(
            "small_skull_stand",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.skull.XenoSkulls.stand(com.predator.common.gameplay.wright.skull.TrophyStandSize.SMALL),
            "SMALL STAND",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
            cost(Items.IRON_NUGGET, 4)
        );
        add(
            "medium_skull_stand",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.skull.XenoSkulls.stand(com.predator.common.gameplay.wright.skull.TrophyStandSize.MEDIUM),
            "MEDIUM STAND",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
            cost(Items.IRON_INGOT, 1)
        );
        add(
            "large_skull_stand",
            WrightSet.HONOUR,
            com.predator.common.gameplay.wright.skull.XenoSkulls.stand(com.predator.common.gameplay.wright.skull.TrophyStandSize.LARGE),
            "LARGE STAND",
            "1X1",
            cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
            cost(Items.IRON_INGOT, 2)
        );
    }

    public static List<Design> designs() {
        return VIEW;
    }

    public static @Nullable Design get(int index) {
        return index >= 0 && index < DESIGNS.size() ? DESIGNS.get(index) : null;
    }

    /** Lets the recipe viewers and the creative tab walk the blocks without knowing about the catalog. */
    public static List<BLibHolder<? extends Block>> blocks() {
        return WrightBlocks.DECOR;
    }
}
