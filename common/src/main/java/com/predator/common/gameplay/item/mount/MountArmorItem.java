package com.predator.common.gameplay.item.mount;

import com.predator.PredatorResources;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Nov 8 - one of the Armorer Table's mount armours ({@link MountArmor}).
 * <p>
 * ⚠ Its own textures. Vanilla names a body armour's texture from its MATERIAL, and for dogs uses one fixed path per
 * namespace ({@code textures/entity/wolf/wolf_armor}), so every dog armour in this mod would otherwise share a single
 * texture. Both {@code getTexture} and {@code getOverlayTexture} are what vanilla's wolf and horse armour layers draw
 * (checked in their bytecode), so overriding them is enough.
 */
public class MountArmorItem extends AnimalArmorItem {

    /** avp_alien's acid and acid spit (optional entries, so the tag loads without avp_alien). */
    public static final TagKey<DamageType> ACID = TagKey.create(Registries.DAMAGE_TYPE, PredatorResources.location("acid"));

    private final MountArmor kind;

    private final ResourceLocation texture;

    private final ResourceLocation overlay;

    public MountArmorItem(MountArmor kind) {
        super(kind.material(), kind.body(), !kind.isHorse(), properties(kind));
        this.kind = kind;
        var base = "textures/entity/mount_armor/" + (kind.isHorse() ? "horse_" : "dog_") + kind.metal();
        this.texture = PredatorResources.location(base + ".png");
        this.overlay = PredatorResources.location(base + "_overlay.png");
    }

    private static Properties properties(MountArmor kind) {
        var properties = new Properties().stacksTo(1);

        if (kind.durability() > 0) {
            properties = properties.durability(kind.durability());
        }

        return kind.veritanium() || kind.metal().equals("netherite") ? properties.fireResistant() : properties;
    }

    public MountArmor kind() {
        return kind;
    }

    @Override
    public @NotNull ResourceLocation getTexture() {
        return texture;
    }

    @Override
    public @NotNull ResourceLocation getOverlayTexture() {
        return overlay;
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> lines,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, lines, flag);

        if (kind.veritanium()) {
            lines.add(Component.translatable("item.avp_predator.mount_armor.acid_proof").withStyle(ChatFormatting.DARK_GREEN));
        }
    }

    /** {@return true if {@code entity} wears veritanium mount armour and {@code source} is xenomorph acid} */
    public static boolean isAcidProof(LivingEntity entity, DamageSource source) {
        if (!source.is(ACID)) {
            return false;
        }

        var worn = entity.getItemBySlot(EquipmentSlot.BODY);
        return worn.getItem() instanceof MountArmorItem armor && armor.kind.veritanium();
    }

    /** {@return the item for {@code kind}} */
    public static ItemStack stack(MountArmor kind) {
        return new ItemStack(PredatorItems.MOUNT_ARMOR.get(kind).get());
    }
}
