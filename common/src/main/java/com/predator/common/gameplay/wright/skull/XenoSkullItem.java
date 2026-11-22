package com.predator.common.gameplay.wright.skull;

import net.minecraft.core.Direction;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;

/** One item per caste: placed on a floor it is a {@link XenoSkullBlock}, on a wall a {@link XenoWallSkullBlock}. */
public class XenoSkullItem extends StandingAndWallBlockItem {

    private final XenoSkullCaste caste;

    public XenoSkullItem(XenoSkullCaste caste, Block floor, Block wall, Properties properties) {
        super(floor, wall, properties, Direction.DOWN);
        this.caste = caste;
    }

    public XenoSkullCaste caste() {
        return caste;
    }
}
