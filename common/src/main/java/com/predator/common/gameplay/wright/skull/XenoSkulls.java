package com.predator.common.gameplay.wright.skull;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The xeno skull trophies and their stands, registered through {@link PredatorBlocks#REGISTRY}.
 * <p>
 * Per caste: {@code <caste>_skull} (floor) and {@code <caste>_wall_skull} (wall), one item {@code <caste>_skull} that
 * places either. Nov 29 - the boss heads and trophies use their own names ({@link XenoSkullCaste#path()}). Stands:
 * {@code small_skull_stand}, {@code medium_skull_stand}, {@code large_skull_stand}.
 */
public final class XenoSkulls {

    private static final Map<XenoSkullCaste, BLibHolder<XenoSkullBlock>> FLOOR_MAP = new EnumMap<>(XenoSkullCaste.class);

    private static final Map<XenoSkullCaste, BLibHolder<XenoWallSkullBlock>> WALL_MAP = new EnumMap<>(XenoSkullCaste.class);

    private static final Map<TrophyStandSize, BLibHolder<TrophyStandBlock>> STAND_MAP = new EnumMap<>(TrophyStandSize.class);

    private static final List<BLibHolder<? extends Block>> ALL_SKULL_BLOCKS = new ArrayList<>();

    static {
        for (var caste : XenoSkullCaste.values()) {
            BLibHolder<XenoSkullBlock> floor = PredatorBlocks.REGISTRY.createHolder(
                caste.path(),
                () -> new XenoSkullBlock(caste, skull())
            );
            BLibHolder<XenoWallSkullBlock> wall = PredatorBlocks.REGISTRY.createHolder(
                caste.wallPath(),
                () -> new XenoWallSkullBlock(caste, skull())
            );
            FLOOR_MAP.put(caste, floor);
            WALL_MAP.put(caste, wall);
            ALL_SKULL_BLOCKS.add(floor);
            ALL_SKULL_BLOCKS.add(wall);
        }

        for (var size : TrophyStandSize.values()) {
            BLibHolder<TrophyStandBlock> stand = PredatorBlocks.REGISTRY.createHolder(
                size.id() + "_skull_stand",
                () -> new TrophyStandBlock(size, stand())
            );
            STAND_MAP.put(size, stand);
        }
    }

    private XenoSkulls() {}

    /** Loading this class queues every holder; called before the block registry flushes. */
    public static void bootstrap() {}

    public static BLibHolder<XenoSkullBlock> floor(XenoSkullCaste caste) {
        return FLOOR_MAP.get(caste);
    }

    public static BLibHolder<XenoWallSkullBlock> wall(XenoSkullCaste caste) {
        return WALL_MAP.get(caste);
    }

    public static BLibHolder<TrophyStandBlock> stand(TrophyStandSize size) {
        return STAND_MAP.get(size);
    }

    /** Every floor and wall skull block, for the block entity type. */
    public static List<BLibHolder<? extends Block>> allSkullBlocks() {
        return Collections.unmodifiableList(ALL_SKULL_BLOCKS);
    }

    /** As vanilla's mob heads: quick to break by hand, no tool, pushed off by pistons. */
    private static BlockBehaviour.Properties skull() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND)
            .instrument(NoteBlockInstrument.SKELETON)
            .strength(1.0F)
            .sound(SoundType.BONE_BLOCK)
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY);
    }

    /** Stone with an iron post: mined like stone bricks. */
    private static BlockBehaviour.Properties stand() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .requiresCorrectToolForDrops()
            .strength(1.5F, 6.0F)
            .sound(SoundType.STONE)
            .noOcclusion();
    }
}
