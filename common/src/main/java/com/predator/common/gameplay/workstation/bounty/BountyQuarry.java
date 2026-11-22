package com.predator.common.gameplay.workstation.bounty;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Nov 8 - what a Tracker bounty can ask for, by tier (set by the hunter's honor; see {@link Bounties#tier}).
 * <p>
 * avp_alien quarries count every strain of their caste (normal, aberrant, irradiated, nether) and are only offered when
 * avp_alien is installed - checked against the entity registry, so nothing here needs avp_alien to load. Every
 * {@link #label} with its count fits the bounty row's 97px in the vanilla font.
 */
public enum BountyQuarry {

    ZOMBIES(
        1, "ZOMBIES", "ZOMBIE", 4, 6, 1, "minecraft:zombie_spawn_egg", "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager"
    ),
    SKELETONS(
        1, "SKELETONS", "SKELETON", 4, 6, 1, "minecraft:skeleton_spawn_egg", "minecraft:skeleton", "minecraft:stray", "minecraft:bogged"
    ),
    SPIDERS(1, "SPIDERS", "SPIDER", 3, 5, 1, "minecraft:spider_spawn_egg", "minecraft:spider", "minecraft:cave_spider"),
    CREEPERS(1, "CREEPERS", "CREEPER", 2, 4, 1, "minecraft:creeper_spawn_egg", "minecraft:creeper"),
    WITCHES(1, "WITCHES", "WITCH", 1, 2, 1, "minecraft:witch_spawn_egg", "minecraft:witch"),
    PILLAGERS(2, "PILLAGERS", "PILLAGER", 3, 5, 2, "minecraft:pillager_spawn_egg", "minecraft:pillager"),
    VINDICATORS(2, "VINDICATORS", "VINDICATOR", 2, 3, 2, "minecraft:vindicator_spawn_egg", "minecraft:vindicator"),
    BLAZES(2, "BLAZES", "BLAZE", 3, 4, 2, "minecraft:blaze_spawn_egg", "minecraft:blaze"),
    ENDERMEN(2, "ENDERMEN", "ENDERMAN", 2, 3, 2, "minecraft:enderman_spawn_egg", "minecraft:enderman"),
    RAVAGER(2, "RAVAGERS", "RAVAGER", 1, 1, 3, "minecraft:ravager_spawn_egg", "minecraft:ravager"),
    RUNNERS(2, "RUNNERS", "RUNNER", 2, 3, 3, "avp_alien:runner_spawn_egg", "avp_alien:runner"),
    DRONES(2, "DRONES", "DRONE", 2, 3, 3, "avp_alien:drone_spawn_egg", "avp_alien:drone"),
    EVOKER(3, "EVOKERS", "EVOKER", 1, 1, 4, "minecraft:evoker_spawn_egg", "minecraft:evoker"),
    WITHER_SKELETONS(3, "WITHER SKELS", "WITHER SKEL", 3, 4, 4, "minecraft:wither_skeleton_spawn_egg", "minecraft:wither_skeleton"),
    BRUTES(3, "BRUTES", "BRUTE", 1, 2, 4, "minecraft:piglin_brute_spawn_egg", "minecraft:piglin_brute"),
    ELDER_GUARDIAN(3, "ELDER GUARDIANS", "ELDER GUARDIAN", 1, 1, 6, "minecraft:elder_guardian_spawn_egg", "minecraft:elder_guardian"),
    WARRIORS(3, "WARRIORS", "WARRIOR", 2, 2, 5, "avp_alien:warrior_spawn_egg", "avp_alien:warrior"),
    PRAETORIAN(3, "PRAETORIANS", "PRAETORIAN", 1, 1, 6, "avp_alien:praetorian_spawn_egg", "avp_alien:praetorian"),
    PREDALIEN(3, "PREDALIENS", "PREDALIEN", 1, 1, 6, "avp_alien:predalien_spawn_egg", "avp_alien:predalien");

    /** avp_alien strain prefixes: a bounty on a caste counts every strain of it. */
    private static final List<String> STRAINS = List.of("aberrant_", "irradiated_", "nether_");

    private final int tier;

    private final String plural;

    private final String single;

    private final int min;

    private final int max;

    private final int honor;

    private final String icon;

    private final List<String> targets;

    BountyQuarry(int tier, String plural, String single, int min, int max, int honor, String icon, String... targets) {
        this.tier = tier;
        this.plural = plural;
        this.single = single;
        this.min = min;
        this.max = max;
        this.honor = honor;
        this.icon = icon;
        this.targets = List.of(targets);
    }

    public int tier() {
        return tier;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public int honor() {
        return honor;
    }

    /** {@return "3 RUNNERS" / "1 RAVAGER" - the screen's row label} */
    public String label(int count) {
        return count + " " + (count == 1 ? single : plural);
    }

    /** The row icon: the quarry's spawn egg, or a map when that mod is missing. */
    public ItemStack icon() {
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(icon)).orElse(Items.MAP);
        return new ItemStack(item);
    }

    /** Whether this quarry can exist in this game (its mod is installed). */
    public boolean available() {
        return BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(targets.getFirst()));
    }

    /** Whether killing {@code type} counts toward this quarry. */
    public boolean matches(EntityType<?> type) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);

        for (var target : targets) {
            var id = ResourceLocation.parse(target);

            if (key.equals(id)) {
                return true;
            }

            if (id.getNamespace().equals("avp_alien") && key.getNamespace().equals("avp_alien")) {
                for (var strain : STRAINS) {
                    if (key.getPath().equals(strain + id.getPath())) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static @Nullable BountyQuarry byId(String id) {
        for (var quarry : values()) {
            if (quarry.name().equalsIgnoreCase(id)) {
                return quarry;
            }
        }

        return null;
    }
}
