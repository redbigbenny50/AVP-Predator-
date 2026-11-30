package com.predator.fabric.data.lang.en_us.provider;

import com.predator.Predator;
import com.predator.common.registry.init.PredatorEntityTypes;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.world.entity.EntityType;

import java.util.HashSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EnUsEntityProvider {

    private static final HashSet<EntityType<?>> TOUCHED_ENTRIES = new HashSet<>();

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        addEntity(builder, PredatorEntityTypes.PLASMA_BOLT, "Plasma Bolt");
        addEntity(builder, PredatorEntityTypes.SHURIKEN, "Shuriken");
        addEntity(builder, PredatorEntityTypes.WRIGHT_SEAT, "Seat");
        addEntity(builder, PredatorEntityTypes.VERITANIUM_DART, "Veritanium Dart");
        addEntity(builder, PredatorEntityTypes.FIRE_PELLET, "Energy Flechette");
        addEntity(builder, PredatorEntityTypes.YAUTJA_GRENADE, "Yautja Grenade");
        addEntity(builder, PredatorEntityTypes.PLASMA_CLOUD, "Plasma Cloud");
        addEntity(builder, PredatorEntityTypes.PLASMA_BOLT_ARROW, "Plasma Bolt");
        addEntity(builder, PredatorEntityTypes.WHIP_LASH, "Whip Lash");
        addEntity(builder, PredatorEntityTypes.WHIP_HOOK, "Whip Hook");
        addEntity(builder, PredatorEntityTypes.SMART_DISC, "Smart Disc");
        addEntity(builder, PredatorEntityTypes.PLASMA_SHURIKEN, "Plasma Shuriken");
        addEntity(builder, PredatorEntityTypes.VERITANIUM_ARROW, "Veritanium Arrow");
        addEntity(builder, PredatorEntityTypes.NET, "Net");
        addEntity(builder, PredatorEntityTypes.COMBI_STICK, "Combi Stick");
        addEntity(builder, PredatorEntityTypes.WORSHIPPER, "Worshipper");
        addEntity(builder, PredatorEntityTypes.WORSHIPPER_WARRIOR, "Worshipper Warrior");
        // Nov 8 - a worshipper is named for its job.
        for (var job : com.predator.common.gameplay.entity.living.worshipper.WorshipperJob.values()) {
            if (job != com.predator.common.gameplay.entity.living.worshipper.WorshipperJob.NONE) {
                builder.add(
                    "entity.avp_predator.worshipper." + job.id(),
                    job == com.predator.common.gameplay.entity.living.worshipper.WorshipperJob.CHOSEN
                        ? "The Chosen"
                        : Character.toUpperCase(job.id().charAt(0)) + job.id().substring(1)
                );
            }
        }
        addEntity(builder, PredatorEntityTypes.VERITANIUM_SPEAR, "Veritanium Spear");
        addEntity(builder, PredatorEntityTypes.XENO_SPEAR, "Xeno Spear");
        addEntity(builder, PredatorEntityTypes.YAUTJA, "Jungle Yautja");
        // Nov 23 - a yautja is named for its class (Yautja#getTypeName). The Wolf is a Champion, named on its own.
        builder.add("entity.avp_predator.yautja_jungle.unblooded", "Unblooded Yautja");
        builder.add("entity.avp_predator.yautja_jungle.youngblood", "Youngblood Yautja");
        builder.add("entity.avp_predator.yautja_jungle.blooded", "Blooded Yautja");
        builder.add("entity.avp_predator.yautja_jungle.elite", "Elite Yautja");
        builder.add("entity.avp_predator.yautja_jungle.elder", "Elder Yautja");
        builder.add("entity.avp_predator.yautja_jungle.clan_leader", "Yautja Clan Leader");
        builder.add("entity.avp_predator.yautja_jungle.ancient", "Ancient Yautja");
        builder.add("entity.avp_predator.yautja_jungle.wolf", "Wolf");

        var missingEntries = PredatorEntityTypes.TYPE_REGISTRY.computeMissingEntries(TOUCHED_ENTRIES);

        if (!missingEntries.isEmpty()) {
            var unhandledBlocksStrings = String.join("\n", missingEntries.stream().map(EntityType::getDescriptionId).toList());

            Predator.LOGGER.error(
                "Detected {} unhandled entries. Entries:\n{}",
                missingEntries.size(),
                unhandledBlocksStrings
            );

            throw new IllegalStateException(
                "Entity type translation did not complete successfully - there are unhandled entity types that need to be handled."
            );
        }
    };

    private static void addEntity(
        FabricLanguageProvider.TranslationBuilder translationBuilder,
        Supplier<? extends EntityType<?>> entityTypeSupplier,
        String value
    ) {
        addEntity(translationBuilder, entityTypeSupplier.get(), value);
    }

    private static void addEntity(FabricLanguageProvider.TranslationBuilder translationBuilder, EntityType<?> entityType, String value) {
        TOUCHED_ENTRIES.add(entityType);
        translationBuilder.add(entityType, value);
    }
}
