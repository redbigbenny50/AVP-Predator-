package com.predator.common.gameplay.item.mount;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorArmorMaterials;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorMaterial;

/**
 * Nov 8 - the Armorer Table's seven mount armours. [stated] "lets you use a material to make better dog or horse armor
 * using materials like iron gold diamond and netherite or veritanium shards".
 * <ul>
 * <li>Horses already have leather, iron, gold and diamond in vanilla, so the Armorer adds netherite and
 * veritanium.</li>
 * <li>Dogs only have the armadillo scute armour (64 durability), so the Armorer adds all five.</li>
 * </ul>
 * A dog's armour takes all of the damage until it breaks (vanilla), so for dogs {@link #durability} is what makes one
 * better than another. Veritanium keeps xenomorph acid off the animal entirely ({@link MountArmorItem#isAcidProof}).
 * Netherite adds knockback resistance through its material.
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
