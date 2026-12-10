package com.predator.client.render.net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.VillagerDataHolder;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Answers whether a villager has a visible hat, the way vanilla does. The hat parts exist on every villager; the
 * {@code villager} section of the type and profession textures' {@code .mcmeta} decides whether they have pixels. If
 * neither has a hat the net skips the hat. Results are cached per texture and cleared on world change beside
 * {@link NetTextureScale} (a resource reload in the same world keeps them until then).
 */
public final class VillagerHatMeta {

    private static final Map<ResourceLocation, VillagerMetaDataSection.Hat> CACHE = new ConcurrentHashMap<>();

    private VillagerHatMeta() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether this entity is a villager-type mob wearing a hat that has pixels} Non-villagers: false. */
    public static boolean hasHat(Entity entity) {
        if (!(entity instanceof VillagerDataHolder holder)) {
            return false;
        }

        var data = holder.getVillagerData();
        var folder = entity instanceof ZombieVillager ? "zombie_villager" : "villager";
        var type = hat(folder, "type", BuiltInRegistries.VILLAGER_TYPE.getKey(data.getType()));
        var profession = hat(folder, "profession", BuiltInRegistries.VILLAGER_PROFESSION.getKey(data.getProfession()));

        return type != VillagerMetaDataSection.Hat.NONE || profession != VillagerMetaDataSection.Hat.NONE;
    }

    private static VillagerMetaDataSection.Hat hat(String folder, String kind, ResourceLocation key) {
        var texture = ResourceLocation.fromNamespaceAndPath(
            key.getNamespace(),
            "textures/entity/" + folder + "/" + kind + "/" + key.getPath() + ".png"
        );

        return CACHE.computeIfAbsent(texture, VillagerHatMeta::read);
    }

    private static VillagerMetaDataSection.Hat read(ResourceLocation texture) {
        try {
            return Minecraft.getInstance()
                .getResourceManager()
                .getResource(texture)
                .flatMap(resource -> {
                    try {
                        return resource.metadata().getSection(VillagerMetaDataSection.SERIALIZER);
                    } catch (Exception exception) {
                        return java.util.Optional.empty();
                    }
                })
                .map(VillagerMetaDataSection::getHat)
                .orElse(VillagerMetaDataSection.Hat.NONE);
        } catch (Exception exception) {
            // Swallowed on purpose: a missing or unreadable texture is a cosmetic problem, not a crash.
            return VillagerMetaDataSection.Hat.NONE;
        }
    }

    public static void clear() {
        CACHE.clear();
    }
}
