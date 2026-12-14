package com.predator.common.gameplay.entity.living.worshipper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The worshippers' trades, priced in gold (nuggets for small trades, ingots for big ones). Two trades a level, five
 * levels. The Worshipper, the Chosen and warriors do not trade; spears, shields and xeno skulls are never sold. Items
 * are named by id, so an unregistered piece drops out of the list instead of breaking the villager.
 */
public final class WorshipperTrades {

    /** Experience a trade gives at each level, and the totals that reach the next level - vanilla's own. */
    private static final int[] TRADE_XP = { 2, 5, 10, 15, 30 };

    public static final int[] LEVEL_XP = { 0, 10, 70, 150, 250 };

    /** Builds a result that needs the world: an enchanted piece, a potion, a map. Null skips the trade this time. */
    @FunctionalInterface
    private interface Special {

        @Nullable
        ItemStack make(ServerLevel level, Entity trader);
    }

    private record T(
        int level,
        String costId,
        int costCount,
        String resultId,
        int resultCount,
        int maxUses,
        @Nullable Special special
    ) {

        T(int level, String costId, int costCount, String resultId, int resultCount, int maxUses) {
            this(level, costId, costCount, resultId, resultCount, maxUses, null);
        }
    }

    /**
     * Where the Tracker's map points: the jungle temple. Our own tag ({@code data/avp_predator/tags/worldgen/structure/
     * tracker_maps.json}) because vanilla only fills its jungle-explorer tag in the experimental trade-rebalance pack.
     */
    private static final TagKey<Structure> TRACKER_MAPS = TagKey.create(
        Registries.STRUCTURE,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "tracker_maps")
    );

    private static ItemStack enchanted(ServerLevel level, Entity trader, Item item) {
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return EnchantmentHelper.enchantItem(
            trader.getRandom(),
            new ItemStack(item),
            15,
            level.registryAccess(),
            registry.get(EnchantmentTags.ON_TRADED_EQUIPMENT).map(set -> set)
        );
    }

    /**
     * Temples already found, per dimension and 512-block area, with when the answer runs out. The structure search
     * reaches 100 chunks out and runs on the server thread, and every worshipper in a village (and every reset of their
     * offers) asked again, so one area now searches once, a miss as long as a find. Cleared on server stop. Trackers
     * near a player warm this ahead of time ({@link #warmTempleCache}), so the search does not run on the trade click.
     */
    private static final java.util.Map<String, Object[]> TEMPLE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private static final long TEMPLE_FOUND_TICKS = 20L * 60L * 30L;

    /** A miss searched the whole 100-chunk radius, the most expensive case, so it is not repeated sooner. */
    private static final long TEMPLE_MISSING_TICKS = 20L * 60L * 30L;

    /** Server stop: the next world has its own temples. */
    public static void clearTempleCache() {
        TEMPLE_CACHE.clear();
    }

    /**
     * Runs the temple search now, from a Tracker's own tick, so the trade click that unlocks the temple map finds the
     * answer cached. Cheap when the area is already cached.
     */
    public static void warmTempleCache(ServerLevel level, BlockPos from) {
        nearestTemple(level, from);
    }

    private static @Nullable BlockPos nearestTemple(ServerLevel level, BlockPos from) {
        var key = level.dimension().location() + "/" + (from.getX() >> 9) + "/" + (from.getZ() >> 9);
        var now = level.getGameTime();
        var cached = TEMPLE_CACHE.get(key);

        if (cached != null && (long) cached[1] > now) {
            return (BlockPos) cached[0];
        }

        var found = level.findNearestMapStructure(TRACKER_MAPS, from, 100, true);
        TEMPLE_CACHE.put(key, new Object[] { found, now + (found != null ? TEMPLE_FOUND_TICKS : TEMPLE_MISSING_TICKS) });
        return found;
    }

    /** The cartographer's own way of drawing an explorer map (vanilla TreasureMapForEmeralds). Null if none is near. */
    private static @Nullable ItemStack templeMap(ServerLevel level, Entity trader) {
        BlockPos target = nearestTemple(level, trader.blockPosition());
        if (target == null) {
            return null;
        }
        var map = MapItem.create(level, target.getX(), target.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, target, "+", MapDecorationTypes.JUNGLE_TEMPLE);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.avp_predator.tracker_temple_map"));
        return map;
    }

    private WorshipperTrades() {}

    /** Every offer this profession has unlocked at {@code level} (1-5), lowest level first. */
    public static List<MerchantOffer> offers(WorshipperJob job, int fromLevel, int toLevel) {
        return offers(job, fromLevel, toLevel, null, null);
    }

    /**
     * As above; with a level and the trader, the trades that need the world (enchanted pieces, potions, the temple map)
     * are made too. Without one (never, on the server) they are left out rather than given half-made.
     */
    public static List<MerchantOffer> offers(
        WorshipperJob job,
        int fromLevel,
        int toLevel,
        @Nullable ServerLevel level,
        @Nullable Entity trader
    ) {
        var out = new ArrayList<MerchantOffer>();

        for (var t : table(job)) {
            if (t.level < fromLevel || t.level > toLevel) {
                continue;
            }

            var cost = item(t.costId);
            ItemStack resultStack;

            if (t.special != null) {
                resultStack = level == null || trader == null ? null : t.special.make(level, trader);
            } else {
                var result = item(t.resultId);
                resultStack = result == null ? null : new ItemStack(result, t.resultCount);
            }

            if (cost == null || resultStack == null || resultStack.isEmpty()) {
                continue;
            }

            out.add(
                new MerchantOffer(
                    new ItemCost(cost, t.costCount),
                    Optional.empty(),
                    resultStack,
                    t.maxUses,
                    TRADE_XP[t.level - 1],
                    0.05F
                )
            );
        }

        return out;
    }

    /**
     * Called once per trade from the worshipper's notifyTrade: every cost paid in a filled container (by crafting
     * remainder, or as a bucket item) hands the empty container back - into the inventory, or at the player's feet.
     */
    public static void returnContainers(net.minecraft.world.entity.player.Player player, MerchantOffer offer) {
        giveBack(player, offer.getItemCostA());
        offer.getItemCostB().ifPresent(cost -> giveBack(player, cost));
    }

    /**
     * Brings a saved trade list up to date with fixes to trades that could never be completed (the metalsmith's 2 lava
     * buckets, which do not stack, are now 1 for 5 gold nuggets). Uses, demand, XP and the restock limit carry over.
     */
    public static void repairSavedOffers(net.minecraft.world.item.trading.MerchantOffers offers) {
        for (var index = 0; index < offers.size(); index++) {
            var saved = offers.get(index);
            var cost = saved.getItemCostA();

            if (cost.item().value() == Items.LAVA_BUCKET && cost.count() > 1) {
                offers.set(
                    index,
                    new MerchantOffer(
                        new ItemCost(Items.LAVA_BUCKET, 1),
                        Optional.empty(),
                        new ItemStack(Items.GOLD_NUGGET, 5),
                        saved.getUses(),
                        saved.getMaxUses(),
                        saved.getXp(),
                        saved.getPriceMultiplier(),
                        saved.getDemand()
                    )
                );
            }
        }
    }

    private static void giveBack(net.minecraft.world.entity.player.Player player, ItemCost cost) {
        var container = emptyContainerOf(cost.item().value());

        if (container != null) {
            player.getInventory().placeItemBackInInventory(new ItemStack(container, cost.count()));
        }
    }

    /**
     * The empty container a filled one leaves, or null. Powder snow buckets have no crafting remainder, hence the
     * second test.
     */
    private static @Nullable Item emptyContainerOf(Item item) {
        var remainder = item.getCraftingRemainingItem();

        if (remainder != null) {
            return remainder;
        }

        if (
            item != Items.BUCKET && (item instanceof net.minecraft.world.item.BucketItem
                || item instanceof net.minecraft.world.item.SolidBucketItem
                || item instanceof net.minecraft.world.item.MilkBucketItem)
        ) {
            return Items.BUCKET;
        }

        return null;
    }

    private static Item item(String id) {
        var location = ResourceLocation.tryParse(id.contains(":") ? id : "minecraft:" + id);
        if (location == null) {
            return null;
        }
        var item = BuiltInRegistries.ITEM.getOptional(location).orElse(Items.AIR);
        return item == Items.AIR ? null : item;
    }

    private static final String N = "gold_nugget";

    private static final String I = "gold_ingot";

    private static List<T> table(WorshipperJob job) {
        return switch (job) {
            case WRIGHT -> List.of(
                new T(1, "jungle_planks", 16, N, 3, 16),
                new T(1, N, 4, "avp_predator:reed_mat_bed", 1, 8),
                new T(2, "red_dye", 6, N, 4, 16),
                new T(2, N, 6, "avp_predator:woven_rug", 1, 8),
                new T(3, "stripped_jungle_log", 12, I, 1, 12),
                new T(3, I, 1, "avp_predator:woven_basket", 1, 8),
                new T(4, "string", 16, N, 4, 12),
                new T(4, I, 1, "avp_predator:clay_candles", 4, 8),
                new T(5, I, 2, "avp_predator:clay_lantern", 1, 6),
                new T(5, I, 4, "avp_predator:feathered_headdress", 1, 4)
            );
            case MASON -> List.of(
                new T(1, "clay_ball", 10, N, 3, 16),
                new T(1, N, 4, "avp_predator:village_bricks", 8, 16),
                new T(2, "cobblestone", 20, N, 3, 16),
                new T(2, N, 5, "avp_predator:village_red_bricks", 8, 16),
                new T(3, "stone", 16, N, 4, 16),
                new T(3, I, 1, "avp_predator:village_red_glyph_1", 4, 12),
                new T(4, "terracotta", 12, I, 1, 12),
                new T(4, I, 1, "avp_predator:stepped_planter", 1, 8),
                new T(5, I, 3, "avp_predator:calendar_stone", 1, 4),
                new T(5, I, 4, "avp_predator:sun_disc", 1, 4)
            );
            case METALSMITH -> List.of(
                new T(1, "coal", 15, N, 3, 16),
                new T(1, I, 1, "iron_sword", 1, 8),
                new T(2, "iron_ingot", 4, N, 5, 12),
                new T(2, I, 1, "iron_axe", 1, 8),
                // One bucket (two never fit the trade slot: buckets do not stack), and the bucket comes back.
                new T(3, "lava_bucket", 1, N, 5, 8),
                new T(3, N, 6, "chain", 4, 12),
                new T(4, I, 3, "iron_sword", 1, 4, (level, trader) -> enchanted(level, trader, Items.IRON_SWORD)),
                new T(5, I, 8, "avp_predator:veritanium_shard", 1, 2)
            );
            case ARMORER -> List.of(
                new T(1, "leather", 6, N, 4, 16),
                new T(1, N, 5, "leather_chestplate", 1, 8),
                new T(2, "rabbit_hide", 5, N, 3, 16),
                new T(2, N, 4, "leather_leggings", 1, 8),
                new T(3, "iron_ingot", 4, N, 5, 12),
                new T(3, I, 2, "iron_helmet", 1, 6),
                new T(4, "string", 10, N, 3, 12),
                new T(4, I, 3, "iron_chestplate", 1, 4),
                new T(
                    5,
                    I,
                    3,
                    "leather_helmet",
                    1,
                    4,
                    (level, trader) -> enchanted(
                        level,
                        trader,
                        List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS)
                            .get(trader.getRandom().nextInt(4))
                    )
                )
            );
            case BUTCHER -> List.of(
                new T(1, "chicken", 14, N, 3, 16),
                new T(1, N, 4, "cooked_porkchop", 6, 16),
                new T(2, "porkchop", 7, N, 3, 16),
                new T(2, N, 3, "rabbit_stew", 1, 12),
                new T(3, "mutton", 7, N, 3, 16),
                new T(3, N, 6, "leather", 5, 12),
                new T(4, "bone", 12, N, 3, 16),
                new T(4, N, 3, "bone_meal", 16, 12),
                new T(5, I, 1, "cooked_beef", 8, 12)
            );
            case GATHERER -> List.of(
                new T(1, "cocoa_beans", 22, N, 3, 16),
                new T(1, N, 3, "red_dye", 4, 16),
                new T(2, "melon", 4, N, 3, 16),
                new T(2, N, 4, "glow_berries", 6, 12),
                new T(3, "sweet_berries", 16, N, 3, 16),
                new T(3, N, 5, "honey_bottle", 3, 12),
                new T(4, "poppy", 12, N, 4, 16),
                new T(4, I, 1, "avp_predator:red_dye_bucket", 1, 6),
                new T(5, I, 1, "glistering_melon_slice", 4, 8),
                new T(5, I, 1, "avp_predator:blue_dye_bucket", 1, 4)
            );
            case SHAMAN -> List.of(
                new T(1, "bone", 16, N, 3, 16),
                new T(1, N, 4, "lapis_lazuli", 2, 16),
                new T(2, "spider_eye", 2, N, 3, 16),
                new T(2, N, 5, "glowstone_dust", 4, 12),
                new T(3, "glass_bottle", 9, N, 3, 16),
                new T(3, I, 1, "potion", 1, 8, (level, trader) -> PotionContents.createItemStack(Items.POTION, Potions.HEALING)),
                new T(4, "rabbit_foot", 4, I, 1, 12),
                new T(4, I, 1, "experience_bottle", 3, 8),
                new T(5, I, 2, "ender_pearl", 1, 6),
                new T(5, I, 2, "potion", 1, 6, (level, trader) -> PotionContents.createItemStack(Items.POTION, Potions.REGENERATION))
            );
            case TRACKER -> List.of(
                new T(1, "paper", 24, N, 3, 16),
                new T(1, N, 3, "map", 1, 12),
                new T(2, "string", 15, N, 3, 16),
                new T(2, N, 4, "lead", 1, 12),
                new T(3, "compass", 2, I, 1, 12),
                new T(3, I, 2, "filled_map", 1, 4, WorshipperTrades::templeMap),
                new T(4, "feather", 8, N, 3, 16),
                new T(4, I, 1, "spyglass", 1, 8)
            );
            default -> List.of();
        };
    }
}
