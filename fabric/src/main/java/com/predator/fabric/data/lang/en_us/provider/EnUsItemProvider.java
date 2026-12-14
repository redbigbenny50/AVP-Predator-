package com.predator.fabric.data.lang.en_us.provider;

import com.predator.Predator;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.init.item.block.PredatorSpawnEggItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.util.HashSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EnUsItemProvider {

    private static final HashSet<Item> TOUCHED_ENTRIES = new HashSet<>();

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        // Combat Items
        addItem(builder, PredatorItems.SHURIKEN, "Shuriken");
        addItem(builder, PredatorItems.SMART_DISC, "Smart Disc");
        addItem(builder, PredatorItems.PLASMA_SHURIKEN, "Plasma Shuriken");
        addItem(builder, PredatorItems.PLASMA_CORE, "Plasma Core");
        addItem(builder, PredatorItems.HAND_CASTER, "Hand Caster");
        addItem(builder, PredatorItems.VERITANIUM_SCRAP, "Veritanium Scrap");
        addItem(builder, PredatorItems.VERITANIUM_INGOT, "Veritanium Ingot");
        // The enchantment's name.
        builder.add("enchantment.avp_predator.trophy_hunter", "Trophy Hunter");
        // Veritanium Shackles.
        addItem(builder, PredatorItems.VERITANIUM_SHACKLES, "Veritanium Shackles");
        builder.add("item.avp_predator.veritanium_shackles.bind", "Right-click a creature to bind it");
        builder.add("item.avp_predator.veritanium_shackles.free", "Sneak and right-click with an empty hand to free");
        builder.add("message.avp_predator.shackles.too_large", "This creature is too large to bind.");
        builder.add("message.avp_predator.shackles.too_small", "This beast is too small.");
        builder.add("message.avp_predator.shackles.event", "This creature cannot be bound right now.");
        builder.add("message.avp_predator.shackles.yautja_hunter", "This yautja cannot be caught");
        builder.add("message.avp_predator.shackles.yautja_weak", "This yautja hasn't been weakened");
        builder.add("message.avp_predator.capture.binding_too_weak", "This binding is too weak");
        // The Hunter's Journal.
        addItem(builder, PredatorItems.HUNTERS_JOURNAL, "Hunter's Journal");
        builder.add("screen.avp_predator.hunters_journal", "Among the Hunters");
        builder.add("item.avp_predator.hand_caster.shots", "Shots: %s / %s");
        builder.add("item.avp_predator.hand_caster.no_core", "No plasma core to reload");
        // The Wolf's caster (PredatorItems.WOLF_HAND_CASTER).
        addItem(builder, PredatorItems.WOLF_HAND_CASTER, "Wolf's Plasma Caster");
        builder.add("item.avp_predator.hand_caster.wolf.xeno", "+50% damage to xenomorphs");
        builder.add("item.avp_predator.hand_caster.wolf.charge", "Charges in half the time");
        addItem(builder, PredatorItems.PLASMA_SWORD, "Plasma Sword");
        addItem(builder, PredatorItems.VERITANIUM_ARROW, "Veritanium Arrow");

        addItem(builder, PredatorArmorItems.JUNGLE_PREDATOR_BOOTS, "Predator Boots");
        addItem(builder, PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE, "Predator Chestplate");
        addItem(builder, PredatorArmorItems.JUNGLE_PREDATOR_HELMET, "Predator Helmet");
        addItem(builder, PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS, "Predator Leggings");

        // Ingredient Items
        addItem(builder, PredatorItems.PREDATOR_MUSIC_DISC_1, "Music Disc");
        addItem(builder, PredatorItems.PREDATOR_MUSIC_DISC_1_FRAGMENT, "Disc Fragment");
        builder.add(PredatorItems.PREDATOR_MUSIC_DISC_1_FRAGMENT.get().getDescriptionId() + ".desc", "Music Disc - Hunter");
        addItem(builder, PredatorItems.VERITANIUM_SHARD, "Veritanium Shard");
        addItem(builder, PredatorItems.YAUTJA_BLOOD_BOTTLE, "Bottle of Yautja Blood");
        addItem(builder, PredatorItems.PRED_GRENADE_EXPLOSIVE, "Explosive Yautja Grenade");
        addItem(builder, PredatorItems.PRED_GRENADE_FIRE, "Fire Yautja Grenade");
        addItem(builder, PredatorItems.PRED_GRENADE_STICKY, "Sticky Yautja Grenade");
        addItem(builder, PredatorItems.PRED_GRENADE_FREEZE, "Freeze Yautja Grenade");
        addItem(builder, PredatorItems.PRED_GRENADE_IRRADIATED, "Irradiated Yautja Grenade");
        addItem(builder, PredatorItems.NET, "Net");
        addItem(builder, PredatorItems.COMBI_STICK, "Combi Stick");
        addItem(builder, PredatorItems.VERITANIUM_SPEAR, "Veritanium Spear");
        addItem(builder, PredatorItems.XENO_SPEAR, "Xeno Spear");
        addItem(builder, PredatorItems.WORSHIPPER_SHIELD, "Worshipper Shield");
        addItem(builder, PredatorItems.WAR_PAINTED_DRONE_SHIELD, "War-Painted Drone Shield");
        // The worshipper workstations: the Armorer's mount armour, the Shaman's pet totem, the Tracker's bounty map,
        // and
        // the Metalsmith's edge, the feast and the bounty lines.
        for (var kind : com.predator.common.gameplay.item.mount.MountArmor.values()) {
            var metal = kind.metal().substring(0, 1).toUpperCase(java.util.Locale.ROOT) + kind.metal().substring(1);
            addItem(builder, PredatorItems.MOUNT_ARMOR.get(kind), metal + (kind.isHorse() ? " Horse Armor" : " Dog Armor"));
        }
        builder.add("item.avp_predator.mount_armor.acid_proof", "Keeps xenomorph acid off the animal");
        addItem(builder, PredatorItems.PET_TOTEM, "Pet Totem");
        // The arena's setup messages.
        builder.add("message.avp_predator.arena.not_owner", "Only this arena's owner can change it");
        builder.add("message.avp_predator.arena.storage_fighting", "You can't open your arena storage during a fight");
        builder.add("message.avp_predator.arena.storage_empty", "Your arena storage is empty");
        builder.add("container.avp_predator.arena_storage", "Arena Storage");
        builder.add("message.avp_predator.arena.summary_short", "Arena: %s of %s rounds completed, no honor (honor starts at round 3)");
        builder.add("message.avp_predator.arena.peaceful", "Arena fights need a difficulty above Peaceful");
        builder.add("message.avp_predator.arena.end_peaceful", "The world turned Peaceful: the fight is over");
        builder.add("message.avp_predator.arena.end_stopped", "The server is stopping: the fight is over");
        builder.add("message.avp_predator.arena.border_warning", "Leaving the border ends the fight! (5 seconds)");
        builder.add("message.avp_predator.arena.summary_creative", "Arena: reached round %s (no honor in creative)");
        builder.add("message.avp_predator.arena.no_capture", "Arena mobs can't be captured");
        builder.add("message.avp_predator.arena.no_containers", "You can't use storage during an arena fight");
        builder.add("message.avp_predator.arena.no_trading", "You can't trade during an arena fight");
        builder.add("message.avp_predator.arena.keep_out", "An arena fight is under way: keep out");
        builder.add("message.avp_predator.arena.not_allowed", "Not allowed: no blocks or valuables");
        builder.add("message.avp_predator.arena.loadouts_full", "An altar holds at most %s loadouts");
        builder.add("message.avp_predator.arena.rewards_saved", "Rewards saved");
        builder.add("message.avp_predator.arena.fighting", "A fight is under way");
        builder.add("message.avp_predator.arena.no_offering", "Place an offering first");
        builder.add("message.avp_predator.arena.no_loadout", "Choose a loadout (the owner saves them with EDIT)");
        builder.add("message.avp_predator.arena.unavailable", "That opponent cannot fight in this arena");
        builder.add("message.avp_predator.arena.nobody_inside", "Nobody is inside the border");
        builder.add("message.avp_predator.arena.begins", "The fight begins: %s fighters");
        builder.add("message.avp_predator.arena.countdown", "Round 1 in %s");
        builder.add("message.avp_predator.arena.rest", "Next round in %s");
        builder.add("message.avp_predator.arena.round", "Round %s");
        builder.add("message.avp_predator.arena.round_of", "Round %s of %s");
        builder.add("message.avp_predator.arena.round_default", "Round %s");
        builder.add("message.avp_predator.arena.round_special", "Round %s: a special round");
        builder.add("message.avp_predator.arena.round_champion", "Round %s: a champion");
        builder.add("message.avp_predator.arena.round_complete", "Round %s complete");
        builder.add("message.avp_predator.arena.champion", "Champion %s");
        builder.add("message.avp_predator.arena.defeated", "You fell in round %s and are out of the fight");
        builder.add("message.avp_predator.arena.summary", "Arena: reached round %s, earned %s honor");
        builder.add("message.avp_predator.arena.end_won", "Victory after round %s");
        builder.add("message.avp_predator.arena.end_left", "A fighter left the border: the fight is over");
        builder.add("message.avp_predator.arena.end_timed_out", "Round %s timed out: the fight is over");
        builder.add("message.avp_predator.arena.end_no_room", "Round %s: no room for its mobs, the fight is over");
        builder.add("message.avp_predator.arena.end_all_out", "Every fighter is out: the fight is over");
        builder.add("message.avp_predator.arena.restored", "Your arena gear storage has been returned");
        builder.add("container.avp_predator.arena_altar", "Arena Altar");
        builder.add("container.avp_predator.arena_loadout", "Arena Loadout");
        builder.add("container.avp_predator.arena_rewards", "Arena Rewards");
        builder.add("message.avp_predator.arena.select", "Select boundary totems (%s to %s), then light the left brazier");
        builder.add("message.avp_predator.arena.light_first", "Light the altar's right brazier first");
        builder.add("message.avp_predator.arena.in_use", "Someone else is setting this arena's border");
        builder.add("message.avp_predator.arena.already_complete", "This arena is complete. Break one of its totems to change its border");
        builder.add("message.avp_predator.arena.removed", "Totem removed (%s chosen)");
        builder.add("message.avp_predator.arena.taken", "That totem already belongs to another arena");
        builder.add("message.avp_predator.arena.too_many", "An arena takes at most %s totems");
        builder.add("message.avp_predator.arena.too_wide", "Too wide: %s blocks across (at most %s)");
        builder.add("message.avp_predator.arena.too_far", "Too far from the altar (at most %s blocks)");
        builder.add("message.avp_predator.arena.chosen", "Totem %s of %s chosen");
        builder.add("message.avp_predator.arena.too_few", "Needs at least %s totems");
        builder.add("message.avp_predator.arena.in_a_line", "The totems stand in a line: they must enclose an area");
        builder.add("message.avp_predator.arena.overlaps", "That border overlaps another arena");
        builder.add("message.avp_predator.arena.complete", "Arena complete");
        builder.add("message.avp_predator.arena.ready", "Arena ready (%s totems)");
        builder.add("item.avp_predator.statue.replica.stone", "Weapon: stone");
        builder.add("item.avp_predator.statue.replica.iron", "Weapon: iron replica");
        builder.add("item.avp_predator.statue.replica.gold", "Weapon: gold replica");
        builder.add("item.avp_predator.statue.size", "%sx%s, %s blocks tall");
        addItem(builder, PredatorItems.BOUNTY_MAP, "Bounty Map");
        builder.add("item.avp_predator.sharp_edge", "Sharpened +%s (%s hits)");
        builder.add("item.avp_predator.hunters_feast.servings", "%s servings, 5 minutes each");
        builder.add("item.avp_predator.bounty_map.quarry", "Hunt: %s");
        builder.add("item.avp_predator.bounty_map.progress", "Progress: %s / %s");
        builder.add("item.avp_predator.bounty_map.reward", "Reward: %s honor");
        builder.add("message.avp_predator.bounty.progress", "Bounty: %s - %s / %s");
        builder.add("message.avp_predator.bounty.complete", "Bounty complete: %s. +%s honor");
        // The name on the Tracker worshipper's explorer map.
        builder.add("item.avp_predator.tracker_temple_map", "Jungle Temple Map");
        addItem(builder, PredatorItems.WHIP, "Veritanium Whip");
        addItem(builder, PredatorItems.CHAIN_WHIP, "Chain Whip");
        addItem(builder, PredatorItems.VERITANIUM_BOW, "Veritanium Bow");
        addItem(builder, PredatorItems.PLASMA_BOW, "Plasma Bow");
        addItem(builder, PredatorItems.BATTLEAXE, "Battleaxe");
        addItem(builder, PredatorItems.GAUNTLET, "Wrist Gauntlet");

        builder.add("bossbar.avp_predator.net_struggle", "Struggle!");
        addItem(builder, PredatorItems.VERITANIUM_DART, "Veritanium Dart");
        addItem(builder, PredatorItems.FIRE_PELLET, "Energy Flechette");

        // Tools & Utilities Items
        addItem(builder, PredatorItems.MUD_BUCKET, "Mud Bucket");
        addItem(builder, PredatorItems.CLOAKING_DEVICE, "Cloaking Device");

        // Cloak action-bar lines
        builder.add("message.avp_predator.cloak.activated", "Cloak activated");
        builder.add("message.avp_predator.cloak.deactivated", "Cloak deactivated");
        builder.add("message.avp_predator.cloak.overloaded", "Cloak overloaded");
        builder.add("effect.avp_predator.cloak", "Cloaked");
        builder.add("effect.avp_predator.roar_stun", "Stunned");
        builder.add("effect.avp_predator.adrenaline_rush", "Adrenaline Rush");
        builder.add("subtitles.cloak.cloak_on", "Cloak engages");
        builder.add("subtitles.cloak.cloak_off", "Cloak drops");
        builder.add("subtitles.cloak.cloak_wet_loop", "Cloak arcs in water");
        addItem(builder, PredatorItems.VERITANIUM_AXE, "Veritanium Axe");
        addItem(builder, PredatorItems.VERITANIUM_HOE, "Veritanium Hoe");
        addItem(builder, PredatorItems.VERITANIUM_PICKAXE, "Veritanium Pickaxe");
        addItem(builder, PredatorItems.VERITANIUM_SHOVEL, "Veritanium Shovel");
        addItem(builder, PredatorItems.VERITANIUM_SWORD, "Veritanium Sword");

        // The dye buckets.
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            var name = java.util.Arrays.stream(color.getName().split("_"))
                .map(word -> word.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + word.substring(1))
                .collect(java.util.stream.Collectors.joining(" "));
            addItem(builder, com.predator.common.gameplay.dye.DyeItems.bucket(color), name + " Dye Bucket");
        }

        // Spawn Egg Items
        // The classic egg spawns a Blooded yautja, so it is named for that; the id is unchanged.
        addItem(builder, PredatorSpawnEggItems.YAUTJA_SPAWN_EGG, "Blooded Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_UNBLOODED_SPAWN_EGG, "Unblooded Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_YOUNGBLOOD_SPAWN_EGG, "Youngblood Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_ELITE_SPAWN_EGG, "Elite Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_ELDER_SPAWN_EGG, "Elder Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_CLAN_LEADER_SPAWN_EGG, "Yautja Clan Leader Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_ANCIENT_SPAWN_EGG, "Ancient Yautja Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.YAUTJA_WOLF_SPAWN_EGG, "Wolf Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.WORSHIPPER_SPAWN_EGG, "Worshipper Spawn Egg");
        addItem(builder, PredatorSpawnEggItems.WARRIOR_SPAWN_EGG, "Worshipper Warrior Spawn Egg");

        var missingEntries = PredatorItems.REGISTRY.computeMissingEntries(TOUCHED_ENTRIES);
        var filteredMissingEntries = missingEntries
            .stream()
            .filter(item -> !(item instanceof BlockItem))
            .toList();

        if (!filteredMissingEntries.isEmpty()) {
            var unhandledBlocksStrings = String.join("\n", filteredMissingEntries.stream().map(Item::getDescriptionId).toList());

            Predator.LOGGER.error(
                "Detected {} unhandled entries. Entries:\n{}",
                filteredMissingEntries.size(),
                unhandledBlocksStrings
            );

            throw new IllegalStateException(
                "Item translation did not complete successfully - there are unhandled items that need to be handled."
            );
        }
    };

    private static void addItem(
        FabricLanguageProvider.TranslationBuilder translationBuilder,
        Supplier<? extends Item> itemSupplier,
        String value
    ) {
        addItem(translationBuilder, itemSupplier.get(), value);
    }

    private static void addItem(FabricLanguageProvider.TranslationBuilder translationBuilder, Item item, String value) {
        TOUCHED_ENTRIES.add(item);
        translationBuilder.add(item, value);
    }

}
