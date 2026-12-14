package com.predator.common.data.fixer.migration.impl;

import com.blib.api.common.data_fix.v1.BLibDataFixerRegistry;
import com.blib.api.common.data_fix.v1.BLibDataMigration;
import com.blib.api.common.mod.v1.model.Version;
import com.predator.PredatorResources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Renames {@code avp_predator:yautja} to {@code avp_predator:yautja_jungle}. Without this, existing yautja would fail
 * to resolve and be dropped, and their spawn eggs would turn to nothing; registering both ids lets the old name resolve
 * and be rewritten on load.
 * <p>
 * Worlds from the old combined AVP mod (0.3.0) also named it {@code avp:yautja}. The 0.3.0 migration maps {@code avp:}
 * ids by today's names, so it only knows {@code avp:yautja_jungle}, and fixes are looked up once, never chained; the
 * old {@code avp:} ids are mapped straight to the new names here too.
 */
public class Predator_0_1_4_To_0_1_5_YautjaJungle implements BLibDataMigration {

    private static final String OLD_ID = "yautja";

    private static final String NEW_ID = "yautja_jungle";

    private static final String OLD_SPAWN_EGG_ID = "yautja_spawn_egg";

    private static final String NEW_SPAWN_EGG_ID = "yautja_jungle_spawn_egg";

    @Override
    public Version fromVersion() {
        return new Version(0, 1, 4);
    }

    @Override
    public Version toVersion() {
        return new Version(0, 1, 5);
    }

    @Override
    public void apply() {
        BLibDataFixerRegistry.register(
            new BLibDataFixerRegistry.Entry.Direct(
                BuiltInRegistries.ENTITY_TYPE,
                PredatorResources.location(OLD_ID),
                PredatorResources.location(NEW_ID)
            )
        );

        BLibDataFixerRegistry.register(
            new BLibDataFixerRegistry.Entry.Direct(
                BuiltInRegistries.ITEM,
                PredatorResources.location(OLD_SPAWN_EGG_ID),
                PredatorResources.location(NEW_SPAWN_EGG_ID)
            )
        );

        BLibDataFixerRegistry.register(
            new BLibDataFixerRegistry.Entry.Direct(
                BuiltInRegistries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath("avp", OLD_ID),
                PredatorResources.location(NEW_ID)
            )
        );

        BLibDataFixerRegistry.register(
            new BLibDataFixerRegistry.Entry.Direct(
                BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("avp", OLD_SPAWN_EGG_ID),
                PredatorResources.location(NEW_SPAWN_EGG_ID)
            )
        );
    }
}
