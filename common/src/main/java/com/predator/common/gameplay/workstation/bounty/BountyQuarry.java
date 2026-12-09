package com.predator.common.gameplay.workstation.bounty;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a Tracker bounty can ask for, by tier (set by the Jungle Clan rank; see {@link Bounties#tier}). avp_alien
 * quarries count every strain of their caste and are only offered when avp_alien is installed, checked by registry.
 * Every {@link #label} fits the bounty row's 97px. The honor here is the default; {@link #honor} reads the honor
 * config's {@code bounties} block.
 */
public enum BountyQuarry {

    ZOMBIES(
        1, "ZOMBIES", "ZOMBIE", 4, 6, 25, "minecraft:zombie_spawn_egg", "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager"
    ),
    SKELETONS(
        1, "SKELETONS", "SKELETON", 4, 6, 25, "minecraft:skeleton_spawn_egg", "minecraft:skeleton", "minecraft:stray", "minecraft:bogged"
    ),
    SPIDERS(1, "SPIDERS", "SPIDER", 3, 5, 25, "minecraft:spider_spawn_egg", "minecraft:spider", "minecraft:cave_spider"),
    CREEPERS(1, "CREEPERS", "CREEPER", 2, 4, 25, "minecraft:creeper_spawn_egg", "minecraft:creeper"),
    WITCHES(1, "WITCHES", "WITCH", 1, 2, 25, "minecraft:witch_spawn_egg", "minecraft:witch"),
    PILLAGERS(2, "PILLAGERS", "PILLAGER", 3, 5, 50, "minecraft:pillager_spawn_egg", "minecraft:pillager"),
    VINDICATORS(2, "VINDICATORS", "VINDICATOR", 2, 3, 50, "minecraft:vindicator_spawn_egg", "minecraft:vindicator"),
    BLAZES(2, "BLAZES", "BLAZE", 3, 4, 50, "minecraft:blaze_spawn_egg", "minecraft:blaze"),
    ENDERMEN(2, "ENDERMEN", "ENDERMAN", 2, 3, 50, "minecraft:enderman_spawn_egg", "minecraft:enderman"),
    RAVAGER(2, "RAVAGERS", "RAVAGER", 1, 1, 75, "minecraft:ravager_spawn_egg", "minecraft:ravager"),
    RUNNERS(2, "RUNNERS", "RUNNER", 2, 3, 75, "avp_alien:runner_spawn_egg", "avp_alien:runner"),
    DRONES(2, "DRONES", "DRONE", 2, 3, 75, "avp_alien:drone_spawn_egg", "avp_alien:drone"),
    EVOKER(3, "EVOKERS", "EVOKER", 1, 1, 100, "minecraft:evoker_spawn_egg", "minecraft:evoker"),
    WITHER_SKELETONS(3, "WITHER SKELS", "WITHER SKEL", 3, 4, 100, "minecraft:wither_skeleton_spawn_egg", "minecraft:wither_skeleton"),
    BRUTES(3, "BRUTES", "BRUTE", 1, 2, 100, "minecraft:piglin_brute_spawn_egg", "minecraft:piglin_brute"),
    ELDER_GUARDIAN(3, "ELDER GUARDIANS", "ELDER GUARDIAN", 1, 1, 150, "minecraft:elder_guardian_spawn_egg", "minecraft:elder_guardian"),
    WARRIORS(3, "WARRIORS", "WARRIOR", 2, 2, 125, "avp_alien:warrior_spawn_egg", "avp_alien:warrior"),
    PRAETORIAN(3, "PRAETORIANS", "PRAETORIAN", 1, 1, 150, "avp_alien:praetorian_spawn_egg", "avp_alien:praetorian"),
    PREDALIEN(3, "PREDALIENS", "PREDALIEN", 1, 1, 150, "avp_alien:predalien_spawn_egg", "avp_alien:predalien");

    /**
     * avp_alien strain prefixes, the fallback for a caste with no tag: a bounty on a caste counts every strain of it.
     */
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

    /** {@return what this bounty pays right now: the honor config's value, or the built-in default} */
    public int honor() {
        return com.predator.common.config.YautjaHonorConfig.bountyHonor(this);
    }

    /** {@return the built-in honor for this bounty, before any config change} */
    public int defaultHonor() {
        return honor;
    }

    /** {@return the screen's row label, such as "3 RUNNERS" or "1 RAVAGER"} */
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
                // avp_alien's caste tag (runners, drones...), which every strain's caste joins, a new strain included.
                var casteTag = net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath("avp_alien", id.getPath() + "s")
                );

                if (type.is(casteTag)) {
                    return true;
                }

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
