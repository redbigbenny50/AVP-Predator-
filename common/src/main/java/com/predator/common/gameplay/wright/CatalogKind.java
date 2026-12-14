package com.predator.common.gameplay.wright;

import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * The catalog tables: the Armorer (mount armour) and Mason (statues) reuse the Wright Table's block entity, menu and
 * screen; only the designs, sets, craft time and menu type differ. The kind is never saved: the table's block decides
 * it.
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

    /** {@return the design with this id, or null if this table no longer has it} Saves use the id, not the index. */
    public @Nullable WrightCatalog.Design byId(String id) {
        for (var design : designs()) {
            if (design.id().equals(id)) {
                return design;
            }
        }

        return null;
    }

    /** Ticks to make one design: Wright 3 s, Mason 5 s, Armorer 20 s. */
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
     * {@code design}'s costs with the chosen statue replica (the Mason's STONE / IRON / GOLD toggle) added; every other
     * table's costs are just the design's.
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
