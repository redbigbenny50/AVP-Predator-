package com.predator.common.gameplay.wright;

import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * The catalog tables. Nov 8 - the Armorer (mount armour) and later the Mason (statues) reuse the Wright Table's block
 * entity, menu and screen: [stated] the Armorer is "a GUI with recipe list, like the Wright catalog". Only the list of
 * designs, the sets, the craft time and the menu type differ.
 * <p>
 * The kind is never saved: a table's block decides it, so a table can never end up holding another table's run.
 */
public enum CatalogKind {

    WRIGHT,
    ARMORER,
    MASON;

    /** {@return this table's designs, in catalog order} */
    public List<WrightCatalog.Design> designs() {
        return switch (this) {
            case WRIGHT -> WrightCatalog.designs();
            case ARMORER -> ArmorerCatalog.designs();
            case MASON -> MasonCatalog.designs();
        };
    }

    public @Nullable WrightCatalog.Design get(int index) {
        var designs = designs();
        return index >= 0 && index < designs.size() ? designs.get(index) : null;
    }

    /** Ticks to make one design: Wright 3 s, Armorer 20 s (the approved mock's TIME 20S). */
    public int craftTicks() {
        return switch (this) {
            case WRIGHT -> WrightCatalog.CRAFT_TICKS;
            case ARMORER -> ArmorerCatalog.CRAFT_TICKS;
            case MASON -> MasonCatalog.CRAFT_TICKS;
        };
    }

    /** The SETS column, without the leading ALL (the screen adds it). Each label fits the 71px set button. */
    public List<String> setLabels() {
        return switch (this) {
            case WRIGHT -> Arrays.stream(WrightSet.values()).map(WrightSet::label).toList();
            case ARMORER -> ArmorerCatalog.SET_LABELS;
            case MASON -> MasonCatalog.SET_LABELS;
        };
    }

    public MenuType<WrightTableMenu> menuType() {
        return switch (this) {
            case WRIGHT -> PredatorMenuTypes.wrightTable();
            case ARMORER -> PredatorMenuTypes.armorerTable();
            case MASON -> PredatorMenuTypes.masonTable();
        };
    }

    /** {@return the kind of table {@code block} is; anything else is a Wright Table} */
    public static CatalogKind of(Block block) {
        if (block == WrightBlocks.MASON_TABLE.get()) {
            return MASON;
        }

        return block == WrightBlocks.ARMORER_TABLE.get() ? ARMORER : WRIGHT;
    }

    /**
     * Nov 8 - {@code design}'s costs with the chosen statue replica (the Mason's STONE / IRON / GOLD toggle) added;
     * every other table's costs are just the design's.
     */
    public java.util.List<WrightCatalog.Cost> costs(WrightCatalog.Design design, int replica) {
        return this == MASON
            ? MasonCatalog.costs(design, com.predator.common.gameplay.statue.StatueReplica.byIndex(replica))
            : design.costs();
    }

    /** {@return the item a finished {@code design} makes, carrying the chosen replica on the Mason Table} */
    public net.minecraft.world.item.ItemStack result(WrightCatalog.Design design, int replica) {
        var stack = design.result();

        if (this == MASON && MasonCatalog.replicas(design)) {
            stack.set(
                com.predator.common.registry.init.PredatorDataComponents.STATUE_REPLICA.get(),
                com.predator.common.gameplay.statue.StatueReplica.byIndex(replica).id()
            );
        }

        return stack;
    }

    /** Whether the selected design shows the STONE / IRON / GOLD toggle. */
    public boolean hasReplicas(WrightCatalog.Design design) {
        return this == MASON && MasonCatalog.replicas(design);
    }
}
