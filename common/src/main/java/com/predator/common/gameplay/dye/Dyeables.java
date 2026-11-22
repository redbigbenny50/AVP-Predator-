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
 * What a dye bucket, dye liquid or dye cauldron can recolour, loaded from data files so any mod's blocks can join.
 * <p>
 * Each file under {@code data/<namespace>/avp_predator/dyeables/} is one colour family:
 *
 * <pre>
 * { "base": "minecraft:glass",                    (optional - the uncoloured member)
 *   "blocks": true, "items": true,                (optional - what the family applies to; both default true)
 *   "colors": { "white": "minecraft:white_stained_glass", ... } }
 * </pre>
 *
 * A family with {@code "blocks": false} only recolours items (beds: changing one half of a placed bed would break the
 * other half). Entries naming something that is not installed are skipped, so a pack can list another mod's blocks
 * without needing that mod.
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
        // Nov 8 - the water-cauldron wash for the dyeable pieces, once the items exist.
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

        // Nov 8 safety: never swap a block that holds data (its block entity - contents, patterns - would be thrown
        // away) or one half of a two-block piece (the other half would see a stranger and break). A data pack can
        // list such a block by mistake; this keeps it from costing anyone their items.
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
        // Never reach into an unloaded chunk: a liquid at a chunk edge would otherwise force that chunk to load,
        // synchronously, in the middle of a fluid tick.
        if (!level.isLoaded(pos)) {
            return false;
        }

        // Nov 8 - nothing inside a fighting arena changes, dye liquid flowing in included.
        if (com.predator.common.gameplay.arena.ArenaManager.locked(level, pos)) {
            return false;
        }

        // Nov 8 - a dyeable furniture piece changes colour in place (all its parts), it is not swapped for a block.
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
     * A dye liquid recolouring the block at {@code pos}. Does nothing when a dye liquid of ANOTHER colour also touches
     * that block.
     * <p>
     * ⚠ Without this, a wool block between red and blue dye was a crash: red recolours it, the change notifies the blue
     * liquid, blue recolours it back, that notifies red... every step inside the last one until the stack ran out. A
     * block touched by two colours now simply keeps the colour it has.
     */
    public static boolean recolorFromLiquid(Level level, BlockPos pos, DyeColor color) {
        if (!level.isLoaded(pos)) {
            return false;
        }

        // ⚠ Nov 8 - a dyeable furniture piece recolours ALL its parts, so the "another colour also touches it" guard
        // must look around every part: otherwise red on one part and blue on another would hand the piece back and
        // forth forever, each recolour's neighbour update triggering the other liquid.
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
        // Nov 8 - a dyeable furniture piece's item keeps its colour as its placed state.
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
