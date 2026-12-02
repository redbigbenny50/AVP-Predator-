package com.predator.client;

import com.blib.api.client.faction_hub.v1.FactionHub;
import com.blib.api.client.faction_hub.v1.FactionHubEmblem;
import com.blib.api.client.faction_hub.v1.FactionHubEntry;
import com.blib.api.client.faction_hub.v1.FactionHubInfo;
import com.blib.api.client.faction_hub.v1.FactionHubModule;
import com.blib.api.client.faction_hub.v1.FactionHubSlot;
import com.blib.api.client.faction_hub.v1.FactionHubView;
import com.blib.api.client.mod.v1.BLibClientMod;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;

/**
 * Nov 29 - avp_predator's page in the faction hub (the screen itself is BLib's): the clans, as in the approved mockup.
 * <p>
 * The Jungle clan is the only clan in the game; [stated] the others "should also say works in progress". Honor, hunts
 * won and Jungle Clan reputation are this player's real numbers, asked for when the page opens; the rank and its bar
 * come from the reputation. Special hunts say work in progress.
 * </p>
 */
public final class PredatorFactionHub implements FactionHubModule {

    /**
     * Dec 1 - [stated] the Jungle Clan "are based on the most common predators we see in the films and ... are well
     * versed on all weapons ... no special buffs ... they are the base yautja", hold territory shared by human
     * expansion, favour warm tropical climates and keep the honor code. Champions are a list: [stated] "there will be
     * additional champions not just 1 forever".
     */
    private static final List<FactionHubInfo> JUNGLE_INFO = List.of(
        FactionHubInfo.text("The hunters of legend, and the clan humanity knows best. Students of every weapon, bound by the honor code."),
        FactionHubInfo.section("CLAN PROFILE:", "Unchanged stats", "50/50 ranged, melee", "Jungle biomes"),
        FactionHubInfo.section("CHAMPIONS:", "Wolf")
    );

    /** Dec 1 - the Jungle Clan's story, as worded with him for the Clan History page. */
    private static final List<String> JUNGLE_STORY = List.of(
        "These are the hunters of legend, the ones humanity remembers. They stalk the steaming jungles and favor the "
            + "sweltering heat it offers. Their hunting grounds have long overlapped with humanity's spread into the galaxy, "
            + "causing most of mankind's encounters with the yautja to be with this clan. Recently, however, other yautja "
            + "clans have begun to take notice of these encounters.",
        "The Jungle Clan studies every weapon in the arsenal. Blade, spear, disc and caster are all familiar in their "
            + "hands. Other clans may surpass them with a chosen weapon, but none are as well rounded. They hold to the "
            + "honor code more strictly than any other clan, hunting only worthy prey and never the unarmed. They are "
            + "hunters in the purest sense."
    );

    /**
     * Dec 1 - how the Jungle Clan sees each other clan, in list order. ⚠ PLACEHOLDERS from the mockup until he decides
     * them; "UNKNOWN" is drawn dim.
     */
    private static final List<String[]> JUNGLE_RELATIONS = List.of(
        new String[] { "LOST CLAN", "WARY" },
        new String[] { "WARLORD CLAN", "RIVALS" },
        new String[] { "RONIN CLAN", "DISHONORED" },
        new String[] { "MIDNIGHT CLAN", "RESPECTED" },
        new String[] { "PRIMAL CLAN", "UNKNOWN" }
    );

    /**
     * Dec 2 - [stated] "i say we add it for them might as well since we wrote it" and "anything missing just put work
     * in progress": the biome is not decided yet. [stated] "their champion is Jotun".
     */
    private static final List<FactionHubInfo> MIDNIGHT_INFO = List.of(
        FactionHubInfo.text("Marked in ash, they live only for the hunt. Brutal blades who keep to themselves, but end every fight."),
        FactionHubInfo.section("CLAN PROFILE:", "15% less damage", "Melee, rarely dodges", "Biome: in progress"),
        FactionHubInfo.section("CHAMPIONS:", "Jotun")
    );

    /** Dec 2 - the Midnight Clan's story, as worded with him. */
    private static final List<String> MIDNIGHT_STORY = List.of(
        "When a Midnight youngling comes of age, it brings everything it has ever owned to the fire. In the Ceremony of "
            + "Ash, every trinket, trophy and keepsake of its old life is burned down to nothing. The ashes are mixed with a "
            + "sacred solvent and worked into its hide until the stain sets for good. The youngling rises an Unblooded, grey "
            + "as a dead fire. Its past is gone, and from that day on, all that remains is the hunt.",
        "The Midnight are the most brutal blades among the clans. They rarely dodge and never hang back, preferring to "
            + "close in and cut. It is said a Midnight in its bloodrage shrugs off wounds that would drop any other warrior, "
            + "and keeps coming. Yet for all their fury, the Midnight seldom go looking for a fight with other clans, keeping "
            + "instead to their own traditions. However, when a conflict does find them, the Midnight are the ones who end it."
    );

    /** The Midnight Clan's place in {@link #ENTRIES}. */
    private static final int MIDNIGHT_ENTRY = 4;

    private static final List<FactionHubInfo> WIP_INFO = List.of(FactionHubInfo.section("STATUS:", "Work in progress"));

    private static final List<FactionHubEntry> ENTRIES = List.of(
        new FactionHubEntry("JUNGLE CLAN", "JUNGLE\nCLAN", FactionHubEmblem.sprite(texture("jungle_clan")), JUNGLE_INFO),
        new FactionHubEntry("LOST CLAN", "LOST\nCLAN", FactionHubEmblem.sprite(texture("lost_clan")), WIP_INFO),
        new FactionHubEntry("WARLORD CLAN", "WARLORD\nCLAN", FactionHubEmblem.sprite(texture("warlord_clan")), WIP_INFO),
        new FactionHubEntry("RONIN CLAN", "RONIN\nCLAN", FactionHubEmblem.placeholder(), WIP_INFO),
        new FactionHubEntry("MIDNIGHT CLAN", "MIDNIGHT\nCLAN", FactionHubEmblem.placeholder(), MIDNIGHT_INFO),
        new FactionHubEntry("PRIMAL CLAN", "PRIMAL\nCLAN", FactionHubEmblem.placeholder(), WIP_INFO)
    );

    /** [stated] "once they reach 2500 honor and have won 5 hunts they can turn off the automatic hunts". */
    private static final int CHOOSE_HUNTS_HONOR = 2500;

    private static final int CHOOSE_HUNTS_WINS = 5;

    /** The player's honor and hunts won, as the server last said. */
    private static volatile int honor;

    private static volatile int huntsWon;

    private static volatile int jungleRep;

    // Dec 1 - the Clan History page's record, as the server last said.
    private static volatile int huntsLost;

    private static volatile int challengesWon;

    private static volatile int challengesIssued;

    private static volatile int membersSlain;

    private static volatile int huntersDefeated;

    private static volatile int championsDefeated;

    private static volatile int midnightSlain;

    private static volatile int midnightHunters;

    private static volatile int midnightChampions;

    /** From S2CClanHistoryPayload. */
    public static void receiveHistory(com.predator.common.network.packet.S2CClanHistoryPayload data) {
        huntsLost = data.huntsLost();
        challengesWon = data.challengesWon();
        challengesIssued = data.challengesIssued();
        membersSlain = data.membersSlain();
        huntersDefeated = data.huntersDefeated();
        championsDefeated = data.championsDefeated();
        midnightSlain = data.midnightSlain();
        midnightHunters = data.midnightHunters();
        midnightChampions = data.midnightChampions();
    }

    /** Honor of trophies sold today (every clan together). */
    private static volatile int soldToday;

    // The honor exchange's state on this client.
    private static final List<String> SHOP_CATEGORIES = List.of("MATS", "AMMO", "ITEMS", "GEAR", "SELL");

    private static final int SELL = 4;

    private static int shopCategory;

    private static int shopPage;

    private static int shopSelected = -1;

    private PredatorFactionHub() {}

    public static void register(BLibClientMod mod) {
        FactionHub.register(mod, new PredatorFactionHub());
    }

    /** From S2CClanHubDataPayload. */
    public static void receive(com.predator.common.network.packet.S2CClanHubDataPayload data) {
        PredatorFactionHub.honor = data.honor();
        PredatorFactionHub.huntsWon = data.huntsWon();
        PredatorFactionHub.jungleRep = data.jungleRep();
        PredatorFactionHub.soldToday = data.soldToday();
        PredatorFactionHub.autoHunt = data.autoHunt();
        PredatorFactionHub.challengesUnlocked = data.challengesUnlocked();
        PredatorFactionHub.huntBusy = data.huntBusy();
        PredatorFactionHub.challenge = data.challenge();
        PredatorFactionHub.tierWait = data.tierWait();
        PredatorFactionHub.championWait = data.championWait();

        // A challenge was accepted: back to the overview, which now shows it.
        if (!data.challenge().isEmpty()) {
            choosing = false;
        }
    }

    // Nov 29 - the player's hunts, as the server last said.
    private static volatile boolean autoHunt = true;

    private static volatile boolean challengesUnlocked;

    private static volatile boolean huntBusy;

    private static volatile String challenge = "";

    private static volatile int tierWait;

    private static volatile int championWait;

    /** The challenge picker is open in place of the clan overview. */
    private static boolean choosing;

    private static int challengeCategory;

    private static int challengeSelected = -1;

    /** {@return the Jungle Clan rank, as the server last said} */
    public static com.predator.common.gameplay.clan.ClanRank jungleRank() {
        return com.predator.common.gameplay.clan.ClanRank.of(jungleRep);
    }

    public static int jungleRep() {
        return jungleRep;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("avp_predator", "textures/gui/faction_hub/" + name + ".png");
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    @Override
    public FactionHubSlot slot() {
        return FactionHubSlot.PREDATOR;
    }

    @Override
    public String title() {
        return "CLANS";
    }

    @Override
    public List<String> tabs() {
        return List.of("CLANS", "REPUTATION", "HUNTS", "EXCHANGE");
    }

    @Override
    public ResourceLocation subtitleTexture() {
        return texture("glyphs");
    }

    @Override
    public String counter() {
        return "HONOR " + number(honor);
    }

    @Override
    public List<FactionHubEntry> entries() {
        return ENTRIES;
    }

    @Override
    public List<String> buttons() {
        return List.of("CLAN OVERVIEW", "CLAN HISTORY", "HONOR EXCHANGE", "CLAN REWARDS");
    }

    @Override
    public void onOpen() {
        choosing = false;
        com.predator.Predator.MOD.networking().sendToServer(com.predator.common.network.packet.C2SClanHubRequestPayload.INSTANCE);
    }

    @Override
    public FactionHubView view(int tab, int entry, int button) {
        switch (tab) {
            case 1:
                return reputation();
            case 2:
                return new FactionHubView.Wip(
                    List.of("WORK IN PROGRESS", "SPECIAL HUNT EVENTS", "ONE OF A KIND PREY", "COMING IN A LATER UPDATE"),
                    new FactionHubView.Panel(
                        "SPECIAL HUNTS",
                        List.of(
                            FactionHubInfo.text("Special events. Enter a hunt instance and face a one of a kind enemy for honor."),
                            FactionHubInfo.section("STATUS:", "Work in progress")
                        ),
                        List.of()
                    )
                );
            case 3:
                return entry == 0 ? shop() : otherClanShop(entry);
            default:
                break;
        }

        // Dec 2 - the Midnight Clan has its description and history page; its other pages are work in progress.
        if (entry == MIDNIGHT_ENTRY) {
            if (button == 1) {
                return midnightHistory();
            }

            var name = ENTRIES.get(entry).name();
            return new FactionHubView.Wip(
                List.of("WORK IN PROGRESS", name, "COMING IN A LATER UPDATE"),
                new FactionHubView.Panel(name, MIDNIGHT_INFO, buttons())
            );
        }

        if (entry != 0) {
            // [stated] the other clans "should also say works in progress".
            var name = ENTRIES.get(entry).name();
            return new FactionHubView.Wip(
                List.of("WORK IN PROGRESS", name, "COMING IN A LATER UPDATE"),
                new FactionHubView.Panel(name, WIP_INFO, List.of())
            );
        }

        return switch (button) {
            case 0 -> choosing ? challengePicker() : clanOverview();
            case 1 -> clanHistory();
            case 2 -> shop();
            case 3 -> FactionHubView.wip("WORK IN PROGRESS", "CLAN REWARDS", "COMING IN A LATER UPDATE");
            default -> FactionHubView.CARDS;
        };
    }

    /**
     * Dec 1 - the Clan History page, as the approved mockup: the clan's story, how it sees the other clans, and this
     * player's own record with it. [stated] ranks, fighting style and the champion section were left out.
     */
    private static FactionHubView clanHistory() {
        var blocks = new java.util.ArrayList<FactionHubView.ArticleBlock>();
        blocks.add(new FactionHubView.Heading("THE JUNGLE CLAN"));

        for (var paragraph : JUNGLE_STORY) {
            blocks.add(new FactionHubView.Paragraph(paragraph));
        }

        blocks.add(new FactionHubView.Heading("CLAN RELATIONS"));

        for (var relation : JUNGLE_RELATIONS) {
            blocks.add(new FactionHubView.Row(relation[0], relation[1], "UNKNOWN".equals(relation[1])));
        }

        blocks.add(new FactionHubView.Heading("YOUR HISTORY"));
        blocks.add(new FactionHubView.Row("HUNTS WON", number(huntsWon), false));
        blocks.add(new FactionHubView.Row("HUNTS LOST", number(huntsLost), false));
        blocks.add(new FactionHubView.Row("CHALLENGES WON", number(challengesWon) + " OF " + number(challengesIssued), false));
        blocks.add(new FactionHubView.Row("CLAN MEMBERS SLAIN", number(membersSlain), false));
        blocks.add(new FactionHubView.Row("HUNTERS DEFEATED", number(huntersDefeated), false));
        blocks.add(new FactionHubView.Row("CHAMPIONS DEFEATED", number(championsDefeated), false));
        return new FactionHubView.Article("CLAN HISTORY", blocks);
    }

    /**
     * Dec 2 - the Midnight Clan's history page: its story, its relations (work in progress) and this player's kills of
     * its members. Hunts and challenges are the Jungle Clan's, so they are not repeated here.
     */
    private static FactionHubView midnightHistory() {
        var blocks = new java.util.ArrayList<FactionHubView.ArticleBlock>();
        blocks.add(new FactionHubView.Heading("THE MIDNIGHT CLAN"));

        for (var paragraph : MIDNIGHT_STORY) {
            blocks.add(new FactionHubView.Paragraph(paragraph));
        }

        blocks.add(new FactionHubView.Heading("CLAN RELATIONS"));
        blocks.add(new FactionHubView.Paragraph("Work in progress."));
        blocks.add(new FactionHubView.Heading("YOUR HISTORY"));
        blocks.add(new FactionHubView.Row("CLAN MEMBERS SLAIN", number(midnightSlain), false));
        blocks.add(new FactionHubView.Row("HUNTERS DEFEATED", number(midnightHunters), false));
        blocks.add(new FactionHubView.Row("CHAMPIONS DEFEATED", number(midnightChampions), false));
        return new FactionHubView.Article("CLAN HISTORY", blocks);
    }

    /**
     * The reputation tab: the Jungle Clan rank, the reputation and the next rank, and how it is earned and lost. The
     * overview layout the mockup approved.
     */
    private static FactionHubView reputation() {
        var rank = jungleRank();
        var next = rank.next();
        return new FactionHubView.Overview(
            "CLAN REPUTATION",
            "JUNGLE CLAN",
            rank.label(),
            com.predator.common.gameplay.clan.ClanRank.values().length,
            rank.ordinal() + 1,
            List.of(
                new FactionHubView.Stat("REPUTATION", number(jungleRep)),
                new FactionHubView.Stat("NEXT RANK", next == null ? "NONE" : next.label() + " AT " + number(next.startsAt()))
            ),
            "Worthy kills, trades, defending worshippers, altar offerings, won hunts and won challenges raise it. Running from a fight, lost hunts, captured yautja and witnessed kills lower it.",
            null
        );
    }

    /** [stated] other clans' shops "say work in progress for now". */
    private static FactionHubView otherClanShop(int entry) {
        var name = ENTRIES.get(entry).name();
        return new FactionHubView.Wip(
            List.of("WORK IN PROGRESS", name + " EXCHANGE", "COMING IN A LATER UPDATE"),
            new FactionHubView.Panel(name, WIP_INFO, List.of())
        );
    }

    // ------------------------------------------------------------------------------------------------ the shop

    private static final FactionHubView.ShopHandler SHOP_HANDLER = new FactionHubView.ShopHandler() {

        @Override
        public void category(int index) {
            shopCategory = index;
            shopPage = 0;
            shopSelected = -1;
        }

        @Override
        public void select(int index) {
            shopSelected = shopSelected == index ? -1 : index;
        }

        @Override
        public void page(int delta) {
            var pages = Math.max(1, (shopSize() + 7) / 8);
            shopPage = Math.max(0, Math.min(pages - 1, shopPage + delta));
            shopSelected = -1;
        }

        @Override
        public void action(int index) {
            if (shopCategory == SELL) {
                var sellable = sellable();
                var i = shopPage * 8 + shopSelected;

                if (shopSelected >= 0 && i < sellable.size()) {
                    var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(sellable.get(i).getItem()).toString();
                    com.predator.Predator.MOD.networking().sendToServer(new com.predator.common.network.packet.C2SShopSellPayload(id));
                }

                return;
            }

            var offers = offers();
            var i = shopPage * 8 + shopSelected;

            if (shopSelected >= 0 && i < offers.size()) {
                var offer = com.predator.common.gameplay.clan.HonorShop.OFFERS.indexOf(offers.get(i));
                com.predator.Predator.MOD.networking().sendToServer(new com.predator.common.network.packet.C2SShopBuyPayload(offer));
            }
        }
    };

    private static List<com.predator.common.gameplay.clan.HonorShop.Offer> offers() {
        var category = com.predator.common.gameplay.clan.HonorShop.Category.values()[Math.min(shopCategory, 3)];
        return com.predator.common.gameplay.clan.HonorShop.OFFERS.stream().filter(offer -> offer.category() == category).toList();
    }

    /** The player's cleaned skulls, one stack per kind with the total count, in inventory order. */
    private static List<net.minecraft.world.item.ItemStack> sellable() {
        var out = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
        var player = net.minecraft.client.Minecraft.getInstance().player;

        if (player == null) {
            return out;
        }

        var inventory = player.getInventory();

        for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);

            if (stack.isEmpty() || com.predator.common.gameplay.clan.HonorShop.sellValue(stack) <= 0) {
                continue;
            }

            var merged = false;

            for (var existing : out) {
                if (existing.is(stack.getItem())) {
                    existing.grow(stack.getCount());
                    merged = true;
                    break;
                }
            }

            if (!merged) {
                out.add(new net.minecraft.world.item.ItemStack(stack.getItem(), stack.getCount()));
            }
        }

        return out;
    }

    private static int shopSize() {
        return shopCategory == SELL ? sellable().size() : offers().size();
    }

    /**
     * A panel title that fits its frame ([stated] text never wider than its frame): a long name loses its last word.
     */
    private static String panelName(String name) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        var fitted = name;

        while (font.width(fitted) - 1 > 110 && fitted.contains(" ")) {
            fitted = fitted.substring(0, fitted.lastIndexOf(' '));
        }

        return fitted;
    }

    private static FactionHubView shop() {
        var rank = jungleRank();
        var pages = Math.max(1, (shopSize() + 7) / 8);
        shopPage = Math.min(shopPage, pages - 1);
        var items = new java.util.ArrayList<FactionHubView.ShopItem>();
        FactionHubView.Panel panel;
        net.minecraft.world.item.ItemStack preview = null;

        if (shopCategory == SELL) {
            var sellable = sellable();

            for (var i = shopPage * 8; i < Math.min(sellable.size(), shopPage * 8 + 8); i++) {
                var stack = sellable.get(i);
                items.add(
                    new FactionHubView.ShopItem(
                        stack.copyWithCount(1),
                        "x" + stack.getCount(),
                        "+" + com.predator.common.gameplay.clan.HonorShop.sellValue(stack),
                        rank.hostile()
                    )
                );
            }

            var picked = shopSelected >= 0 && shopPage * 8 + shopSelected < sellable.size()
                ? sellable.get(shopPage * 8 + shopSelected)
                : null;
            var today = FactionHubInfo.section(
                "TODAY:",
                number(soldToday) + " / " + number(com.predator.common.gameplay.clan.HonorShop.SELL_DAILY) + " honor"
            );

            if (picked == null) {
                panel = new FactionHubView.Panel(
                    "SELL TROPHIES",
                    List.of(
                        FactionHubInfo.text(
                            "Sell cleaned skulls for honor, up to 1,500 a day across every clan. Each sale gives the clan 15% of it as rep."
                        ),
                        today
                    ),
                    List.of()
                );
            } else {
                var value = com.predator.common.gameplay.clan.HonorShop.sellValue(picked);
                preview = picked.copyWithCount(1);
                panel = new FactionHubView.Panel(
                    panelName(picked.getHoverName().getString().toUpperCase(Locale.ROOT)),
                    List.of(
                        FactionHubInfo.section("PAYS:", number(value) + " honor", Math.round(value * 0.15F) + " reputation"),
                        today
                    ),
                    rank.hostile() ? List.of() : List.of("SELL ONE")
                );
            }
        } else {
            var offers = offers();

            for (var i = shopPage * 8; i < Math.min(offers.size(), shopPage * 8 + 8); i++) {
                var offer = offers.get(i);
                var item = com.predator.common.gameplay.clan.HonorShop.item(offer);
                var wip = item == null;
                var open = com.predator.common.gameplay.clan.HonorShop.unlocked(offer, rank);
                var icon = wip
                    ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARRIER)
                    : new net.minecraft.world.item.ItemStack(item, offer.count());
                var price = wip ? "WIP" : open ? number(com.predator.common.gameplay.clan.HonorShop.price(offer, rank)) : "LOCKED";
                items.add(new FactionHubView.ShopItem(icon, offer.card(), price, wip || !open));
            }

            var picked = shopSelected >= 0 && shopPage * 8 + shopSelected < offers.size() ? offers.get(shopPage * 8 + shopSelected) : null;

            if (picked == null) {
                panel = new FactionHubView.Panel(
                    "HONOR EXCHANGE",
                    List.of(
                        FactionHubInfo.text(
                            rank.hostile()
                                ? "The Jungle Clan will not trade with you."
                                : rank == com.predator.common.gameplay.clan.ClanRank.DISHONORED
                                    ? "The clan does not trade with the dishonored. Reach Marked to buy."
                                    : rank == com.predator.common.gameplay.clan.ClanRank.PREY
                                        ? "The clan does not trade with prey. Reach Marked to buy."
                                        : "Pick an item. Each rank above the one that unlocks it takes 5% off, up to 25%."
                        ),
                        FactionHubInfo.section("YOUR RANK:", rank.displayName())
                    ),
                    List.of()
                );
            } else {
                var item = com.predator.common.gameplay.clan.HonorShop.item(picked);
                var open = com.predator.common.gameplay.clan.HonorShop.unlocked(picked, rank);
                var off = com.predator.common.gameplay.clan.HonorShop.discount(picked, rank);
                var cost = number(com.predator.common.gameplay.clan.HonorShop.price(picked, rank)) + " Honor"
                    + (picked.count() > 1 ? " for " + picked.count() : "");
                preview = item == null
                    ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARRIER)
                    : new net.minecraft.world.item.ItemStack(item);
                var info = new java.util.ArrayList<FactionHubInfo>();
                info.add(
                    item == null
                        ? FactionHubInfo.section("COST:", "Work in progress")
                        : open
                            ? (off > 0 ? FactionHubInfo.section("COST:", cost, off + "% off") : FactionHubInfo.section("COST:", cost))
                            : FactionHubInfo.section("COST:", "Needs " + picked.rank().displayName())
                );
                info.add(FactionHubInfo.text(picked.description()));
                info.add(FactionHubInfo.section("SOLD AT:", picked.rank().displayName()));
                panel = new FactionHubView.Panel(picked.name(), info, item != null && open ? List.of("PURCHASE") : List.of());
            }
        }

        return new FactionHubView.Shop(
            "HONOR EXCHANGE",
            "HONOR " + number(honor),
            SHOP_CATEGORIES,
            shopCategory,
            items,
            shopPage,
            pages,
            shopSelected,
            panel,
            preview,
            SHOP_HANDLER
        );
    }

    // ------------------------------------------------------------------------------------------- issue challenge

    private static final List<String> CHALLENGE_CATEGORIES = List.of("HUNTER TIERS", "CHAMPIONS");

    /** Card names: the full rank names, on the wider three-column cards (CLAN LEADER wraps to two lines). */
    private static final List<String> CHALLENGE_CARDS = List.of("YOUNGBLOOD", "BLOODED", "ELITE", "ELDER", "CLAN LEADER", "WOLF");

    private static final List<String> CHALLENGE_NAMES = List.of("YOUNGBLOOD", "BLOODED", "ELITE", "ELDER", "CLAN LEADER", "WOLF");

    private static final List<String> CHALLENGE_EGGS = List.of(
        "yautja_youngblood_spawn_egg",
        "yautja_jungle_spawn_egg",
        "yautja_elite_spawn_egg",
        "yautja_elder_spawn_egg",
        "yautja_clan_leader_spawn_egg",
        "yautja_wolf_spawn_egg"
    );

    /** The challenges on the open category, as indexes into HuntChallenges.CHOICES. */
    private static List<Integer> challengeChoices() {
        var out = new java.util.ArrayList<Integer>();

        for (var i = 0; i < com.predator.common.gameplay.hunt.HuntChallenges.CHOICES.size(); i++) {
            if (com.predator.common.gameplay.hunt.HuntChallenges.isChampion(i) == (challengeCategory == 1)) {
                out.add(i);
            }
        }

        return out;
    }

    /** {@return why this challenge cannot be issued now, or null if it can} */
    private static @org.jetbrains.annotations.Nullable String challengeBlock(int choice) {
        var rank = jungleRank();
        var champion = com.predator.common.gameplay.hunt.HuntChallenges.isChampion(choice);
        var wait = champion ? championWait : tierWait;

        if (huntBusy) {
            return "Hunt under way";
        }

        if (!com.predator.common.gameplay.hunt.HuntChallenges.rankAllows(rank, choice)) {
            return rank.hostile() ? "Clan refuses you" : "Rank too low";
        }

        if (wait > 0) {
            return "Wait " + wait + (wait == 1 ? " more day" : " more days");
        }

        if (honor < com.predator.common.gameplay.hunt.HuntChallenges.cost(choice)) {
            return "Not enough honor";
        }

        return null;
    }

    private static final FactionHubView.ShopHandler CHALLENGE_HANDLER = new FactionHubView.ShopHandler() {

        @Override
        public void category(int index) {
            challengeCategory = index;
            challengeSelected = -1;
        }

        @Override
        public void select(int index) {
            challengeSelected = challengeSelected == index ? -1 : index;
        }

        @Override
        public void page(int delta) {}

        @Override
        public void action(int index) {
            var choices = challengeChoices();
            var choice = challengeSelected >= 0 && challengeSelected < choices.size() ? choices.get(challengeSelected) : -1;
            var canIssue = choice >= 0 && challengeBlock(choice) == null;

            // The buttons are [ISSUE CHALLENGE, BACK] when it can be issued, else [BACK].
            if (canIssue && index == 0) {
                com.predator.Predator.MOD.networking()
                    .sendToServer(
                        new com.predator.common.network.packet.C2SHuntChoicePayload(
                            com.predator.common.network.packet.C2SHuntChoicePayload.CHALLENGE,
                            choice
                        )
                    );
            } else {
                choosing = false;
            }
        }
    };

    private static FactionHubView challengePicker() {
        var rank = jungleRank();
        var choices = challengeChoices();
        var items = new java.util.ArrayList<FactionHubView.ShopItem>();

        for (var choice : choices) {
            var egg = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("avp_predator", CHALLENGE_EGGS.get(choice))
            );
            var block = challengeBlock(choice);
            var price = !com.predator.common.gameplay.hunt.HuntChallenges.rankAllows(rank, choice)
                ? "LOCKED"
                : block != null && block.startsWith("Wait")
                    ? "WAIT"
                    : number(com.predator.common.gameplay.hunt.HuntChallenges.cost(choice));
            items.add(
                new FactionHubView.ShopItem(new net.minecraft.world.item.ItemStack(egg), CHALLENGE_CARDS.get(choice), price, block != null)
            );
        }

        FactionHubView.Panel panel;
        net.minecraft.world.item.ItemStack preview = null;
        var picked = challengeSelected >= 0 && challengeSelected < choices.size() ? choices.get(challengeSelected) : -1;

        if (picked < 0) {
            panel = new FactionHubView.Panel(
                "ISSUE CHALLENGE",
                List.of(
                    FactionHubInfo.text(
                        "Stake honor and call a hunter of your choice. Win and the stake is paid back with more, plus the kill's honor. Lose and the stake is gone."
                    ),
                    FactionHubInfo.section("WAITS:", "Tiers: 3 days", "Champions: 8 days")
                ),
                List.of("BACK")
            );
        } else {
            var champion = com.predator.common.gameplay.hunt.HuntChallenges.isChampion(picked);
            var block = challengeBlock(picked);
            var rung = com.predator.common.gameplay.hunt.HunterLadder.rungOf(
                com.predator.common.gameplay.hunt.HuntChallenges.CHOICES.get(picked).tier()
            );
            preview = items.get(challengeSelected).icon();
            var info = new java.util.ArrayList<FactionHubInfo>();
            info.add(FactionHubInfo.section("STAKE:", number(com.predator.common.gameplay.hunt.HuntChallenges.cost(picked)) + " honor"));
            info.add(
                FactionHubInfo.section(
                    "A WIN PAYS:",
                    number(com.predator.common.gameplay.hunt.HuntChallenges.payout(picked)) + " honor",
                    "+ the kill honor",
                    (champion ? "1,000" : number(new int[] { 150, 250, 400, 600, 800 }[rung])) + " reputation"
                )
            );

            info.add(FactionHubInfo.section("STATUS:", block == null ? "Ready" : block));
            panel = new FactionHubView.Panel(
                CHALLENGE_NAMES.get(picked),
                info,
                block == null ? List.of("ISSUE CHALLENGE", "BACK") : List.of("BACK")
            );
        }

        return new FactionHubView.Shop(
            "ISSUE CHALLENGE",
            "HONOR " + number(honor),
            CHALLENGE_CATEGORIES,
            challengeCategory,
            items,
            0,
            1,
            challengeSelected,
            panel,
            preview,
            CHALLENGE_HANDLER,
            3
        );
    }

    private static FactionHubView clanOverview() {
        var honorNow = honor;
        var won = huntsWon;
        var enoughHonor = challengesUnlocked || honorNow >= CHOOSE_HUNTS_HONOR;
        var enoughWins = challengesUnlocked || won >= CHOOSE_HUNTS_WINS;
        var rank = jungleRank();
        var called = challenge.isEmpty() ? null : com.predator.common.gameplay.entity.living.yautja.YautjaClass.byName(challenge);
        var state = called != null ? "CHALLENGE" : autoHunt ? "AUTOMATIC" : "CHALLENGES";
        var text = called != null
            ? com.predator.common.gameplay.hunt.HuntChallenges.name(called) + " is coming for you. Win and your stake is paid back."
            : rank.hostile()
                ? "The Jungle Clan sends a death squad on the full moon."
                : autoHunt ? "A hunter comes for you every full moon." : "No hunter comes on the full moon. Issue a challenge to call one.";
        var buttons = new java.util.ArrayList<String>();
        java.util.function.IntConsumer onButton = null;

        // [stated] the full-moon hunts are a toggle once unlocked, and can always be turned back on.
        if (challengesUnlocked || !autoHunt) {
            buttons.add(autoHunt ? "STOP MOON HUNTS" : "START MOON HUNTS");

            if (challengesUnlocked) {
                buttons.add("ISSUE CHALLENGE");
            }

            onButton = index -> {
                if (index == 0) {
                    com.predator.Predator.MOD.networking()
                        .sendToServer(
                            new com.predator.common.network.packet.C2SHuntChoicePayload(
                                com.predator.common.network.packet.C2SHuntChoicePayload.TOGGLE_AUTO,
                                0
                            )
                        );
                } else {
                    choosing = true;
                    challengeSelected = -1;
                }
            };
        } else {
            buttons.add("LOCKED");
        }

        return new FactionHubView.Overview(
            "CLAN OVERVIEW",
            "CLAN RANK",
            rank.label(),
            com.predator.common.gameplay.clan.ClanRank.values().length,
            rank.ordinal() + 1,
            List.of(new FactionHubView.Stat("HONOR", number(honorNow)), new FactionHubView.Stat("HUNTS WON", number(won))),
            "",
            new FactionHubView.Hunt(
                "THE HUNT",
                state,
                text,
                "TO CHOOSE YOUR OWN HUNTS:",
                List.of(
                    new FactionHubView.Need(enoughHonor, "2,500 HONOR", challengesUnlocked ? "DONE" : number(honorNow)),
                    new FactionHubView.Need(
                        enoughWins,
                        "5 HUNTS WON",
                        challengesUnlocked ? "DONE" : Math.min(won, CHOOSE_HUNTS_WINS) + " OF 5"
                    )
                ),
                buttons,
                onButton
            )
        );
    }
}
