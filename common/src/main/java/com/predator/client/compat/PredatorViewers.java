package com.predator.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ConversionViewerPages;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.predator.Predator;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * avp_predator in JEI, REI and EMI - through BLib's viewer pages, so avp_predator needs no viewer dependency of its
 * own.
 * <ul>
 * <li>Phase 1 - every avp_predator mob's and block's drops, read from its loot tables.</li>
 * <li>Phase 3 - <b>World Interactions</b>: bottling yautja blood, and what plasma blasts turn blocks into (read from
 * the plasma conversion table - empty by default, so it shows whatever a data pack adds).</li>
 * <li>Phase 4 - <b>Information</b> pages for the yautja gear nothing else explains: the Hunter-only armour and the
 * gauntlet a dead Hunter leaves armed. (The weapons yautja DROP are in their loot table, so Mob Drops shows them - the
 * hand caster among them since Oct 24. Their held weapon never drops: vanilla's equipment drop is switched off.)</li>
 * </ul>
 */
public final class PredatorViewers {

    private PredatorViewers() {}

    public static void register() {
        BLibViewers.registerLootDrops(Predator.MOD_ID, Predator.class);
        // Nov 2 - the approved information pages (where each item comes from, how each mechanic works).
        PredatorInfoPages.register();
        // Nov 7 - the Wright Table tab: every catalog design, its materials and the piece it makes.
        WrightViewerPages.register();

        BLibViewers.worldInteractions();
        BLibViewers.registerPages(PredatorViewers::worldInteractions);

        // Nov 8 - [stated] the worshipper spears are warrior drops only.
        info(
            "worshipper_spears",
            List.of("veritanium_spear", "xeno_spear", "worshipper_shield", "war_painted_drone_shield"),
            "Carried by worshipper warriors and dropped when one dies - there is no recipe. Fights like the combi stick (swipe, swipe, stab; hold right click to throw) but is always out. Veritanium spear 9 damage, fastest; xeno spear 10. The shields block like a vanilla shield."
        );
        // Nov 8 - the worshippers: who they are, and every trade, on the workstation that gives the job.
        info(
            "worshippers",
            List.of("worshipper_spawn_egg", "worshipper_warrior_spawn_egg"),
            "Worshippers take a job from a nearby workstation (the Chosen never do). Warriors defend the village. Strike a worshipper and the village turns on you until it cools down. A masked worshipper is spared one facehugger - the mask breaks and grows back in a day. Trading with them, and levelling them up, earns yautja honor."
        );
        info(
            "worshipper_trades_wright",
            List.of("wright_table"),
            "Wright worshippers take this workstation. They trade in gold - Novice: 16 Jungle Planks for 3 Gold Nuggets; 4 Gold Nuggets for 1 Reed Mat Bed | Apprentice: 6 Red Dyes for 4 Gold Nuggets; 6 Gold Nuggets for 1 Woven Rug | Journeyman: 12 Stripped Jungle Logs for 1 Gold Ingot; 1 Gold Ingot for 1 Woven Basket | Expert: 16 Strings for 4 Gold Nuggets; 1 Gold Ingot for 4 Clay Candles | Master: 2 Gold Ingots for 1 Hanging Clay Lantern; 4 Gold Ingots for 1 Feathered Headdress"
        );
        info(
            "worshipper_trades_mason",
            List.of("mason_table"),
            "Mason worshippers take this workstation. They trade in gold - Novice: 10 Clay Balls for 3 Gold Nuggets; 4 Gold Nuggets for 8 Grey Village Bricks | Apprentice: 20 Cobblestones for 3 Gold Nuggets; 5 Gold Nuggets for 8 Red Village Bricks | Journeyman: 16 Stones for 4 Gold Nuggets; 1 Gold Ingot for 4 Red Village Glyph Stone 1s | Expert: 12 Terracottas for 1 Gold Ingot; 1 Gold Ingot for 1 Stepped Planter | Master: 3 Gold Ingots for 1 Calendar Stone; 4 Gold Ingots for 1 Sun Disc"
        );
        info(
            "worshipper_trades_metalsmith",
            List.of("metalsmith_table"),
            "Metalsmith worshippers take this workstation. They trade in gold - Novice: 15 Coal for 3 Gold Nuggets; 1 Gold Ingot for 1 Iron Sword | Apprentice: 4 Iron Ingots for 5 Gold Nuggets; 1 Gold Ingot for 1 Iron Axe | Journeyman: 2 Lava Buckets for 1 Gold Ingot; 6 Gold Nuggets for 4 Chains | Expert: 3 Gold Ingots for 1 Enchanted Iron Sword | Master: 8 Gold Ingots for 1 Veritanium Shard (2 per restock)"
        );
        info(
            "worshipper_trades_armorer",
            List.of("armorer_table"),
            "Armorer worshippers take this workstation. They trade in gold - Novice: 6 Leather for 4 Gold Nuggets; 5 Gold Nuggets for 1 Leather Tunic | Apprentice: 5 Rabbit Hide for 3 Gold Nuggets; 4 Gold Nuggets for 1 Leather Pants | Journeyman: 4 Iron Ingots for 5 Gold Nuggets; 2 Gold Ingots for 1 Iron Helmet | Expert: 10 String for 3 Gold Nuggets; 3 Gold Ingots for 1 Iron Chestplate | Master: 3 Gold Ingots for 1 Enchanted Leather Armor piece"
        );
        info(
            "worshipper_trades_shaman",
            List.of("spirit_totem"),
            "Shaman worshippers take this workstation. They trade in gold - Novice: 16 Bones for 3 Gold Nuggets; 4 Gold Nuggets for 2 Lapis Lazuli | Apprentice: 2 Spider Eyes for 3 Gold Nuggets; 5 Gold Nuggets for 4 Glowstone Dust | Journeyman: 9 Glass Bottles for 3 Gold Nuggets; 1 Gold Ingot for 1 Potion of Healing | Expert: 4 Rabbit Feet for 1 Gold Ingot; 1 Gold Ingot for 3 Bottles o\u0027 Enchanting | Master: 2 Gold Ingots for 1 Ender Pearl; 2 Gold Ingots for 1 Potion of Regeneration"
        );
        info(
            "worshipper_trades_butcher",
            List.of("butcher_block"),
            "Butcher worshippers take this workstation. They trade in gold - Novice: 14 Chickens for 3 Gold Nuggets; 4 Gold Nuggets for 6 Cooked Porkchops | Apprentice: 7 Porkchops for 3 Gold Nuggets; 3 Gold Nuggets for 1 Rabbit Stew | Journeyman: 7 Muttons for 3 Gold Nuggets; 6 Gold Nuggets for 5 Leathers | Expert: 12 Bones for 3 Gold Nuggets; 3 Gold Nuggets for 16 Bone Meals | Master: 1 Gold Ingot for 8 Cooked Beefs"
        );
        info(
            "worshipper_trades_gatherer",
            List.of("gatherer_station"),
            "Gatherer worshippers take this workstation. They trade in gold - Novice: 22 Cocoa Beans for 3 Gold Nuggets; 3 Gold Nuggets for 4 Red Dyes | Apprentice: 4 Melons for 3 Gold Nuggets; 4 Gold Nuggets for 6 Glow Berries | Journeyman: 16 Sweet Berries for 3 Gold Nuggets; 5 Gold Nuggets for 3 Honey Bottles | Expert: 12 Poppys for 4 Gold Nuggets; 1 Gold Ingot for 1 Red Dye Bucket | Master: 1 Gold Ingot for 4 Glistering Melon Slices; 2 Gold Ingots for 2 Blue Dye Buckets"
        );
        info(
            "worshipper_trades_tracker",
            List.of("tracker_table"),
            "Tracker worshippers take this workstation. They trade in gold - Novice: 24 Paper for 3 Gold Nuggets; 3 Gold Nuggets for 1 Map | Apprentice: 15 String for 3 Gold Nuggets; 4 Gold Nuggets for 1 Lead | Journeyman: 2 Compasses for 1 Gold Ingot; 2 Gold Ingots for 1 Jungle Temple Map | Expert: 8 Feathers for 3 Gold Nuggets; 1 Gold Ingot for 1 Spyglass"
        );
        info(
            "hunter_armour",
            List.of("jungle_predator_helmet", "jungle_predator_chestplate", "jungle_predator_leggings", "jungle_predator_boots"),
            "Only Hunters drop yautja armour: one random piece each time a Hunter dies."
        );
        info(
            "disc_fragment",
            List.of("predator_music_disc_1_fragment"),
            "Found in ancient city chests (15% chance, 1-3) and dungeon chests (10%, 1-2) - and in avp_human's marine chests when it is installed. Nine make the disc."
        );
        info(
            "hand_caster",
            List.of("hand_caster"),
            "A very rare drop from Blooded and higher yautja - never from Unblooded or Youngbloods."
        );
        info(
            "gauntlet",
            List.of("gauntlet"),
            "Only Hunters carry one: a dead Hunter leaves its gauntlet set down ARMED - it counts down and explodes. Right-click it and match its four-digit code to disarm it, or break it to destroy it with no blast."
        );
    }

    private static void info(String id, List<String> names, String text) {
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, id),
                () -> {
                    var stacks = new ArrayList<ItemStack>();
                    for (var name : names) {
                        net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, name))
                            .filter(item -> item != Items.AIR)
                            .ifPresent(item -> stacks.add(new ItemStack(item)));
                    }
                    return stacks;
                },
                List.of(Component.literal(text))
            )
        );
    }

    private static List<ViewerPage> worldInteractions() {
        var pages = new ArrayList<ViewerPage>();
        pages.add(
            new ViewerPage(
                BLibViewers.WORLD_INTERACTIONS,
                List.of(
                    ViewerSlot.of(new ItemStack(Items.GLASS_BOTTLE))
                        .withTooltip(Component.literal("Use it on spilled yautja blood").withStyle(ChatFormatting.GOLD))
                ),
                List.of(ViewerSlot.of(new ItemStack(PredatorItems.YAUTJA_BLOOD_BOTTLE.get()))),
                List.of(
                    Component.literal("Bottling yautja blood"),
                    Component.literal("A wounded yautja leaves blood; it dries in 5 minutes").withStyle(ChatFormatting.DARK_GRAY)
                ),
                0
            )
        );
        pages.addAll(
            ConversionViewerPages.pages(
                Predator.class,
                "/data/avp_predator/avp_predator/plasma_conversions/default.json",
                Component.literal("Plasma blast"),
                Component.literal("What a plasma blast leaves behind").withStyle(ChatFormatting.DARK_GRAY),
                ItemStack.EMPTY
            )
        );
        return pages;
    }
}
