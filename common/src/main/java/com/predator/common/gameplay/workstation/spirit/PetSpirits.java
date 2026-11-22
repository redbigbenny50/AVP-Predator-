package com.predator.common.gameplay.workstation.spirit;

import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.mixin.AbstractHorseAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Nov 8 - spirit binding. [stated] "pets drop a totem which you bring to shaman to resurrection also works for dog tags
 * if humans installed"; [stated] "any dog tag brings back a new marine who serves you".
 * <h2>The totem</h2> When a tamed pet with an owner dies (any {@link OwnableEntity} - wolves, cats, parrots, horses,
 * donkeys, llamas, the marine dog, other mods' tameables), it drops a Pet Totem holding the pet as saved data: name,
 * owner, collar, armour, saddle and chest. ⚠ The pet's gear is cleared in the same moment, BEFORE vanilla drops it
 * ({@code LivingEntity.dropAllDeathLoot}), so nothing exists twice - on the ground and again in the totem.
 * <h2>Calling back</h2> The pet comes back whole and healed, with a fresh entity id (so a copied totem can never clash
 * with a pet already in the world), still owned by whoever owned it.
 */
public final class PetSpirits {

    public static final ResourceLocation DOG_TAG = ResourceLocation.fromNamespaceAndPath("avp_human", "dog_tag");

    public static final ResourceLocation MARINE = ResourceLocation.fromNamespaceAndPath("avp_human", "marine");

    /** Gold ingots to call a pet back, and a marine. */
    public static final int PET_COST = 1;

    public static final int MARINE_COST = 4;

    /** Data a living pet has that a returning one must not keep. */
    private static final String[] TRANSIENT = {
        "Pos",
        "Motion",
        "Rotation",
        "FallDistance",
        "Fire",
        "Air",
        "OnGround",
        "Health",
        "DeathTime",
        "HurtTime",
        "HurtByTimestamp",
        "active_effects",
        "Passengers",
        "leash",
        "AngerTime",
        "AngryAt",
        "Brain",
        "UUID",
        "PortalCooldown",
        "TicksFrozen",
        "HasVisualFire"
    };

    private PetSpirits() {}

    /** {@return whether {@code entity} is someone's tamed pet} */
    public static boolean isPet(LivingEntity entity) {
        if (!(entity instanceof OwnableEntity ownable) || ownable.getOwnerUUID() == null) {
            return false;
        }

        // A PLAYER's pet. avp_human's marine dogs are "owned" by their marine, so a marine's dog leaves no totem.
        if (!ownedByPlayer(entity, ownable.getOwnerUUID())) {
            return false;
        }

        if (entity instanceof AbstractHorse horse) {
            return horse.isTamed();
        }

        return !(entity instanceof TamableAnimal tamable) || tamable.isTame();
    }

    /** Online, or known to the server (it has joined at least once): a player, not a mob that owns the pet. */
    private static boolean ownedByPlayer(LivingEntity entity, UUID owner) {
        var server = entity.getServer();

        if (server == null || server.getPlayerList().getPlayer(owner) != null) {
            return true;
        }

        var cache = server.getProfileCache();
        return cache != null && cache.get(owner).isPresent();
    }

    /** Called as a pet dies, before its drops: drops its totem and clears its gear. */
    public static void onDeath(ServerLevel level, LivingEntity pet) {
        if (!isPet(pet)) {
            return;
        }

        var spirit = new CompoundTag();
        pet.saveWithoutId(spirit);
        spirit.putString("id", EntityType.getKey(pet.getType()).toString());

        for (var key : TRANSIENT) {
            spirit.remove(key);
        }

        // Now the gear lives only in the totem.
        for (var slot : EquipmentSlot.values()) {
            pet.setItemSlot(slot, ItemStack.EMPTY);
        }

        if (pet instanceof AbstractHorse horse) {
            ((AbstractHorseAccessor) horse).avp_predator$inventory().clearContent();
        }

        var totem = new ItemStack(PredatorItems.PET_TOTEM.get());
        totem.set(PredatorDataComponents.PET_SPIRIT.get(), spirit);
        pet.spawnAtLocation(totem);
    }

    /** {@return the spirit on this stack, or null} */
    public static @Nullable CompoundTag spirit(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(PredatorDataComponents.PET_SPIRIT.get());
    }

    public static boolean isDogTag(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(DOG_TAG);
    }

    /** {@return the pet's entity type, if it still exists in this game} */
    public static Optional<EntityType<?>> type(CompoundTag spirit) {
        return EntityType.byString(spirit.getString("id"));
    }

    /** {@return the owner recorded on the spirit, or null} */
    public static @Nullable UUID owner(CompoundTag spirit) {
        return spirit.hasUUID("Owner") ? spirit.getUUID("Owner") : null;
    }

    /** {@return the saved body armour (horse or dog armour), or empty} */
    public static ItemStack armor(CompoundTag spirit, net.minecraft.core.HolderLookup.Provider registries) {
        return spirit.contains("body_armor_item", Tag.TAG_COMPOUND)
            ? ItemStack.parseOptional(registries, spirit.getCompound("body_armor_item"))
            : ItemStack.EMPTY;
    }

    /** Brings the pet back at {@code at}. {@return true if it came back} */
    public static boolean callBack(ServerLevel level, CompoundTag spirit, BlockPos at) {
        var entity = EntityType.create(spirit.copy(), level).orElse(null);

        if (!(entity instanceof LivingEntity living)) {
            return false;
        }

        living.setUUID(UUID.randomUUID());
        living.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        living.setHealth(living.getMaxHealth());
        living.clearFire();
        return level.addFreshEntity(living);
    }

    /**
     * A new USCM marine who serves {@code player}: geared the way avp_human gears a fresh marine, then hired the way a
     * diamond hires one (its own {@code setLeader} and {@code removeSquadLeader}). Reached by name so avp_predator
     * needs nothing from avp_human to compile or run; without avp_human there are no dog tags to put in the slot.
     */
    public static boolean callMarine(ServerLevel level, Player player, BlockPos at) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(MARINE).orElse(null);

        if (type == null || !(type.create(level) instanceof Mob marine)) {
            return false;
        }

        marine.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        marine.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.MOB_SUMMONED, null);

        try {
            marine.getClass().getMethod("setLeader", net.minecraft.world.entity.Entity.class).invoke(marine, player);
            marine.getClass().getMethod("removeSquadLeader").invoke(marine);
        } catch (ReflectiveOperationException exception) {
            // avp_human changed its hiring: the marine still comes, just unhired.
            com.predator.Predator.LOGGER.warn("Spirit Totem: could not hire the marine ({})", exception.toString());
        }

        marine.setPersistenceRequired();
        return level.addFreshEntity(marine);
    }
}
