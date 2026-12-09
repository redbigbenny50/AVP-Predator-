package com.predator.common.registry.tag;

import com.predator.PredatorResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class PredatorItemTags {

    /**
     * Items whose own right click must win over the worn gauntlet. Vanilla falls through to the off hand when the main
     * hand returns PASS (a lead at air does), which fired the gauntlet; anything here blocks the gauntlet while held.
     */
    public static final TagKey<Item> BLOCKS_GAUNTLET_FIRE = create("blocks_gauntlet_fire");

    /**
     * Weapons held in both hands, which raise the third-person arms into a two-handed carry. A tag so the combistick or
     * another mod's polearm can join the pose without code.
     */
    public static final TagKey<Item> TWO_HANDED = create("two_handed");

    /**
     * Helmets a Gigeresque facehugger will not go for: the bio-mask covers the face. See
     * {@code MixinGigEntityUtils_FacehuggerProofMask}. Filled with the yautja masks; packs can add more.
     */
    public static final TagKey<Item> FACEHUGGER_PROOF_HELMETS = create("facehugger_proof_helmets");

    /**
     * Items a yautja can heal itself with. Empty for now; the net's recovery rule already checks this tag, so adding an
     * item here is all it takes.
     */
    public static final TagKey<Item> YAUTJA_HEALING_ITEMS = create("yautja_healing_items");

    /** Never allowed in an arena loadout or reward set: diamonds, emeralds, gold, iron, netherite and kin. */
    public static final TagKey<Item> ARENA_VALUABLES = create("arena_valuables");

    /** Never in an arena loadout or reward set besides blocks and valuables (things that outlive the fight). */
    public static final TagKey<Item> ARENA_REFUSED = create("arena_refused");

    /** Ammunition the arena's infinite ammo keeps topped up besides arrows (packs add other mods' ammo). */
    public static final TagKey<Item> ARENA_AMMO = create("arena_ammo");

    /** Extra items a pack allows as arena round rewards (weapons, ammo, food, potions and healing always are). */
    public static final TagKey<Item> ARENA_REWARDS_ALLOWED = create("arena_rewards_allowed");

    /**
     * Armour a yautja may wear: the only items its armour slots accept in the yautja screen. Each piece must still fit
     * its own slot.
     */
    public static final TagKey<Item> YAUTJA_ARMOR = create("yautja_armor");

    /**
     * What Trophy Hunter goes on: axes and swords. Not in any enchanting-table, loot or trade tag, so the book only
     * comes from the honor shop (and creative).
     */
    public static final TagKey<Item> TROPHY_HUNTER_ENCHANTABLE = create("enchantable/trophy_hunter");

    /** Items a yautja must never be given; its screen's rack and hand refuse them. The hand caster is player-only. */
    public static final TagKey<Item> YAUTJA_FORBIDDEN = create("yautja_forbidden");

    /**
     * The only items a yautja's main hand accepts in its screen: the weapons its loadout holds in hand. Not the plasma
     * shuriken (gauntlet-fired) nor the hand caster (player-only).
     */
    public static final TagKey<Item> YAUTJA_HAND_WEAPONS = create("yautja_hand_weapons");

    /**
     * What a yautja's rack accepts in its screen: every hand weapon, the plasma shuriken and its ammunition. Healing
     * potions can't be told apart by tag, so the rack also accepts whatever {@code Yautja.isHealingItem} recognises.
     */
    public static final TagKey<Item> YAUTJA_RACK_ITEMS = create("yautja_rack_items");

    /**
     * Ranged weapons heavy enough that a yautja answers them with the plasma caster (rapid-fire caseless, drum-fed,
     * rocket launchers, sentry guns). A tag so other mods' weapons can join without code.
     */
    public static final TagKey<Item> CASTER_WORTHY_WEAPONS = create("caster_worthy_weapons");

    /** Killing someone holding one of these earns a yautja's taunting laugh: high-DPS and heavy-hitting weapons. */
    public static final TagKey<Item> TAUNT_WORTHY_WEAPONS = create("taunt_worthy_weapons");

    public static final TagKey<Item> HOSTILE_WEAPONS = create("hostile_weapons");

    /**
     * What the gauntlet accepts in its five ammunition slots: darts, fire pellets, nets, the chain whip, plasma
     * shuriken and hand casters. A tag so a pack can add a round without touching the menu.
     */
    public static final TagKey<Item> GAUNTLET_AMMUNITION = create("gauntlet_ammunition");

    /** Separate tag for the cloak housing: one slot that must never accept ammunition. */
    public static final TagKey<Item> CLOAK_CORES = create("cloak_cores");

    public static final TagKey<Item> JUNGLE_PREDATOR_ARMOR = create("jungle_predator_armor");

    public static final TagKey<Item> PREDATOR_ARMORS = create("predator_armors");

    private static TagKey<Item> create(String name) {
        return TagKey.create(Registries.ITEM, PredatorResources.location(name));
    }
}
