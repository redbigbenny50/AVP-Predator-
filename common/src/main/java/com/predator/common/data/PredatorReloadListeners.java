package com.predator.common.data;

import com.blib.api.common.registry.v1.impl.BLibReloadListenerRegistry;
import com.predator.Predator;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** avp_predator's data-pack listeners: plasma block conversions (as avp_human's nuke does) and dyeables. */
public class PredatorReloadListeners {

    private static final BLibReloadListenerRegistry REGISTRY = Predator.MOD.registries().createReloadListenerRegistry();

    public static final PreparableReloadListener PLASMA_CONVERSIONS_RELOAD_LISTENER = new PlasmaConversionsReloadListener();

    public static void initialize() {
        REGISTRY.register(PlasmaConversionsReloadListener.DIRECTORY_NAME, PLASMA_CONVERSIONS_RELOAD_LISTENER, PackType.SERVER_DATA);
        // Which blocks and items dye buckets, dye liquid and dye cauldrons can recolour.
        REGISTRY.register(
            com.predator.common.gameplay.dye.DyeablesReloadListener.DIRECTORY_NAME,
            new com.predator.common.gameplay.dye.DyeablesReloadListener(),
            PackType.SERVER_DATA
        );
    }
}
