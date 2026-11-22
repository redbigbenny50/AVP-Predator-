package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.PredatorResources;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class PredatorArmorMaterials {

    public static final BLibRegistry<ArmorMaterial> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.ARMOR_MATERIAL);

    public static final BLibHolder<ArmorMaterial> VERITANIUM = create(
        "veritanium",
        relativeDefense(
            ArmorMaterials.NETHERITE,
            Map.ofEntries(
                Map.entry(ArmorItem.Type.HELMET, 1),
                Map.entry(ArmorItem.Type.CHESTPLATE, 1),
                Map.entry(ArmorItem.Type.LEGGINGS, 1),
                Map.entry(ArmorItem.Type.BOOTS, 1)
            )
        ),
        6,
        () -> PredatorSoundEvents.ITEM_ARMOR_EQUIP_VERITANIUM,
        () -> Ingredient.of(PredatorItems.VERITANIUM_SHARD.get()),
        4,
        0.15F,
        false
    );

    // ---------------------------------------------------------------- Nov 8 - the Armorer Table's mount armour
    // [stated] "better dog or horse armor using materials like iron gold diamond and netherite or veritanium shards".
    // Body-slot defence only; each is its own material because a horse's and a dog's armour differ in protection.
    // [stated] Nov 8 "Veritanium should have more durability than netherite" - the yautja alloy outranks netherite
    // here as in the mod's own armour (one point above netherite): more protection and more durability.
    // ⚠ A dog's armour soaks up ALL damage until it breaks (vanilla Wolf.actuallyHurt), so for dogs the durability on
    // each item (MountArmor) matters far more than these numbers, which only show on the horse.

    public static final BLibHolder<ArmorMaterial> MOUNT_NETHERITE_HORSE = mount(
        "mount_netherite_horse",
        15,
        3.0F,
        0.1F,
        ArmorMaterials.NETHERITE,
        () -> Ingredient.of(net.minecraft.world.item.Items.NETHERITE_INGOT)
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_VERITANIUM_HORSE = mount(
        "mount_veritanium_horse",
        16,
        3.0F,
        0.0F,
        ArmorMaterials.NETHERITE,
        () -> Ingredient.of(PredatorItems.VERITANIUM_SHARD.get())
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_IRON_DOG = mount(
        "mount_iron_dog",
        5,
        0.0F,
        0.0F,
        ArmorMaterials.IRON,
        () -> Ingredient.of(net.minecraft.world.item.Items.IRON_INGOT)
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_GOLD_DOG = mount(
        "mount_gold_dog",
        4,
        0.0F,
        0.0F,
        ArmorMaterials.GOLD,
        () -> Ingredient.of(net.minecraft.world.item.Items.GOLD_INGOT)
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_DIAMOND_DOG = mount(
        "mount_diamond_dog",
        8,
        2.0F,
        0.0F,
        ArmorMaterials.DIAMOND,
        () -> Ingredient.of(net.minecraft.world.item.Items.DIAMOND)
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_NETHERITE_DOG = mount(
        "mount_netherite_dog",
        10,
        3.0F,
        0.1F,
        ArmorMaterials.NETHERITE,
        () -> Ingredient.of(net.minecraft.world.item.Items.NETHERITE_INGOT)
    );

    public static final BLibHolder<ArmorMaterial> MOUNT_VERITANIUM_DOG = mount(
        "mount_veritanium_dog",
        11,
        3.0F,
        0.0F,
        ArmorMaterials.NETHERITE,
        () -> Ingredient.of(PredatorItems.VERITANIUM_SHARD.get())
    );

    private static BLibHolder<ArmorMaterial> mount(
        String path,
        int body,
        float toughness,
        float knockback,
        Holder<ArmorMaterial> sound,
        Supplier<Ingredient> repair
    ) {
        // The equip sound is borrowed from the vanilla material it is made of.
        return create(path, Map.of(ArmorItem.Type.BODY, body), 10, () -> sound.value().equipSound(), repair, toughness, knockback, false);
    }

    public static BLibHolder<ArmorMaterial> create(
        String path,
        Map<ArmorItem.Type, Integer> defensePoints,
        int enchantability,
        Supplier<Holder<SoundEvent>> equipSoundHolderSupplier,
        Supplier<Ingredient> repairIngredientSupplier,
        float toughness,
        float knockbackResistance,
        boolean dyeable
    ) {
        var resourceLocation = PredatorResources.location(path);

        List<ArmorMaterial.Layer> layers = List.of(
            new ArmorMaterial.Layer(resourceLocation, "", dyeable)
        );

        return REGISTRY.createHolder(
            path,
            () -> new ArmorMaterial(
                defensePoints,
                enchantability,
                equipSoundHolderSupplier.get(),
                repairIngredientSupplier,
                layers,
                toughness,
                knockbackResistance
            )
        );
    }

    public static Map<ArmorItem.Type, Integer> relativeDefense(
        Holder<ArmorMaterial> armorMaterialHolder,
        Map<ArmorItem.Type, Integer> additiveDefense
    ) {
        var armorMaterial = armorMaterialHolder.value();

        return Map.ofEntries(
            compute(ArmorItem.Type.HELMET, additiveDefense, armorMaterial),
            compute(ArmorItem.Type.CHESTPLATE, additiveDefense, armorMaterial),
            compute(ArmorItem.Type.LEGGINGS, additiveDefense, armorMaterial),
            compute(ArmorItem.Type.BOOTS, additiveDefense, armorMaterial)
        );
    }

    private static @NotNull Map.Entry<ArmorItem.Type, Integer> compute(
        ArmorItem.Type type,
        Map<ArmorItem.Type, Integer> additiveDefense,
        ArmorMaterial armorMaterial
    ) {
        return Map.entry(type, armorMaterial.getDefense(type) + additiveDefense.getOrDefault(type, 0));
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
