package com.predator.common.gameplay.wright;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Wright Table and the furniture it makes.
 * <p>
 * Registered through {@link PredatorBlocks#REGISTRY}, so they flush with every other block. ⚠ This class must be loaded
 * before {@code PredatorBlocks.initialize()} runs, which {@code PredatorBlocks} guarantees by referencing
 * {@link #WRIGHT_TABLE} in a static field.
 * <p>
 * Every bounding box below is the exported model's, authored facing north, in pixels.
 */
public final class WrightBlocks {

    private static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> DECOR_LIST = new ArrayList<>();

    private static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> PICKAXE_LIST = new ArrayList<>();

    private static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> AXE_LIST = new ArrayList<>();

    /** Stone pieces: mined with a pickaxe (the block tag provider reads this). */
    public static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> MINEABLE_PICKAXE = Collections.unmodifiableList(
        PICKAXE_LIST
    );

    /** Wood pieces: mined with an axe. Cloth pieces need no tool and are in neither list. */
    public static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> MINEABLE_AXE = Collections.unmodifiableList(
        AXE_LIST
    );

    /** What a piece is made of, which sets its sound, strength and the tool that mines it. */
    public enum Material {
        STONE,
        WOOD,
        CLOTH
    }

    /** The furniture, in catalog order; the table itself is not in it. */
    public static final List<BLibHolder<? extends net.minecraft.world.level.block.Block>> DECOR = Collections.unmodifiableList(DECOR_LIST);

    public static final BLibHolder<WrightTableBlock> WRIGHT_TABLE = PredatorBlocks.REGISTRY.createHolder(
        "wright_table",
        () -> new WrightTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).strength(2.5F, 6.0F).noOcclusion())
    );

    /**
     * Nov 8 - the Mason, Metalsmith and Armorer workstations (his Nov 7 models): the job sites that give a worshipper
     * those professions. Their own GUIs come later; for now they are the workstation. Not in the Wright catalog.
     */
    /** Nov 8 - a catalog table for the 40 statues, [stated] "Mason ... is for statues only". */
    public static final BLibHolder<WrightDecorBlock> MASON_TABLE = workstation(
        "mason_table",
        () -> new com.predator.common.gameplay.workstation.CatalogStationBlock(stone(), 22)
    ); // Nov 9 - his remade table: props reach 22

    /** Nov 8 - sharpening: [stated] "Sharpening weapons i like". Opens the Metalsmith screen; stores nothing. */
    public static final BLibHolder<WrightDecorBlock> METALSMITH_TABLE = workstation(
        "metalsmith_table",
        () -> new com.predator.common.gameplay.workstation.MenuStationBlock(
            stone(),
            20,
            com.predator.common.gameplay.workstation.MetalsmithMenu::new
        )
    );

    /** Nov 8 - a catalog table for horse and dog armour, like the Wright Table (same store, outputs and queue). */
    public static final BLibHolder<WrightDecorBlock> ARMORER_TABLE = workstation(
        "armorer_table",
        () -> new com.predator.common.gameplay.workstation.CatalogStationBlock(stone(), 22)
    ); // Nov 9 - his remade table: props reach 21.4

    public static final BLibHolder<WrightDecorBlock> SPINE_TROPHY = decor("spine_trophy", Material.STONE, true, 4, 1, 8, 12, 16, 16);

    public static final BLibHolder<WrightDecorBlock> WARRIOR_MASK_WALL = decor(
        "warrior_mask_wall",
        Material.WOOD,
        true,
        0,
        3,
        14,
        16,
        14,
        16
    );

    public static final BLibHolder<WrightDecorBlock> BLOODING_STONE = decor("blooding_stone", Material.STONE, false, 2, 0, 2, 14, 9, 14);

    public static final BLibHolder<WrightDecorBlock> HUNT_TALLY_BOARD = decor(
        "hunt_tally_board",
        Material.WOOD,
        false,
        0,
        0,
        0,
        16,
        21,
        16
    );

    public static final BLibHolder<WrightDecorBlock> PELT_HANGING = decor("pelt_hanging", Material.CLOTH, true, 1, 1, 14, 15, 16, 16);

    public static final BLibHolder<WrightDecorBlock> HONOUR_BANNER = decor("honour_banner", Material.CLOTH, true, 2, 0, 14, 14, 16, 16);

    public static final BLibHolder<WrightDecorBlock> CHAMPIONS_PEDESTAL = decor(
        "champions_pedestal",
        Material.STONE,
        false,
        0,
        0,
        0,
        16,
        12,
        16
    );

    public static final BLibHolder<WrightDecorBlock> NECKLACE_STAND = decor("necklace_stand", Material.WOOD, false, 2, 0, 5, 14, 14, 11);

    private WrightBlocks() {}

    private static BLibHolder<WrightDecorBlock> workstation(String path, double height) {
        return workstation(path, () -> new WrightDecorBlock(stone(), false, 0, 0, 0, 16, height, 16));
    }

    private static BLibHolder<WrightDecorBlock> workstation(String path, java.util.function.Supplier<WrightDecorBlock> block) {
        BLibHolder<WrightDecorBlock> holder = PredatorBlocks.REGISTRY.createHolder(path, block);
        PICKAXE_LIST.add(holder);
        return holder;
    }

    private static BLibHolder<WrightDecorBlock> decor(
        String path,
        Material material,
        boolean wall,
        double x0,
        double y0,
        double z0,
        double x1,
        double y1,
        double z1
    ) {
        BLibHolder<WrightDecorBlock> holder = PredatorBlocks.REGISTRY.createHolder(
            path,
            () -> new WrightDecorBlock(properties(material), wall, x0, y0, z0, x1, y1, z1)
        );
        DECOR_LIST.add(holder);

        if (material == Material.STONE) {
            PICKAXE_LIST.add(holder);
        } else if (material == Material.WOOD) {
            AXE_LIST.add(holder);
        }

        return holder;
    }

    private static BlockBehaviour.Properties properties(Material material) {
        return switch (material) {
            case STONE -> stone();
            case WOOD -> wood();
            case CLOTH -> cloth();
        };
    }

    // Each call returns a fresh Properties: they are mutable and must never be shared between blocks.
    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).strength(2.0F, 6.0F).noOcclusion();
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS).strength(1.5F, 3.0F).noOcclusion();
    }

    private static BlockBehaviour.Properties cloth() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.RED_WOOL).strength(0.8F).noOcclusion();
    }

    /** Forces class loading so every holder above is queued. Called from {@code PredatorBlocks}. */
    public static void bootstrap() {}
}
