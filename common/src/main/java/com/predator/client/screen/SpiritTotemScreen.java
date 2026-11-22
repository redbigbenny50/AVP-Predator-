package com.predator.client.screen;

import com.predator.common.gameplay.item.mount.MountArmorItem;
import com.predator.common.gameplay.workstation.SpiritTotemMenu;
import com.predator.common.gameplay.workstation.spirit.PetSpirits;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Nov 8 - the Spirit Totem, to the approved mock: SOUL and GIFT on the left, the readout of who comes back (name and
 * kind, armour, collar or saddle, owner), and CALL BACK. With a dog tag: NEW MARINE / SERVES YOU. When the gift is
 * short the last line says what it needs. A long pet name is cut to fit beside its kind (never drawn smaller); every
 * other line fits the readout's 116px.
 */
public class SpiritTotemScreen extends StationScreen<SpiritTotemMenu> {

    private Button call;

    public SpiritTotemScreen(SpiritTotemMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        call = button("CALL BACK", SpiritTotemMenu.BUTTON_CALL, 44, 68, 166, 84);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        call.active = menu.canCall();
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "SOUL", 11, 21, GOLD);
        text(g, "GIFT", 11, 53, GOLD);
        frame(g, 44, 21, 166, 64, MUTED, WELL);

        var soul = menu.soul();
        var gift = menu.getSlot(SpiritTotemMenu.GIFT).getItem();
        var short_ = soul.isEmpty() || !gift.is(Items.GOLD_INGOT) || gift.getCount() < menu.cost();
        var gold = "GIFT: " + menu.cost() + " GOLD";

        if (soul.isEmpty()) {
            text(g, "ADD A SOUL", 47, 24, MUTED);
            return;
        }

        if (menu.marine()) {
            text(g, "NEW MARINE", 47, 24, GOLD);
            text(g, "SERVES YOU", 47, 35, CREAM);
            text(g, short_ ? gold : "USCM", 47, 55, short_ ? WARN : MUTED);
            return;
        }

        var spirit = PetSpirits.spirit(soul);

        if (spirit == null) {
            return;
        }

        var kind = PetSpirits.type(spirit).map(type -> type.getDescription().getString().toUpperCase(Locale.ROOT)).orElse("GONE");
        textRight(g, kind, 163, 24, MUTED);
        var name = name(spirit, kind);
        text(g, font.plainSubstrByWidth(name, Math.max(0, 116 - font.width(kind) - 6)), 47, 24, GOLD);
        text(g, armor(spirit), 47, 35, CREAM);
        text(g, detail(spirit), 47, 45, CREAM);

        if (short_) {
            text(g, gold, 47, 55, WARN);
        } else {
            var owner = PetSpirits.owner(spirit);
            text(
                g,
                owner == null || minecraft == null || minecraft.player == null
                    ? "OWNER: NONE"
                    : owner.equals(minecraft.player.getUUID()) ? "OWNER: YOU" : "OWNER: OTHER",
                47,
                55,
                MUTED
            );
        }
    }

    private String name(CompoundTag spirit, String kind) {
        if (spirit.contains("CustomName", Tag.TAG_STRING) && minecraft != null && minecraft.level != null) {
            var name = Component.Serializer.fromJson(spirit.getString("CustomName"), minecraft.level.registryAccess());

            if (name != null) {
                return name.getString().toUpperCase(Locale.ROOT);
            }
        }

        return kind;
    }

    private String armor(CompoundTag spirit) {
        if (minecraft == null || minecraft.level == null) {
            return "";
        }

        var stack = PetSpirits.armor(spirit, minecraft.level.registryAccess());

        if (stack.isEmpty()) {
            return "NO ARMOR";
        }

        if (stack.getItem() instanceof MountArmorItem mount) {
            return mount.kind().metal().toUpperCase(Locale.ROOT) + " ARMOR";
        }

        if (stack.is(Items.WOLF_ARMOR)) {
            return "SCUTE ARMOR";
        }

        var path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();

        if (path.endsWith("_horse_armor")) {
            return path.substring(0, path.length() - "_horse_armor".length()).replace("golden", "gold").toUpperCase(Locale.ROOT) + " ARMOR";
        }

        return font.plainSubstrByWidth(stack.getHoverName().getString().toUpperCase(Locale.ROOT), 116);
    }

    /** Collar colour for dogs and cats, saddle for horses, nothing for the rest. */
    private static String detail(CompoundTag spirit) {
        if (spirit.contains("CollarColor", Tag.TAG_ANY_NUMERIC)) {
            return DyeColor.byId(spirit.getByte("CollarColor")).getName().replace('_', ' ').toUpperCase(Locale.ROOT) + " COLLAR";
        }

        if (spirit.contains("SaddleItem", Tag.TAG_COMPOUND)) {
            return "SADDLED";
        }

        return spirit.contains("Tame") ? "NO SADDLE" : "";
    }
}
