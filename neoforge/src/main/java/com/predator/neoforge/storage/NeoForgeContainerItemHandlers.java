package com.predator.neoforge.storage;

import com.predator.Predator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/**
 * NeoForge item access for every item-holding block entity in this mod, so hoppers and other mods' pipes can reach them
 * (Fabric's transfer API already exposes containers). A sided container keeps its per-face rules, a plain one is
 * offered whole, anything else gets nothing, so new blocks need nothing added here.
 */
public final class NeoForgeContainerItemHandlers {

    private NeoForgeContainerItemHandlers() {}

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void register(RegisterCapabilitiesEvent event) {
        for (var type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            var key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (key == null || !Predator.MOD_ID.equals(key.getNamespace())) {
                continue;
            }
            event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                (BlockEntityType) type,
                (blockEntity, side) -> handlerFor((BlockEntity) blockEntity, (net.minecraft.core.Direction) side)
            );
        }
    }

    private static IItemHandler handlerFor(BlockEntity blockEntity, net.minecraft.core.Direction side) {
        if (blockEntity instanceof WorldlyContainer worldly) {
            // No side (probe and tooltip mods): the whole inventory, as Fabric's API gives. InvWrapper, not a
            // SidedInvWrapper with no side, which would pass a null face to the face rules.
            return side == null ? new InvWrapper(worldly) : new SidedInvWrapper(worldly, side);
        }
        if (blockEntity instanceof Container container) {
            return new InvWrapper(container);
        }
        return null;
    }
}
