package com.predator.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerCategory;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.predator.Predator;
import com.predator.common.gameplay.arena.ArenaBlocks;
import com.predator.common.gameplay.arena.menu.ArenaAltarMenu;
import com.predator.common.gameplay.clan.ClanRepEvents;
import com.predator.common.gameplay.clan.HonorShop;
import com.predator.common.gameplay.workstation.bounty.Bounty;
import com.predator.common.gameplay.workstation.bounty.BountyQuarry;
import com.predator.common.gameplay.wright.piece.StonePieces;
import com.predator.common.gameplay.wright.skull.TrophyHeads;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * The clan tabs in JEI, REI and EMI (through BLib's viewer pages): the Jungle Clan's honor exchange (buying, and
 * selling cleaned skulls), the Tracker's bounties and the altar offerings. Every page is built from the tables the game
 * itself uses ({@link HonorShop}, {@link BountyQuarry} with the honor config, the altar rules), so a change there shows
 * here with no change to this class. Items from mods that are not installed are skipped.
 * <p>
 * EMI does not show tooltips on input slots, so anything a player must know goes in the two note lines.
 */
public final class HonorViewerPages {

    public static final ResourceLocation EXCHANGE = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "honor_exchange");

    public static final ResourceLocation BOUNTIES = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "bounties");

    public static final ResourceLocation OFFERINGS = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "altar_offerings");

    private HonorViewerPages() {}

    public static void register() {
        // The exchange is opened from the faction hub, so it has no workstation.
        BLibViewers.registerCategory(
            ViewerCategory.of(
                EXCHANGE,
                Component.translatable("viewer.avp_predator.honor_exchange"),
                () -> new ItemStack(PredatorItems.VERITANIUM_SHARD.get())
            )
        );
        BLibViewers.registerPages(HonorViewerPages::exchangePages);

        BLibViewers.registerCategory(
            new ViewerCategory(
                BOUNTIES,
                Component.translatable("viewer.avp_predator.bounties"),
                () -> new ItemStack(PredatorItems.BOUNTY_MAP.get()),
                () -> List.of(new ItemStack(StonePieces.TRACKER_TABLE.get()))
            )
        );
        BLibViewers.registerPages(HonorViewerPages::bountyPages);

        BLibViewers.registerCategory(
            new ViewerCategory(
                OFFERINGS,
                Component.translatable("viewer.avp_predator.altar_offerings"),
                () -> new ItemStack(StonePieces.OFFERING_ALTAR.get()),
                () -> List.of(new ItemStack(StonePieces.OFFERING_ALTAR.get()), new ItemStack(ArenaBlocks.ARENA_ALTAR.get()))
            )
        );
        BLibViewers.registerPages(HonorViewerPages::offeringPages);
    }

    // ------------------------------------------------------------------------------------------------ honor exchange

    /** A page per offer that is in the game (WIP offers are skipped), then a page per skull sale value. */
    private static List<ViewerPage> exchangePages() {
        var pages = new ArrayList<ViewerPage>();

        for (var offer : HonorShop.OFFERS) {
            var stack = offerStack(offer);

            if (stack.isEmpty()) {
                continue;
            }

            pages.add(
                new ViewerPage(
                    EXCHANGE,
                    List.of(),
                    List.of(
                        ViewerSlot.of(stack)
                            .withTooltip(
                                Component.translatable("viewer.avp_predator.honor_exchange.discount").withStyle(ChatFormatting.GOLD),
                                Component.translatable("viewer.avp_predator.honor_exchange.where").withStyle(ChatFormatting.GRAY)
                            )
                    ),
                    List.of(
                        Component.translatable("viewer.avp_predator.honor_exchange.buy", offer.price()),
                        Component.translatable("viewer.avp_predator.honor_exchange.rank", offer.rank().displayName())
                            .withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            );
        }

        // Selling: every item the shop buys, a page per price.
        var byValue = new TreeMap<Integer, List<ItemStack>>();

        for (var stack : stacksWhere(stack -> HonorShop.sellValue(stack) > 0)) {
            byValue.computeIfAbsent(HonorShop.sellValue(stack), value -> new ArrayList<>()).add(stack);
        }

        byValue.forEach(
            (value, stacks) -> pages.add(
                new ViewerPage(
                    EXCHANGE,
                    List.of(ViewerSlot.of(stacks)),
                    List.of(),
                    List.of(
                        Component.translatable("viewer.avp_predator.honor_exchange.sell", value),
                        Component.translatable(
                            "viewer.avp_predator.honor_exchange.sell_limit",
                            HonorShop.SELL_DAILY,
                            HonorShop.SELL_REP_PERCENT
                        ).withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            )
        );

        return pages;
    }

    /** {@return what an offer hands over, or empty when it is not in the game yet} */
    private static ItemStack offerStack(HonorShop.Offer offer) {
        var item = HonorShop.item(offer);

        if (item == null) {
            return ItemStack.EMPTY;
        }

        if (item != Items.ENCHANTED_BOOK) {
            return new ItemStack(item, offer.count());
        }

        // The Trophy Hunter book: needs the world's enchantment registry; without it the page is left out.
        var level = Minecraft.getInstance().level;

        if (level == null) {
            return ItemStack.EMPTY;
        }

        return level.registryAccess()
            .registryOrThrow(Registries.ENCHANTMENT)
            .getHolder(TrophyHeads.TROPHY_HUNTER)
            .map(holder -> EnchantedBookItem.createForEnchantment(new EnchantmentInstance(holder, 1)))
            .orElse(ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------------------------------------ bounties

    /** A page per quarry whose mod is installed: the map in, the bounty map out, with the kill range and the pay. */
    private static List<ViewerPage> bountyPages() {
        var pages = new ArrayList<ViewerPage>();

        for (var quarry : BountyQuarry.values()) {
            if (!quarry.available()) {
                continue;
            }

            var maps = new ArrayList<ItemStack>();

            for (int need = quarry.min(); need <= quarry.max(); need++) {
                var map = new ItemStack(PredatorItems.BOUNTY_MAP.get());
                map.set(PredatorDataComponents.BOUNTY.get(), new Bounty(quarry.name(), need, 0, quarry.honor()));
                maps.add(map);
            }

            var kill = quarry.min() == quarry.max() ? quarry.label(quarry.min()) : quarry.min() + "-" + quarry.label(quarry.max());

            pages.add(
                new ViewerPage(
                    BOUNTIES,
                    List.of(ViewerSlot.of(new ItemStack(Items.MAP)), ViewerSlot.of(eggs(quarry))),
                    List.of(
                        ViewerSlot.of(maps)
                            .withTooltip(
                                Component.translatable("viewer.avp_predator.bounties.tier." + quarry.tier()).withStyle(ChatFormatting.GOLD),
                                Component.translatable("viewer.avp_predator.bounties.reward").withStyle(ChatFormatting.GRAY)
                            )
                    ),
                    List.of(
                        Component.translatable("viewer.avp_predator.bounties.kill", kill),
                        Component.translatable("viewer.avp_predator.bounties.pays", quarry.tier(), quarry.honor())
                            .withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            );
        }

        return pages;
    }

    /** The spawn eggs of every mob that counts for {@code quarry}, or its row icon when none has an egg. */
    private static List<ItemStack> eggs(BountyQuarry quarry) {
        var eggs = new ArrayList<ItemStack>();

        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            try {
                if (quarry.matches(type)) {
                    var egg = SpawnEggItem.byId(type);

                    if (egg != null) {
                        eggs.add(new ItemStack(egg));
                    }
                }
            } catch (RuntimeException ignored) {
                // Another mod's entity that fails the test is just not listed.
            }
        }

        return eggs.isEmpty() ? List.of(quarry.icon()) : eggs;
    }

    // ------------------------------------------------------------------------------------------------ offerings

    /** The Offering Altar's skulls, then a page per arena offering multiplier. */
    private static List<ViewerPage> offeringPages() {
        var pages = new ArrayList<ViewerPage>();
        var skulls = stacksWhere(ClanRepEvents::isCleanedSkull);

        if (!skulls.isEmpty()) {
            pages.add(
                new ViewerPage(
                    OFFERINGS,
                    List.of(ViewerSlot.of(new ItemStack(StonePieces.OFFERING_ALTAR.get())), ViewerSlot.of(skulls)),
                    List.of(),
                    List.of(
                        Component.translatable("viewer.avp_predator.altar_offerings.skull", ClanRepEvents.ALTAR_EACH),
                        Component.translatable("viewer.avp_predator.altar_offerings.skull_limit", ClanRepEvents.ALTAR_DAILY)
                            .withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            );
        }

        // Multipliers are in halves (2 = x1), as the altar screen keeps them.
        var byMultiplier = new TreeMap<Integer, List<ItemStack>>();

        for (var stack : stacksWhere(stack -> ArenaAltarMenu.multiplierOf(stack) > 0)) {
            byMultiplier.computeIfAbsent(ArenaAltarMenu.multiplierOf(stack), value -> new ArrayList<>()).add(stack);
        }

        byMultiplier.forEach(
            (halves, stacks) -> pages.add(
                new ViewerPage(
                    OFFERINGS,
                    List.of(ViewerSlot.of(new ItemStack(ArenaBlocks.ARENA_ALTAR.get())), ViewerSlot.of(stacks)),
                    List.of(),
                    List.of(
                        Component.translatable(
                            "viewer.avp_predator.altar_offerings.arena",
                            halves % 2 == 0 ? String.valueOf(halves / 2) : String.valueOf(halves / 2.0D)
                        ),
                        Component.translatable("viewer.avp_predator.altar_offerings.arena_detail").withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            )
        );

        return pages;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** One stack of every registered item that passes {@code test}; an item whose test throws is skipped. */
    static List<ItemStack> stacksWhere(Predicate<ItemStack> test) {
        var stacks = new ArrayList<ItemStack>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }

            try {
                var stack = new ItemStack(item);

                if (test.test(stack)) {
                    stacks.add(stack);
                }
            } catch (RuntimeException ignored) {
                // Another mod's item that fails the test is just not listed.
            }
        }

        return stacks;
    }
}
