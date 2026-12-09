package com.predator.common.gameplay.hunt;

import com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;

/**
 * How the Hunter sizes up its prey: armed or not, judged from the hotbar and off hand only (the slots a player can
 * fight from), re-read every second by the director so it cannot be cheesed. Finer matching is the yautja's usual
 * weapon choice (Yautja.matchWeaponTo), and the caster only answers a heavy weapon actually held
 * ({@link PlasmaCaster#isCarryingHeavyWeapon}).
 */
public final class HunterJudgement {

    private HunterJudgement() {}

    /** {@return whether nothing on the player's hotbar or in their off hand is a weapon} */
    public static boolean isUnarmed(Player player) {
        var inventory = player.getInventory();

        for (var slot = 0; slot < 9; slot++) {
            if (isWeapon(inventory.getItem(slot))) {
                return false;
            }
        }

        return !isWeapon(player.getOffhandItem());
    }

    /**
     * A weapon is anything with a positive attack-damage modifier (pickaxes included), a projectile weapon or trident,
     * an item in the caster or hostile-weapon tags, or an avp_human gun matched by registry path (no compile
     * dependency).
     */
    static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        var item = stack.getItem();

        // The weapon tag a wild yautja reads counts too, so a modded weapon with no attack-damage modifier still
        // counts.
        if (
            item instanceof ProjectileWeaponItem || item instanceof TridentItem
                || stack.is(PredatorItemTags.CASTER_WORTHY_WEAPONS) || stack.is(PredatorItemTags.HOSTILE_WEAPONS)
        ) {
            return true;
        }

        var id = BuiltInRegistries.ITEM.getKey(item);

        if ("avp_human".equals(id.getNamespace())) {
            var path = id.getPath();

            if (
                path.contains("rifle") || path.contains("pistol") || path.contains("shotgun") || path.contains("smartgun")
                    || path.contains("painless") || path.contains("launcher") || path.contains("gun") || path.contains("revolver")
                    || path.contains("flamethrower") || path.contains("sniper")
            ) {
                return true;
            }
        }

        var hasDamage = new boolean[1];

        stack.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.amount() > 0.0) {
                hasDamage[0] = true;
            }
        });

        return hasDamage[0];
    }
}
