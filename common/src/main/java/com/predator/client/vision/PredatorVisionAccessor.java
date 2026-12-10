package com.predator.client.vision;

import com.predator.client.compatibility.PredatorClientCompatibility;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Resolves the local player's active vision mode from the predator helmet they wear. Returns
 * {@link PredatorVisionMode#REGULAR} with no helmet, or when Sodium compatibility has visions disabled.
 */
public final class PredatorVisionAccessor {

    private PredatorVisionAccessor() {
        throw new UnsupportedOperationException();
    }

    public static PredatorVisionMode currentVisionMode() {
        if (PredatorClientCompatibility.areVisionsDisabledBySodium()) {
            return PredatorVisionMode.REGULAR;
        }

        var player = Minecraft.getInstance().player;

        if (player == null) {
            return PredatorVisionMode.REGULAR;
        }

        var helmet = player.getItemBySlot(EquipmentSlot.HEAD);

        if (!helmet.is(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get())) {
            return PredatorVisionMode.REGULAR;
        }

        return helmet.getOrDefault(PredatorDataComponents.VISION_MODE.get(), PredatorVisionMode.REGULAR);
    }

    /**
     * @return true if an entity-sorting vision (thermal or EM) is active on the worn predator helmet; night isn't one
     */
    public static boolean isAnyVisionActive() {
        return currentVisionMode().classifiesEntities();
    }

    /** @return true while the worn predator helmet is in night vision */
    public static boolean isNightVisionActive() {
        return currentVisionMode() == PredatorVisionMode.NIGHT;
    }
}
