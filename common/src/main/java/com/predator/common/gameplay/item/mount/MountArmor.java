package com.predator.common.gameplay.item.mount;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorArmorMaterials;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorMaterial;

/**
 * The Armorer Table's seven mount armours: netherite and veritanium for horses (vanilla has the rest), and iron, gold,
 * diamond, netherite and veritanium for dogs. A dog's armour takes all damage until it breaks, so for dogs
 * {@link #durability} is what makes one better. Veritanium keeps acid off the animal
 * ({@link MountArmorItem#isAcidProof}); netherite adds knockback resistance through its material.
 */
public enum MountArmor {

    NETHERITE_HORSE(
        "netherite_horse_armor", "netherite", AnimalArmorItem.BodyType.EQUESTRIAN, 0, PredatorArmorMaterials.MOUNT_NETHERITE_HORSE
    ),
    VERITANIUM_HORSE(
        "veritanium_horse_armor", "veritanium", AnimalArmorItem.BodyType.EQUESTRIAN, 0, PredatorArmorMaterials.MOUNT_VERITANIUM_HORSE
    ),
    IRON_DOG("iron_dog_armor", "iron", AnimalArmorItem.BodyType.CANINE, 128, PredatorArmorMaterials.MOUNT_IRON_DOG),
    GOLD_DOG("gold_dog_armor", "gold", AnimalArmorItem.BodyType.CANINE, 80, PredatorArmorMaterials.MOUNT_GOLD_DOG),
    DIAMOND_DOG("diamond_dog_armor", "diamond", AnimalArmorItem.BodyType.CANINE, 256, PredatorArmorMaterials.MOUNT_DIAMOND_DOG),
    NETHERITE_DOG("netherite_dog_armor", "netherite", AnimalArmorItem.BodyType.CANINE, 384, PredatorArmorMaterials.MOUNT_NETHERITE_DOG),
    VERITANIUM_DOG("veritanium_dog_armor", "veritanium", AnimalArmorItem.BodyType.CANINE, 448, PredatorArmorMaterials.MOUNT_VERITANIUM_DOG);

    private final String id;

    private final String metal;

    private final AnimalArmorItem.BodyType body;

    private final int durability;

    private final BLibHolder<ArmorMaterial> material;

    MountArmor(String id, String metal, AnimalArmorItem.BodyType body, int durability, BLibHolder<ArmorMaterial> material) {
        this.id = id;
        this.metal = metal;
        this.body = body;
        this.durability = durability;
        this.material = material;
    }

    /** The item id. */
    public String id() {
        return id;
    }

    /** iron, gold, diamond, netherite or veritanium: names the textures. */
    public String metal() {
        return metal;
    }

    public AnimalArmorItem.BodyType body() {
        return body;
    }

    public boolean isHorse() {
        return body == AnimalArmorItem.BodyType.EQUESTRIAN;
    }

    /** Dog armour durability (vanilla scute armour is 64); 0 for horse armour, which, like vanilla's, never wears. */
    public int durability() {
        return durability;
    }

    public BLibHolder<ArmorMaterial> material() {
        return material;
    }

    public boolean veritanium() {
        return "veritanium".equals(metal);
    }

    /** {@return the armour value worn on the animal (the material's body defence)} */
    public int armor() {
        return material.value().getDefense(net.minecraft.world.item.ArmorItem.Type.BODY);
    }
}
