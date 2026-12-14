package com.predator.common.gameplay.arena;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Choosing an arena's border: right-click the altar's right brazier (lights orange), right-click each totem in order
 * (click again to take one back), then the left brazier ("Arena complete", every flame turns green). Rules:
 * {@link #MIN_TOTEMS} to {@link #MAX_TOTEMS} totems, at most {@link #MAX_SPAN} blocks across, not all in one line, not
 * part of or overlapping another arena. Breaking a totem or the altar undoes a complete arena.
 */
public final class ArenaSetup {

    public static final int MIN_TOTEMS = 3;

    public static final int MAX_TOTEMS = 16;

    public static final int MAX_SPAN = 64;

    /** Who is choosing a border right now, and at which altar. Not saved: the altar's block entity holds the choice. */
    private static final Map<UUID, Selection> SELECTING = new HashMap<>();

    private record Selection(
        ResourceKey<Level> dimension,
        BlockPos altar
    ) {}

    private ArenaSetup() {}

    /** Server stopped: the next single-player world must not start with this one's choices in progress. */
    public static void clear() {
        SELECTING.clear();
    }

    private static void tell(Player player, String key, ChatFormatting colour, Object... args) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena." + key, args).withStyle(colour), true);
    }

    static void start(Level level, BlockPos center, Player player) {
        if (!(level.getBlockEntity(center) instanceof ArenaAltarBlockEntity altar)) {
            return;
        }

        var manager = ArenaManager.get(level);
        var arena = manager == null ? null : manager.byId(altar.arena());

        if (arena != null) {
            tell(player, arena.fighting() ? "fighting" : "already_complete", ChatFormatting.GOLD);
            return;
        }

        // Only the owner may edit a placed arena.
        if (!altar.mayEdit(player)) {
            tell(player, "not_owner", ChatFormatting.RED);
            return;
        }

        if (altar.selector() != null && !altar.selector().equals(player.getUUID()) && level.getPlayerByUUID(altar.selector()) != null) {
            tell(player, "in_use", ChatFormatting.RED);
            return;
        }

        // A fresh choice: anything chosen before goes dark.
        for (var totem : altar.selected()) {
            ArenaTotemBlock.setGlow(level, totem, TotemGlow.UNLIT);
        }

        SELECTING.values().removeIf(selection -> selection.altar().equals(center) && selection.dimension() == level.dimension());
        altar.startSelecting(player.getUUID());
        SELECTING.put(player.getUUID(), new Selection(level.dimension(), center.immutable()));
        ArenaAltarBlock.setStage(level, center, ArenaStage.SELECTING);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
        tell(player, "select", ChatFormatting.GOLD, MIN_TOTEMS, MAX_TOTEMS);
    }

    static void totemClicked(Level level, BlockPos totem, Player player) {
        var selection = SELECTING.get(player.getUUID());

        if (
            selection == null || selection.dimension() != level.dimension()
            // Not loaded: a far-off altar is not loaded (or generated) just to check it.
                || !level.isLoaded(selection.altar())
                || !(level.getBlockEntity(selection.altar()) instanceof ArenaAltarBlockEntity altar)
                || !player.getUUID().equals(altar.selector())
        ) {
            SELECTING.remove(player.getUUID());
            tell(player, "light_first", ChatFormatting.GRAY);
            return;
        }

        var chosen = altar.selected();

        // Clicked again: back out of the border.
        if (chosen.remove(totem)) {
            altar.changed();
            ArenaTotemBlock.setGlow(level, totem, TotemGlow.UNLIT);
            tell(player, "removed", ChatFormatting.GRAY, chosen.size());
            return;
        }

        var manager = ArenaManager.get(level);

        if (manager != null && manager.owning(totem) != null) {
            tell(player, "taken", ChatFormatting.RED);
            return;
        }

        if (chosen.size() >= MAX_TOTEMS) {
            tell(player, "too_many", ChatFormatting.RED, MAX_TOTEMS);
            return;
        }

        var next = new ArrayList<>(chosen);
        next.add(totem);
        var span = Arena.span(next);

        if (span > MAX_SPAN) {
            tell(player, "too_wide", ChatFormatting.RED, span, MAX_SPAN);
            return;
        }

        if (horizontal(selection.altar(), totem) > MAX_SPAN) {
            tell(player, "too_far", ChatFormatting.RED, MAX_SPAN);
            return;
        }

        chosen.add(totem.immutable());
        altar.changed();
        ArenaTotemBlock.setGlow(level, totem, TotemGlow.ORANGE);
        level.playSound(null, totem, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
        tell(player, "chosen", ChatFormatting.GOLD, chosen.size(), MAX_TOTEMS);
    }

    static void finish(Level level, BlockPos center, Player player) {
        if (!(level.getBlockEntity(center) instanceof ArenaAltarBlockEntity altar)) {
            return;
        }

        var manager = ArenaManager.get(level);

        if (manager == null) {
            return;
        }

        if (manager.byId(altar.arena()) != null) {
            tell(player, "already_complete", ChatFormatting.GOLD);
            return;
        }

        if (altar.selector() == null) {
            tell(player, "light_first", ChatFormatting.GRAY);
            return;
        }

        if (!altar.selector().equals(player.getUUID())) {
            tell(player, "in_use", ChatFormatting.RED);
            return;
        }

        var chosen = new ArrayList<>(altar.selected());
        chosen.removeIf(pos -> !(level.getBlockState(pos).getBlock() instanceof ArenaTotemBlock));

        if (chosen.size() < MIN_TOTEMS) {
            tell(player, "too_few", ChatFormatting.RED, MIN_TOTEMS);
            return;
        }

        if (Arena.area2(chosen) == 0) {
            tell(player, "in_a_line", ChatFormatting.RED);
            return;
        }

        var arena = new Arena(UUID.randomUUID(), center, chosen);

        for (var other : manager.all()) {
            if (overlaps(arena, other)) {
                tell(player, "overlaps", ChatFormatting.RED);
                return;
            }
        }

        manager.add(arena);
        altar.setArena(arena.id());
        altar.clearSelecting();
        SELECTING.remove(player.getUUID());

        for (var totem : chosen) {
            ArenaTotemBlock.setGlow(level, totem, TotemGlow.GREEN);
        }

        ArenaAltarBlock.setStage(level, center, ArenaStage.COMPLETE);
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("message.avp_predator.arena.complete").withStyle(ChatFormatting.GREEN), false);
    }

    static void status(Level level, BlockPos center, Player player) {
        if (!(level.getBlockEntity(center) instanceof ArenaAltarBlockEntity altar)) {
            return;
        }

        var manager = ArenaManager.get(level);
        var arena = manager == null ? null : manager.byId(altar.arena());

        if (arena != null && !arena.fighting() && player instanceof net.minecraft.server.level.ServerPlayer server) {
            com.predator.common.gameplay.arena.menu.ArenaMenus.openAltar(server, center);
        } else if (arena != null) {
            tell(player, "fighting", ChatFormatting.GREEN, arena.totems().size());
        } else if (altar.selector() != null) {
            tell(player, "chosen", ChatFormatting.GOLD, altar.selected().size(), MAX_TOTEMS);
        } else {
            tell(player, "light_first", ChatFormatting.GRAY);
        }
    }

    /** A totem's lower half is gone: out of any choice in progress, and its complete arena is undone. */
    static void totemRemoved(Level level, BlockPos totem) {
        for (var selection : SELECTING.values()) {
            // isLoaded first: getBlockEntity on an unloaded chunk loads it synchronously.
            if (
                selection.dimension() == level.dimension() && level.isLoaded(selection.altar())
                    && level.getBlockEntity(selection.altar()) instanceof ArenaAltarBlockEntity altar
                    && altar.selected().remove(totem)
            ) {
                altar.changed();
            }
        }

        var manager = ArenaManager.get(level);
        var arena = manager == null ? null : manager.owning(totem);

        if (arena != null) {
            undo(level, manager, arena);
        }
    }

    /** The altar is gone: its choice and its arena go with it. */
    static void altarRemoved(Level level, BlockPos center, @Nullable ArenaAltarBlockEntity altar) {
        if (altar != null) {
            for (var totem : altar.selected()) {
                ArenaTotemBlock.setGlow(level, totem, TotemGlow.UNLIT);
            }

            if (altar.selector() != null) {
                SELECTING.remove(altar.selector());
            }
        }

        var manager = ArenaManager.get(level);

        if (manager == null) {
            return;
        }

        for (var arena : new ArrayList<>(manager.all())) {
            if (arena.altar().equals(center)) {
                undo(level, manager, arena);
            }
        }
    }

    private static void undo(Level level, ArenaManager manager, Arena arena) {
        manager.remove(arena);

        for (var totem : arena.totems()) {
            if (level.isLoaded(totem)) {
                ArenaTotemBlock.setGlow(level, totem, TotemGlow.UNLIT);
            }
        }

        if (level.isLoaded(arena.altar())) {
            if (level.getBlockEntity(arena.altar()) instanceof ArenaAltarBlockEntity altar) {
                altar.setArena(null);
            }

            ArenaAltarBlock.setStage(level, arena.altar(), ArenaStage.IDLE);
        }
    }

    /** Two arenas overlap if a totem of either stands inside the other, or their altars share a block. */
    private static boolean overlaps(Arena a, Arena b) {
        for (var totem : a.totems()) {
            if (b.contains(totem) || b.isPart(totem)) {
                return true;
            }
        }

        for (var totem : b.totems()) {
            if (a.contains(totem)) {
                return true;
            }
        }

        return a.altar().equals(b.altar());
    }

    private static int horizontal(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
    }
}
