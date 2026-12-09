package com.predator.common.gameplay.dye;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a dye bucket, dye liquid or dye cauldron can recolour, loaded from data files so any mod's blocks can join. Each
 * file under {@code data/<namespace>/avp_predator/dyeables/} is one colour family: {@code { "base": "minecraft:glass",
 * "blocks": true, "items": true, "colors": { "white": "...", ... } }} ("base" optional; "blocks" and "items" default
 * true). {@code "blocks": false} only recolours items (beds). Entries for things not installed are skipped, so a pack
 * can list another mod's blocks.
 */
public final class Dyeables {

    private record Member(
        Family family,
        @Nullable DyeColor color
    ) {}

    private record Family(
        Map<DyeColor, Block> blocks,
        Map<DyeColor, Item> items
    ) {}

    private static volatile Map<Block, Member> blockMembers = Map.of();

    private static volatile Map<Item, Member> itemMembers = Map.of();

    private Dyeables() {}

    /** Parses every family file and swaps the table in one go (a recolour mid-reload sees old or new, never half). */
    static void install(Map<ResourceLocation, JsonElement> files) {
        // The water-cauldron wash for the dyeable pieces, once the items exist.
        com.predator.common.gameplay.wright.piece.DyeablePieces.registerWashing();

        var blocks = new HashMap<Block, Member>();
        var items = new HashMap<Item, Member>();

        for (var entry : files.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }

            JsonObject json = entry.getValue().getAsJsonObject();
            var applyBlocks = !json.has("blocks") || json.get("blocks").getAsBoolean();
            var applyItems = !json.has("items") || json.get("items").getAsBoolean();
            var familyBlocks = new EnumMap<DyeColor, Block>(DyeColor.class);
            var familyItems = new EnumMap<DyeColor, Item>(DyeColor.class);
            var family = new Family(familyBlocks, familyItems);

            if (json.has("colors") && json.get("colors").isJsonObject()) {
                for (var color : json.getAsJsonObject("colors").entrySet()) {
                    var dye = DyeColor.byName(color.getKey(), null);
                    var block = block(color.getValue().getAsString());

                    if (dye == null || block == null) {
                        continue;
                    }

                    familyBlocks.put(dye, block);
                    familyItems.put(dye, block.asItem());
                }
            }

            for (var dye : familyBlocks.keySet()) {
                if (applyBlocks) {
                    blocks.put(familyBlocks.get(dye), new Member(family, dye));
                }

                if (applyItems && familyItems.get(dye) != net.minecraft.world.item.Items.AIR) {
                    items.put(familyItems.get(dye), new Member(family, dye));
                }
            }

            if (json.has("base")) {
                var base = block(json.get("base").getAsString());

                if (base != null) {
                    if (applyBlocks) {
                        blocks.put(base, new Member(family, null));
                    }

                    if (applyItems && base.asItem() != net.minecraft.world.item.Items.AIR) {
                        items.put(base.asItem(), new Member(family, null));
                    }
                }
            }
        }

        blockMembers = Map.copyOf(blocks);
        itemMembers = Map.copyOf(items);
    }

    private static @Nullable Block block(String id) {
        var location = ResourceLocation.tryParse(id);
        return location == null ? null : BuiltInRegistries.BLOCK.getOptional(location).orElse(null);
    }

    /** The recoloured state, or null when the block is not dyeable or is already this colour. */
    public static @Nullable BlockState recolored(BlockState state, DyeColor color) {
        var member = blockMembers.get(state.getBlock());

        if (member == null || member.color() == color) {
            return null;
        }

        // Never swap a block with a block entity (its contents would be lost) or one half of a two-block piece (the
        // other
        // half would break); a data pack may list one by mistake.
        if (
            state.hasBlockEntity()
                || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART)
        ) {
            return null;
        }

        var target = member.family().blocks().get(color);

        if (target == null) {
            return null;
        }

        return copyProperties(state, target.defaultBlockState());
    }

    /** Recolours one block in the world; returns whether it changed. */
    public static boolean recolor(Level level, BlockPos pos, DyeColor color) {
        // Never load a chunk: a liquid at a chunk edge would force it to load synchronously mid fluid tick.
        if (!level.isLoaded(pos)) {
            return false;
        }

        // Nothing inside a fighting arena changes, dye liquid included.
        if (com.predator.common.gameplay.arena.ArenaManager.locked(level, pos)) {
            return false;
        }

        // A dyeable furniture piece changes colour in place (all its parts) rather than being swapped.
        var piece = level.getBlockState(pos);

        if (piece.getBlock() instanceof com.predator.common.gameplay.wright.piece.DyeablePieceBlock) {
            return com.predator.common.gameplay.wright.piece.DyeablePieces.recolor(
                level,
                pos,
                piece,
                com.predator.common.gameplay.wright.piece.PieceColor.of(color)
            );
        }

        var next = recolored(level.getBlockState(pos), color);

        if (next == null) {
            return false;
        }

        level.setBlock(pos, next, Block.UPDATE_ALL);
        return true;
    }

    /** The dye liquid at {@code pos} recolours the six blocks touching it. */
    public static void recolorAround(Level level, BlockPos pos, DyeColor color) {
        for (var direction : Direction.values()) {
            recolorFromLiquid(level, pos.relative(direction), color);
        }
    }

    /**
     * A dye liquid recolouring the block at {@code pos}. Does nothing when a dye liquid of another colour also touches
     * it; otherwise two colours would recolour it back and forth recursively until the stack overflowed.
     */
    public static boolean recolorFromLiquid(Level level, BlockPos pos, DyeColor color) {
        if (!level.isLoaded(pos)) {
            return false;
        }

        // A dyeable piece recolours all its parts, so the "another colour touches it" guard checks around every part.
        var state = level.getBlockState(pos);

        if (state.getBlock() instanceof com.predator.common.gameplay.wright.piece.DyeablePieceBlock piece) {
            for (var part : piece.partPositions(pos, state)) {
                if (touchesOtherLiquid(level, part, color)) {
                    return false;
                }
            }

            return recolor(level, pos, color);
        }

        for (var direction : Direction.values()) {
            var next = pos.relative(direction);

            // An unloaded neighbour counts as "might be another colour": skip rather than load it.
            if (!level.isLoaded(next)) {
                return false;
            }

            if (level.getBlockState(next).getBlock() instanceof DyeLiquidBlock liquid && liquid.color() != color) {
                return false;
            }
        }

        return recolor(level, pos, color);
    }

    /** Whether a dye liquid of another colour touches {@code pos} (an unloaded neighbour counts as "might be"). */
    private static boolean touchesOtherLiquid(Level level, BlockPos pos, DyeColor color) {
        for (var direction : Direction.values()) {
            var next = pos.relative(direction);

            if (!level.isLoaded(next)) {
                return true;
            }

            if (level.getBlockState(next).getBlock() instanceof DyeLiquidBlock liquid && liquid.color() != color) {
                return true;
            }
        }

        return false;
    }

    /** The item recoloured (same count and components), or empty when it is not dyeable or already this colour. */
    public static ItemStack recolored(ItemStack stack, DyeColor color) {
        // A dyeable furniture piece's item keeps its colour as its placed state.
        if (com.predator.common.gameplay.wright.piece.DyeablePieces.isDyeable(stack)) {
            return com.predator.common.gameplay.wright.piece.DyeablePieces.recolored(stack, color);
        }

        var member = itemMembers.get(stack.getItem());

        if (member == null || member.color() == color) {
            return ItemStack.EMPTY;
        }

        var target = member.family().items().get(color);
        return target == null ? ItemStack.EMPTY : stack.transmuteCopy(target, stack.getCount());
    }

    /** Carries every property both blocks share (facing, candles, waterlogged, pane connections...). */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static BlockState copyProperties(BlockState from, BlockState to) {
        for (Property property : from.getProperties()) {
            if (to.hasProperty(property)) {
                to = to.setValue(property, from.getValue(property));
            }
        }

        return to;
    }

    /** For the recipe viewers: every family, as its coloured items. */
    public static List<Item> allItems() {
        return List.copyOf(itemMembers.keySet());
    }
}
