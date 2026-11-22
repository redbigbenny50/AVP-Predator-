package com.predator.common.gameplay.wright;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * The chests and barrels touching a Wright Table, which it reads materials from as well as its own storage.
 * <p>
 * Only chests (trapped chests included) and barrels count - not hoppers, furnaces or other tables. A double chest is
 * read as one container through {@link ChestBlock#getContainer}, and listed once even when the table touches both
 * halves (its partner's position is marked as covered).
 */
public final class WrightTableSources {

    private WrightTableSources() {}

    public static List<Container> touching(Level level, BlockPos pos) {
        var found = new ArrayList<Container>(6);
        var coveredChests = new java.util.HashSet<BlockPos>(4);

        for (var direction : Direction.values()) {
            var neighbour = pos.relative(direction);

            if (!level.isLoaded(neighbour)) {
                continue;
            }

            var entity = level.getBlockEntity(neighbour);

            if (entity instanceof ChestBlockEntity) {
                var state = level.getBlockState(neighbour);

                if (state.getBlock() instanceof ChestBlock chest && !coveredChests.contains(neighbour)) {
                    var container = ChestBlock.getContainer(chest, state, level, neighbour, true);

                    if (container != null) {
                        coveredChests.add(neighbour.immutable());

                        // The other half of a double chest is the same container: never read it twice.
                        if (state.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
                            coveredChests.add(neighbour.relative(ChestBlock.getConnectedDirection(state)).immutable());
                        }

                        found.add(container);
                    }
                }
            } else if (entity instanceof BarrelBlockEntity barrel) {
                found.add(barrel);
            }
        }

        return found;
    }

}
