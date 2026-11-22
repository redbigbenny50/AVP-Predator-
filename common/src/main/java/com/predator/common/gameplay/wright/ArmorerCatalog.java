package com.predator.common.gameplay.wright;

import com.predator.common.gameplay.item.mount.MountArmor;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Nov 8 - what the Armorer Table makes: horse and dog armour, in the approved recipes.
 * <table>
 * <caption>Armorer designs and their costs</caption>
 * <tr>
 * <th>Design</th>
 * <th>Cost</th>
 * </tr>
 * <tr>
 * <td>Netherite horse</td>
 * <td>diamond horse armour + 2 netherite ingots</td>
 * </tr>
 * <tr>
 * <td>Veritanium horse</td>
 * <td>10 veritanium shards + 2 leather</td>
 * </tr>
 * <tr>
 * <td>Iron / gold / diamond dog</td>
 * <td>5 of the material + 1 leather</td>
 * </tr>
 * <tr>
 * <td>Netherite dog</td>
 * <td>diamond dog armour + 1 netherite ingot</td>
 * </tr>
 * <tr>
 * <td>Veritanium dog</td>
 * <td>6 veritanium shards + 1 leather</td>
 * </tr>
 * </table>
 */
public final class ArmorerCatalog {

    /** 20 s a piece, the approved mock's TIME 20S. */
    public static final int CRAFT_TICKS = 400;

    public static final int HORSE = 0;

    public static final int DOG = 1;

    public static final List<String> SET_LABELS = List.of("HORSE", "DOG");

    private static final List<WrightCatalog.Design> DESIGNS = new ArrayList<>();

    private static final List<WrightCatalog.Design> VIEW = Collections.unmodifiableList(DESIGNS);

    static {
        add(MountArmor.NETHERITE_HORSE, "NETHERITE", cost(() -> Items.DIAMOND_HORSE_ARMOR, 1), cost(() -> Items.NETHERITE_INGOT, 2));
        add(MountArmor.VERITANIUM_HORSE, "VERITANIUM", cost(PredatorItems.VERITANIUM_SHARD, 10), cost(() -> Items.LEATHER, 2));
        add(MountArmor.IRON_DOG, "IRON", cost(() -> Items.IRON_INGOT, 5), cost(() -> Items.LEATHER, 1));
        add(MountArmor.GOLD_DOG, "GOLD", cost(() -> Items.GOLD_INGOT, 5), cost(() -> Items.LEATHER, 1));
        add(MountArmor.DIAMOND_DOG, "DIAMOND", cost(() -> Items.DIAMOND, 5), cost(() -> Items.LEATHER, 1));
        add(
            MountArmor.NETHERITE_DOG,
            "NETHERITE",
            cost(PredatorItems.MOUNT_ARMOR.get(MountArmor.DIAMOND_DOG), 1),
            cost(() -> Items.NETHERITE_INGOT, 1)
        );
        add(MountArmor.VERITANIUM_DOG, "VERITANIUM", cost(PredatorItems.VERITANIUM_SHARD, 6), cost(() -> Items.LEATHER, 1));
    }

    private ArmorerCatalog() {}

    private static WrightCatalog.Cost cost(Supplier<? extends ItemLike> item, int count) {
        return new WrightCatalog.Cost(item, count);
    }

    private static void add(MountArmor kind, String label, WrightCatalog.Cost... costs) {
        DESIGNS.add(
            new WrightCatalog.Design(
                DESIGNS.size(),
                kind.id(),
                kind.isHorse() ? HORSE : DOG,
                PredatorItems.MOUNT_ARMOR.get(kind),
                List.of(costs),
                label,
                kind.isHorse() ? "HORSE" : "DOG"
            )
        );
    }

    public static List<WrightCatalog.Design> designs() {
        return VIEW;
    }

    /**
     * The preview's stat lines beside the item (the approved mock: "ARMOR 13", "ACID PROOF"). Each fits the 65px
     * between the preview item and the frame's edge in the vanilla font.
     */
    public static List<String> stats(WrightCatalog.Design design) {
        for (var kind : MountArmor.values()) {
            if (kind.id().equals(design.id())) {
                var lines = new ArrayList<String>();
                lines.add("ARMOR " + kind.armor());

                if (kind.durability() > 0) {
                    lines.add("LASTS " + kind.durability());
                }

                if (kind.veritanium()) {
                    lines.add("ACID PROOF");
                } else if (kind.metal().equals("netherite")) {
                    lines.add("KB RESIST");
                }

                return lines;
            }
        }

        return List.of();
    }
}
