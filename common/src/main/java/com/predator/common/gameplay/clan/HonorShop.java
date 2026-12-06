package com.predator.common.gameplay.clan;

import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.wright.skull.TrophyHeads;
import com.predator.common.gameplay.wright.skull.XenoSkullCaste;
import com.predator.common.gameplay.wright.skull.XenoSkullItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Nov 29 - the Jungle Clan's honor exchange (the team doc's shop tables, set Nov 29).
 * <h2>The rules</h2>
 * <ul>
 * <li>Paid in honor. What the clan sells you depends on your rank with it: each offer unlocks at a rank.</li>
 * <li>[stated] "5% off per tier": every rank above the one that unlocks an offer takes 5% off, up to 25%.</li>
 * <li>At Blood Feud or War Enemy the shop is closed. Dishonored and Prey can look but not buy ("the clan does not trade
 * with prey").</li>
 * <li>[stated] "any items listed we dont have grey out as WIP": an offer whose item is not in the game (the rank trims
 * and the cape trim) shows greyed and cannot be bought.</li>
 * <li>[stated] "shackles are uncraftable"; other shop items stay craftable.</li>
 * </ul>
 * <h2>Selling trophies</h2> [stated] "only cleaned skulls can be sold so they all hold the same value"; up to 1,500
 * honor a day across every clan, and each sale gives the clan "a percentage of the 1500 so probably 15% or so" as rep.
 * Values: common skulls 25, low xenos 50, mid 100, high 250, royals and boss trophies 500. A skull not listed (a new
 * one added later) sells as a common skull until it is given a value.
 * <p>
 * The catalogue's ORDER is its wire format (the buy packet sends an index), so new offers go on the end of their rank.
 * </p>
 */
public final class HonorShop {

    public enum Category {
        MATS,
        AMMO,
        ITEMS,
        GEAR
    }

    /**
     * One thing the clan sells.
     *
     * @param id   an avp_predator item id, or {@code trophy_hunter_book} for the enchanted book
     * @param card the card's short name ([stated] text never wider than its frame)
     */
    public record Offer(
        String id,
        String card,
        String name,
        int count,
        int price,
        ClanRank rank,
        Category category,
        String description
    ) {}

    public static final List<Offer> OFFERS = List.of(
        new Offer(
            "veritanium_shard",
            "Shard",
            "VERITANIUM SHARD",
            1,
            20,
            ClanRank.MARKED,
            Category.MATS,
            "A sliver of the yautja alloy. Crafting material."
        ),
        new Offer(
            "veritanium_arrow",
            "Arrows",
            "VERITANIUM ARROWS",
            16,
            60,
            ClanRank.MARKED,
            Category.AMMO,
            "Arrows tipped with veritanium."
        ),
        new Offer("veritanium_dart", "Darts", "VERITANIUM DARTS", 16, 60, ClanRank.MARKED, Category.AMMO, "Gauntlet darts."),
        new Offer("shuriken", "Stars", "SHURIKENS", 8, 80, ClanRank.MARKED, Category.AMMO, "Thrown veritanium stars."),
        new Offer(
            "rank_trim",
            "Rank Trim",
            "RANK TRIMS",
            1,
            2000,
            ClanRank.MARKED,
            Category.GEAR,
            "Each rank unlocks its own armour trim. Not in the game yet."
        ),
        new Offer("chain_whip", "Chain", "CHAIN WHIP", 1, 300, ClanRank.WORTHY, Category.ITEMS, "The gauntlet grapple."),
        new Offer("net", "Nets", "NETS", 4, 100, ClanRank.WORTHY, Category.AMMO, "Gauntlet nets that hold a creature still."),
        new Offer("fire_pellet", "Pellets", "FIRE PELLETS", 8, 80, ClanRank.WORTHY, Category.AMMO, "Gauntlet energy flechettes."),
        new Offer("veritanium_scrap", "Scrap", "VERITANIUM SCRAP", 1, 180, ClanRank.HONORED, Category.MATS, "Nine shards worth of alloy."),
        new Offer("veritanium_shovel", "Shovel", "VERITANIUM SHOVEL", 1, 400, ClanRank.HONORED, Category.ITEMS, "A veritanium shovel."),
        new Offer("veritanium_hoe", "Hoe", "VERITANIUM HOE", 1, 400, ClanRank.HONORED, Category.ITEMS, "A veritanium hoe."),
        new Offer(
            "veritanium_pickaxe",
            "Pickaxe",
            "VERITANIUM PICKAXE",
            1,
            450,
            ClanRank.HONORED,
            Category.ITEMS,
            "The fast way through veritanium blocks."
        ),
        new Offer("veritanium_axe", "Axe", "VERITANIUM AXE", 1, 500, ClanRank.HONORED, Category.ITEMS, "A veritanium axe."),
        new Offer("veritanium_sword", "Sword", "VERITANIUM SWORD", 1, 500, ClanRank.HONORED, Category.GEAR, "A veritanium sword."),
        new Offer("veritanium_bow", "Bow", "VERITANIUM BOW", 1, 600, ClanRank.HONORED, Category.GEAR, "A veritanium bow."),
        new Offer(
            "veritanium_shackles",
            "Shackles",
            "VERITANIUM SHACKLES",
            1,
            650,
            ClanRank.HONORED,
            Category.ITEMS,
            "Binds a creature. Cannot be crafted."
        ),
        new Offer("trip_mine", "Trip Mine", "TRIP MINES", 2, 150, ClanRank.PROVEN, Category.AMMO, "Laser trip mines."),
        new Offer("plasma_core", "Core", "PLASMA CORE", 1, 800, ClanRank.PROVEN, Category.MATS, "The heart of plasma weapons."),
        new Offer("smart_disc", "Disc", "SMART DISC", 1, 1000, ClanRank.PROVEN, Category.GEAR, "A returning throwing disc."),
        new Offer("combi_stick", "Combi", "COMBISTICK", 1, 1300, ClanRank.PROVEN, Category.GEAR, "The extending spear."),
        new Offer("hand_caster", "Caster", "HAND CASTER", 1, 2500, ClanRank.PROVEN, Category.GEAR, "A hand-held plasma caster."),
        new Offer(
            "trophy_hunter_book",
            "Book",
            "TROPHY HUNTER BOOK",
            1,
            3000,
            ClanRank.PROVEN,
            Category.ITEMS,
            "Swords and axes: heads drop 30% on a melee kill."
        ),
        new Offer("plasma_shuriken", "P. Stars", "PLASMA SHURIKENS", 4, 150, ClanRank.HUNT_KIN, Category.AMMO, "Plasma throwing stars."),
        new Offer(
            "pred_grenade_explosive",
            "Blast",
            "EXPLOSIVE GRENADES",
            4,
            150,
            ClanRank.HUNT_KIN,
            Category.AMMO,
            "Yautja explosive grenades."
        ),
        new Offer("pred_grenade_fire", "Fire", "FIRE GRENADES", 4, 150, ClanRank.HUNT_KIN, Category.AMMO, "Yautja fire grenades."),
        new Offer("pred_grenade_freeze", "Freeze", "FREEZE GRENADES", 4, 180, ClanRank.HUNT_KIN, Category.AMMO, "Yautja freeze grenades."),
        new Offer("pred_grenade_sticky", "Sticky", "STICKY GRENADES", 4, 180, ClanRank.HUNT_KIN, Category.AMMO, "Yautja sticky grenades."),
        new Offer(
            "pred_grenade_irradiated",
            "Rad",
            "IRRADIATED GRENADE",
            2,
            200,
            ClanRank.HUNT_KIN,
            Category.AMMO,
            "Yautja irradiated grenades."
        ),
        new Offer("whip", "Whip", "VERITANIUM WHIP", 1, 1600, ClanRank.HUNT_KIN, Category.GEAR, "The veritanium whip."),
        new Offer("battleaxe", "Battleaxe", "BATTLEAXE", 1, 2000, ClanRank.HUNT_KIN, Category.GEAR, "A two-handed yautja battleaxe."),
        new Offer("plasma_sword", "P. Sword", "PLASMA SWORD", 1, 2250, ClanRank.HUNT_KIN, Category.GEAR, "A plasma blade."),
        new Offer("plasma_bow", "P. Bow", "PLASMA BOW", 1, 2500, ClanRank.HUNT_KIN, Category.GEAR, "A plasma bow."),
        new Offer(
            "veritanium_ingot",
            "Ingot",
            "VERITANIUM INGOT",
            1,
            600,
            ClanRank.BLOOD_KIN,
            Category.MATS,
            "Pure veritanium. No use yet."
        ),
        new Offer(
            "cape_trim",
            "Cape Trim",
            "SPECIAL CAPE TRIM",
            1,
            2500,
            ClanRank.BLOOD_KIN,
            Category.GEAR,
            "The clan cape trim. Not in the game yet."
        ),
        new Offer("gauntlet", "Gauntlet", "GAUNTLET", 1, 3000, ClanRank.BLOOD_KIN, Category.ITEMS, "The wrist gauntlet."),
        new Offer("cloaking_device", "Cloak", "CLOAKING DEVICE", 1, 3000, ClanRank.BLOOD_KIN, Category.ITEMS, "Active camouflage."),
        new Offer("jungle_predator_boots", "Boots", "PREDATOR BOOTS", 1, 4500, ClanRank.BLOOD_KIN, Category.GEAR, "Jungle clan armour."),
        new Offer("jungle_predator_helmet", "Helmet", "PREDATOR HELMET", 1, 5000, ClanRank.BLOOD_KIN, Category.GEAR, "Jungle clan armour."),
        new Offer(
            "jungle_predator_leggings",
            "Legs",
            "PREDATOR LEGGINGS",
            1,
            5500,
            ClanRank.BLOOD_KIN,
            Category.GEAR,
            "Jungle clan armour."
        ),
        new Offer(
            "jungle_predator_chestplate",
            "Chest",
            "PREDATOR CHEST",
            1,
            6000,
            ClanRank.BLOOD_KIN,
            Category.GEAR,
            "Jungle clan armour."
        )
    );

    /** [stated] "set it to a large amount per day something like 1500 or so" - per player, every clan together. */
    public static final int SELL_DAILY = 1500;

    /** [stated] rep from selling is "a percentage of the 1500 so probably 15% or so". */
    public static final int SELL_REP_PERCENT = 15;

    private static final String BOOK = "trophy_hunter_book";

    private HonorShop() {}

    /** {@return the item an offer gives, or null when it is not in the game yet (WIP)} Works on both sides. */
    public static @Nullable Item item(Offer offer) {
        if (BOOK.equals(offer.id())) {
            return Items.ENCHANTED_BOOK;
        }

        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("avp_predator", offer.id())).orElse(null);
    }

    public static boolean isWip(Offer offer) {
        return item(offer) == null;
    }

    /** {@return the percent taken off for a player of this rank} 0 below the offer's rank. */
    public static int discount(Offer offer, ClanRank rank) {
        return Math.max(0, Math.min(25, 5 * (rank.ordinal() - offer.rank().ordinal())));
    }

    public static int price(Offer offer, ClanRank rank) {
        return Math.round(offer.price() * (100 - discount(offer, rank)) / 100.0F);
    }

    public static boolean unlocked(Offer offer, ClanRank rank) {
        return !rank.hostile() && rank.ordinal() >= offer.rank().ordinal();
    }

    /** A purchase from the Jungle Clan, checked here on the server whatever the client showed. */
    public static void buy(ServerPlayer player, int index) {
        if (index < 0 || index >= OFFERS.size()) {
            return;
        }

        var offer = OFFERS.get(index);
        var rank = ClanReputation.rank(player, YautjaClan.JUNGLE);

        if (rank.hostile()) {
            refuse(player, "The Jungle Clan will not trade with you.");
            return;
        }

        if (!unlocked(offer, rank)) {
            refuse(player, "The Jungle Clan sells that only to the " + offer.rank().displayName() + ".");
            return;
        }

        var item = item(offer);

        if (item == null) {
            refuse(player, "That is not in the game yet.");
            return;
        }

        var ledger = HonorLedger.get(player.server);
        var honor = ledger.entry(player.getUUID()).honor();
        var cost = price(offer, rank);

        if (honor < cost) {
            refuse(player, "You need " + cost + " honor.");
            return;
        }

        ledger.setHonor(player.getUUID(), honor - cost, YautjaHonorConfig.unlockThreshold());
        var stack = make(player, offer, item);

        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }

        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.6F, 0.7F);
    }

    private static ItemStack make(ServerPlayer player, Offer offer, Item item) {
        if (BOOK.equals(offer.id())) {
            var holder = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(TrophyHeads.TROPHY_HUNTER);

            if (holder.isPresent()) {
                return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(holder.get(), 1));
            }
        }

        return new ItemStack(item, offer.count());
    }

    // ------------------------------------------------------------------------------------------------ selling

    /** {@return the honor a cleaned skull sells for, or 0 if it cannot be sold} */
    public static int sellValue(ItemStack stack) {
        if (stack.is(Items.SKELETON_SKULL) || stack.is(Items.WITHER_SKELETON_SKULL)) {
            return 25;
        }

        if (
            !(stack.getItem() instanceof XenoSkullItem skull) || skull.caste() == null || skull.caste().kind() == XenoSkullCaste.Kind.HEAD
        ) {
            return 0;
        }

        return switch (skull.caste()) {
            case RUNNER, DRONE, PROWLER -> 50;
            case WARRIOR, SPITTER, CARRIER -> 100;
            case RAVAGER, RAZOR_CLAW, PRAETORIAN, CRUSHER, CHRYSALIS, PREDALIEN -> 250;
            case HARBINGER, QUEEN, EMPRESS -> 500;
            default -> skull.caste().kind() == XenoSkullCaste.Kind.TROPHY ? 500 : 25;
        };
    }

    /** Sells one of the named skull from the player's inventory to the Jungle Clan. */
    public static void sell(ServerPlayer player, String itemId) {
        if (ClanReputation.rank(player, YautjaClan.JUNGLE).hostile()) {
            refuse(player, "The Jungle Clan will not trade with you.");
            return;
        }

        var id = ResourceLocation.tryParse(itemId);
        var inventory = player.getInventory();

        for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);

            if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) {
                continue;
            }

            var value = sellValue(stack);

            if (value <= 0) {
                return;
            }

            var left = SELL_DAILY - ClanReputation.usedToday(player, "trophy_honor");

            if (left < value) {
                refuse(
                    player,
                    left <= 0
                        ? "The clans will buy no more trophies from you today."
                        : "The clans will buy only " + left + " more honor of trophies today."
                );
                return;
            }

            stack.shrink(1);
            ClanReputation.useToday(player, "trophy_honor", value);
            var ledger = HonorLedger.get(player.server);
            ledger.add(player.getUUID(), value, YautjaHonorConfig.unlockThreshold());
            ClanReputation.change(player, YautjaClan.JUNGLE, ClanReputation.rounded(value * SELL_REP_PERCENT / 100.0D), "sold a trophy");
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.6F, 0.7F);
            return;
        }
    }

    private static void refuse(ServerPlayer player, String message) {
        player.displayClientMessage(Component.literal(message), true);
    }
}
