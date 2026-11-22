package com.predator.common.gameplay.dye;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.TreeMap;

/** Loads {@code data/<namespace>/avp_predator/dyeables/*.json} into {@link Dyeables}. */
public class DyeablesReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY_NAME = "avp_predator/dyeables";

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public DyeablesReloadListener() {
        super(GSON, DIRECTORY_NAME);
    }

    @Override
    protected void apply(
        @NotNull Map<ResourceLocation, JsonElement> files,
        @NotNull ResourceManager resourceManager,
        @NotNull ProfilerFiller profiler
    ) {
        // Name order, so which file wins a shared block never depends on hash order.
        Dyeables.install(new TreeMap<>(files));
    }
}
