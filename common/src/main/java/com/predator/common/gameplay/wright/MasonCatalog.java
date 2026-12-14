package com.predator.common.gameplay.wright;

import com.predator.common.gameplay.statue.StatueBlocks;
import com.predator.common.gameplay.statue.StatueKind;
import com.predator.common.gameplay.statue.StatueReplica;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What the Mason Table makes: the 40 statues. Costs follow the statue's size: grey polished village stone (4 a block of
 * height for a 1x1 statue, 12 for a 2x2) and 2 red (4 for a 2x2). The five weapon statues add their replica: 2 iron or
 * 2 gold ingots, or 1 more grey stone, picked with the STONE / IRON / GOLD toggle.
 */
public final class MasonCatalog {

    /** 5 s a statue. */
    public static final int CRAFT_TICKS = 100;

    public static final List<String> SET_LABELS = List.of(StatueKind.SETS);

    private static final List<WrightCatalog.Design> DESIGNS = new ArrayList<>();

    private static final List<WrightCatalog.Design> VIEW = Collections.unmodifiableList(DESIGNS);

    static {
        for (var kind : StatueKind.values()) {
            var grey = (kind.width() == 2 ? 12 : 4) * kind.height();
            var red = kind.width() == 2 ? 4 : 2;
            DESIGNS.add(
                new WrightCatalog.Design(
                    DESIGNS.size(),
                    kind.id(),
                    kind.set(),
                    StatueBlocks.get(kind),
                    List.of(
                        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), grey),
                        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), red)
                    ),
                    kind.label(),
                    kind.footprint()
                )
            );
        }
    }

    private MasonCatalog() {}

    public static List<WrightCatalog.Design> designs() {
        return VIEW;
    }

    public static StatueKind kind(WrightCatalog.Design design) {
        return StatueKind.values()[design.index()];
    }

    /** Whether the design's weapon can be carved as a stone, iron or gold replica (shows the toggle). */
    public static boolean replicas(WrightCatalog.Design design) {
        return kind(design).replicas();
    }

    /** The design's costs with the chosen replica's material added. */
    public static List<WrightCatalog.Cost> costs(WrightCatalog.Design design, StatueReplica replica) {
        if (!replicas(design)) {
            return design.costs();
        }

        var costs = new ArrayList<>(design.costs());

        switch (replica) {
            case IRON -> costs.add(new WrightCatalog.Cost(() -> Items.IRON_INGOT, 2));
            case GOLD -> costs.add(new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2));
            case STONE -> costs.set(0, new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), costs.get(0).count() + 1));
        }

        return costs;
    }

    /**
     * Whether the statue order matches {@link StatueKind}'s, which {@link #kind} relies on. Nothing calls it: the list
     * is built by walking {@link StatueKind#values()} in order, so it always holds. Kept for a test or a debug check.
     */
    static boolean consistent() {
        return DESIGNS.size() == StatueKind.values().length
            && Arrays.stream(StatueKind.values()).allMatch(kind -> DESIGNS.get(kind.ordinal()).id().equals(kind.id()));
    }
}
