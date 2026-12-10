package com.predator.fabric.data.lang.en_us.provider;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.function.Consumer;

/**
 * The recipe-viewer (JEI, REI, EMI) text: the tab titles and page lines of HonorViewerPages and WorkstationViewerPages,
 * and the veritanium shard information page. The two note lines on a page must stay short: each is cut to one line of
 * the page's width (160 px).
 */
public final class EnUsViewerProvider {

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        // Honor exchange
        builder.add("viewer.avp_predator.honor_exchange", "Honor Exchange");
        builder.add("viewer.avp_predator.honor_exchange.buy", "Buy for %s honor");
        builder.add("viewer.avp_predator.honor_exchange.rank", "Jungle Clan, %s and up");
        builder.add("viewer.avp_predator.honor_exchange.discount", "5%% off for each rank above this, up to 25%%");
        builder.add("viewer.avp_predator.honor_exchange.where", "Open the faction hub (U) and pick Exchange");
        builder.add("viewer.avp_predator.honor_exchange.sell", "Sells for %s honor each");
        builder.add("viewer.avp_predator.honor_exchange.sell_limit", "%s honor a day; %s%% to rep");

        // Tracker bounties
        builder.add("viewer.avp_predator.bounties", "Tracker Bounties");
        builder.add("viewer.avp_predator.bounties.kill", "Kill %s");
        builder.add("viewer.avp_predator.bounties.pays", "Tier %s, pays %s honor");
        builder.add("viewer.avp_predator.bounties.tier.1", "Tier 1: Marked and below");
        builder.add("viewer.avp_predator.bounties.tier.2", "Tier 2: Worthy and Honored");
        builder.add("viewer.avp_predator.bounties.tier.3", "Tier 3: Proven and above");
        builder.add("viewer.avp_predator.bounties.reward", "Carry it while you hunt; the last kill pays the honor");

        // Altar offerings
        builder.add("viewer.avp_predator.altar_offerings", "Altar Offerings");
        builder.add("viewer.avp_predator.altar_offerings.skull", "Offer: +%s Jungle Clan rep");
        builder.add("viewer.avp_predator.altar_offerings.skull_limit", "%s a day, taken the next day");
        builder.add("viewer.avp_predator.altar_offerings.arena", "Arena offering: x%s");
        builder.add("viewer.avp_predator.altar_offerings.arena_detail", "Multiplies honor and enemies");

        // Metalsmith sharpening
        builder.add("viewer.avp_predator.sharpening", "Metalsmith Sharpening");
        builder.add("viewer.avp_predator.sharpening.edge", "+%s damage for %s hits");
        builder.add("viewer.avp_predator.sharpening.detail", "Any melee weapon, any mod");
        builder.add("viewer.avp_predator.sharpening.replace", "A new edge replaces the old one");

        // Hunter's feast
        builder.add("viewer.avp_predator.feast", "Hunter's Feast");
        builder.add("viewer.avp_predator.feast.buff", "%s, %s minutes");
        builder.add("viewer.avp_predator.feast.meats", "%s each, up to %s meats");

        // Veritanium shard information page
        builder.add("info.avp_predator.veritanium_shard.title", "Veritanium Shard");
        builder.add("info.avp_predator.veritanium_shard.drops", "Every yautja drops 2 to 3 when it dies, more with Looting.");
        builder.add(
            "info.avp_predator.veritanium_shard.breaks",
            "A shuriken you throw sometimes breaks and leaves one; a plasma shuriken leaves two."
        );
        builder.add(
            "info.avp_predator.veritanium_shard.crafting",
            "Veritanium scrap, tools and weapons break down into shards in a crafting grid."
        );
        builder.add(
            "info.avp_predator.veritanium_shard.trade",
            "Master Metalsmith worshippers sell them for gold, and the Jungle Clan's honor exchange sells them from Marked."
        );
    };

    private EnUsViewerProvider() {}
}
