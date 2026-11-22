package com.predator.common.gameplay.arena;

import com.predator.common.registry.init.PredatorGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Nov 8 - who an arena can be fought against, grouped by mod. [stated] "The mod selection area should detect other mods
 * installed", "Bosses aren't selectable normally", "mob size should determine if a mob can fit in an arena".
 * <ul>
 * <li>Every installed mod that registers attacking mobs gets a group: its MONSTER-category mobs plus anything in
 * {@code avp_predator:arena_opponents} (the worshippers, which are not monsters).</li>
 * <li>Bosses ({@code avp_predator:arena_bosses}, which takes {@code c:bosses} too) appear only when the
 * {@code arenaBosses} game rule allows them.</li>
 * <li>A mob wider than the arena (less a block of room) or taller than its open height is listed but unavailable.</li>
 * <li>Each group is ordered weakest to strongest (by base health), which is also how MIXED climbs through it.</li>
 * </ul>
 * The registry walk is done once and kept; only the size check is per arena, when its screen opens.
 */
public final class ArenaOpponents {

    public static final TagKey<EntityType<?>> EXTRA = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "arena_opponents")
    );

    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "arena_bosses")
    );

    public static final TagKey<EntityType<?>> NEVER = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "arena_excluded")
    );

    /** MIXED's id in an option list. */
    public static final String MIXED = "mixed";

    /** One mob a player can pick (or MIXED, whose type is null). */
    public record Option(
        String id,
        @Nullable EntityType<?> type,
        boolean available
    ) {}

    /** A mod's group: its namespace and its options, MIXED first. */
    public record Group(
        String namespace,
        List<Option> options
    ) {}

    private ArenaOpponents() {}

    /** Every group for this arena, in a stable order: vanilla, this suite, then other mods alphabetically. */
    public static List<Group> forArena(ServerLevel level, Arena arena) {
        var bosses = level.getGameRules().getBoolean(PredatorGameRules.ARENA_BOSSES);
        var width = arena.minExtent() - 1;
        var height = openHeight(level, arena);
        var byMod = new LinkedHashMap<String, List<EntityType<?>>>();

        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            if (!eligible(type, bosses)) {
                continue;
            }

            byMod.computeIfAbsent(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace(), ns -> new ArrayList<>()).add(type);
        }

        var groups = new ArrayList<Group>();

        for (var namespace : order(byMod)) {
            var types = byMod.get(namespace);
            types.sort(Comparator.comparingDouble(ArenaOpponents::baseHealth));
            var options = new ArrayList<Option>();
            var anyFits = false;

            for (var type : types) {
                var fits = type.getWidth() <= width && type.getHeight() <= height;
                anyFits |= fits;
                options.add(new Option(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), type, fits));
            }

            options.add(0, new Option(MIXED, null, anyFits));
            groups.add(new Group(namespace, options));
        }

        return groups;
    }

    /** The mobs MIXED climbs through for a group: the ones that fit, weakest first. */
    public static List<EntityType<?>> mixed(Group group) {
        var list = new ArrayList<EntityType<?>>();

        for (var option : group.options()) {
            if (option.type() != null && option.available()) {
                list.add(option.type());
            }
        }

        return list;
    }

    private static boolean eligible(EntityType<?> type, boolean bosses) {
        if (type.is(NEVER) || !type.canSummon() || !DefaultAttributes.hasSupplier(type)) {
            return false;
        }

        if (type.is(BOSSES) && !bosses) {
            return false;
        }

        return type.getCategory() == MobCategory.MONSTER || type.is(EXTRA) || type.is(BOSSES);
    }

    @SuppressWarnings("unchecked")
    private static double baseHealth(EntityType<?> type) {
        try {
            var supplier = DefaultAttributes.getSupplier((EntityType<? extends net.minecraft.world.entity.LivingEntity>) type);
            return supplier.hasAttribute(Attributes.MAX_HEALTH) ? supplier.getBaseValue(Attributes.MAX_HEALTH) : 20.0D;
        } catch (RuntimeException ignored) {
            return 20.0D;
        }
    }

    private static List<String> order(Map<String, ?> groups) {
        var list = new ArrayList<>(groups.keySet());
        list.sort(Comparator.comparingInt(ArenaOpponents::rank).thenComparing(s -> s));
        return list;
    }

    private static int rank(String namespace) {
        return switch (namespace) {
            case "minecraft" -> 0;
            case "avp_predator" -> 1;
            case "avp_alien" -> 2;
            case "avp_human" -> 3;
            default -> 4;
        };
    }

    /** The button label for a mod: the suite's short names, otherwise the namespace in capitals. */
    public static String label(String namespace) {
        return switch (namespace) {
            case "minecraft" -> "VANILLA";
            case "avp_predator" -> "PREDATOR";
            case "avp_alien" -> "ALIEN";
            case "avp_human" -> "HUMAN";
            default -> namespace.replace('_', ' ').toUpperCase(Locale.ROOT);
        };
    }

    /**
     * The arena's open height: from the altar's floor up to the first solid block, at nine points across the border
     * (its middle and towards each totem), taking the most open. Capped at 32. Run when the screen opens, never per
     * tick.
     */
    public static int openHeight(ServerLevel level, Arena arena) {
        var centre = arena.centre();
        var best = 0;
        var points = new ArrayList<BlockPos>();
        points.add(centre);

        for (var totem : arena.totems()) {
            points.add(new BlockPos((centre.getX() + totem.getX()) / 2, centre.getY(), (centre.getZ() + totem.getZ()) / 2));

            if (points.size() >= 9) {
                break;
            }
        }

        for (var point : points) {
            if (!level.isLoaded(point) || !arena.contains(point)) {
                continue;
            }

            var cursor = point.mutable();
            var clear = 0;

            while (clear < 32 && level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) {
                clear++;
                cursor.move(0, 1, 0);
            }

            best = Math.max(best, clear);
        }

        return best;
    }
}
