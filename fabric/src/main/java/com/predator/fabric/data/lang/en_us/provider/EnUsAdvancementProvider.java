package com.predator.fabric.data.lang.en_us.provider;

import com.blib.api.common.advancement.v1.BLibAdvancement;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.function.Consumer;

public class EnUsAdvancementProvider {

    /**
     * The yautja honor tab. The advancement JSONs are hand-written under resources/data, so only their titles and
     * descriptions come from here.
     */
    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        builder.add("advancements.avp_predator.hunt.root.title", "Yautja Honor");
        builder.add("advancements.avp_predator.hunt.root.description", "Prove yourself worthy prey");
        builder.add("advancements.avp_predator.hunt.blooded.title", "Blooded");
        builder.add("advancements.avp_predator.hunt.blooded.description", "Kill a yautja");
        builder.add("advancements.avp_predator.hunt.kill_elder_guardian.title", "Lord of the Deep");
        builder.add("advancements.avp_predator.hunt.kill_elder_guardian.description", "Kill an Elder Guardian");
        builder.add("advancements.avp_predator.hunt.kill_wither.title", "Withered");
        builder.add("advancements.avp_predator.hunt.kill_wither.description", "Kill the Wither");
        builder.add("advancements.avp_predator.hunt.kill_warden.title", "Silence in the Deep");
        builder.add("advancements.avp_predator.hunt.kill_warden.description", "Kill the Warden");
        builder.add("advancements.avp_predator.hunt.live_fire.title", "Live Fire");
        builder.add("advancements.avp_predator.hunt.live_fire.description", "Hit a hostile with a gun");
        builder.add("advancements.avp_predator.hunt.hunts_desire.title", "Hunt's Desire");
        builder.add("advancements.avp_predator.hunt.hunts_desire.description", "Being deemed worthy of being hunted");
        builder.add("advancements.avp_predator.hunt.wy_ape_set.title", "Company Muscle");
        builder.add("advancements.avp_predator.hunt.wy_ape_set.description", "Wear a full set of WY Ape armor");
        builder.add("advancements.avp_predator.hunt.veritanium_set.title", "Wearing the Hunt");
        builder.add("advancements.avp_predator.hunt.veritanium_set.description", "Obtain a full set of veritanium armor");
        builder.add("advancements.avp_predator.hunt.survive_the_hunt.title", "Survivor");
        builder.add("advancements.avp_predator.hunt.survive_the_hunt.description", "Live through all three nights of a hunt");
        builder.add("advancements.avp_predator.hunt.hunters_trophy.title", "Hunter's Trophy");
        builder.add("advancements.avp_predator.hunt.hunters_trophy.description", "Kill a Hunter");
        // The Youngblood Challenge.
        builder.add("advancements.avp_predator.hunt.blood_to_rights.title", "Blood to Rights");
        builder.add("advancements.avp_predator.hunt.blood_to_rights.description", "Beat all three young yautja of a challenge, one on one");
        builder.add("advancements.avp_predator.hunt.threes_a_crowd.title", "Three's a Crowd");
        builder.add("advancements.avp_predator.hunt.threes_a_crowd.description", "Beat the three young yautja of a challenge");
        builder.add("message.avp_predator.youngblood_challenge.issue", "A group of young yautja issue you a challenge");
        builder.add(
            "message.avp_predator.youngblood_challenge.one_on_one",
            "They seem to want a one on one fight, offering you the first strike"
        );
        builder.add("message.avp_predator.youngblood_challenge.coward", "Yautja don't like cowards");
        builder.add("message.avp_predator.youngblood_challenge.won_honorably", "The young yautja have been beaten with honor");
        builder.add("message.avp_predator.youngblood_challenge.voided", "The young yautja fell, but not to you. No honor is earned");
    };

    private static void addAdvancement(
        FabricLanguageProvider.TranslationBuilder builder,
        BLibAdvancement advancementAccess,
        String title,
        String description
    ) {
        builder.add(advancementAccess.titleTranslationKey(), title);
        builder.add(advancementAccess.descriptionTranslationKey(), description);
    }
}
