package com.predator.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerInfo;
import com.predator.Predator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Nov 2 - the avp_predator information pages from the approved recipe-viewer draft
 * (recipe_viewer_info_pages_DRAFT.txt), shown in JEI, REI and EMI through BLib's shared viewer pages. [stated] Oct 24:
 * "whenever we add new blocks items or whatever we build them to be recognized by these mods".
 * <p>
 * Each page names its items by selector, resolved against the item registry when the viewer asks - an exact id,
 * {@code prefix*} / {@code *suffix}, {@code @id} for an item and its W-Y / USCM editions, {@code !id} to leave one out.
 * An item that does not exist is skipped, never an error, and a page that finds none shows nothing.
 * </p>
 */
public final class PredatorInfoPages {

    private static final String NS = Predator.MOD_ID;

    private PredatorInfoPages() {}

    public static void register() {
        page(
            "veritanium_axe_veritanium_bow_veritanium_sword_whip_0",
            new String[] { "battleaxe", "combi_stick", "hand_caster", "plasma_bow", "plasma_sword", "smart_disc" },
            "               veritanium_axe, veritanium_bow, veritanium_sword, whip",
            "Yautja Weapons",
            "Dropped by Jungle Yautja when killed."
        );
        page(
            "jungle_predator_armour_1",
            new String[] { "jungle_predator_helmet", "jungle_predator_chestplate", "jungle_predator_leggings", "jungle_predator_boots" },
            "Jungle Predator Armour",
            "A Hunter yautja drops one random piece of this armour when killed.",
            "- Wearing the helmet puts the mask's HUD round your screen: a compass across the top, a gauge on each side that shows how far up or down you are looking, and a triangle round the crosshair. It shows in every vision mode. F1 hides it; the predMaskHud game rule turns it off for the whole world."
        );
        page(
            "gauntlet_2",
            new String[] { "gauntlet" },
            "Gauntlet",
            "A Hunter yautja leaves its gauntlet set down on the ground when it dies - armed if the self-destruct game rule is on, so check before you pick it up."
        );
        page(
            "yautja_blood_3",
            new String[] { "yautja_blood", "yautja_blood_bottle" },
            "Yautja Blood",
            "Wounded yautja leave a trail of glowing green blood. Use a Glass Bottle on it to collect a bottle."
        );
        page(
            "skinned_corpse_4",
            new String[] { "skinned_corpse" },
            "Skinned Corpse",
            "Left behind by yautja, who skin their kills. Holds the victim's items."
        );
        page(
            "predator_music_disc_fragment_5",
            new String[] { "predator_music_disc_1_fragment" },
            "Predator Music Disc Fragment",
            "Found in ancient city chests (1-3) and dungeon chests (1-2). Collect 9 to craft the music disc."
        );
        page(
            "gauntlet_6",
            new String[] { "gauntlet" },
            "Gauntlet",
            "- Wear it in your OFF-HAND. Right-click fires the selected ammo; shift + right-click switches to the next type that's loaded.",
            "- G opens the gauntlet's inventory: ammo (darts, energy flechettes, nets, shurikens), the chain whip, a hand caster (the shoulder caster), and a cloaking device slot (C to activate).",
            "- Spent darts and nets you pick up refill it automatically.",
            "- Self-destruct: set all four panels to 9 in its screen, then place it on the ground to start a 20-second countdown. Right-click a counting gauntlet to try the disarm code."
        );
        page(
            "energy_flechette_7",
            new String[] { "fire_pellet" },
            "Energy Flechette",
            "Gauntlet ammunition. Load it into the gauntlet and select it with shift + right-click."
        );
        page(
            "veritanium_ingot_block_nov29",
            new String[] { "veritanium_ingot", "veritanium_block" },
            "Veritanium Ingot and Block",
            "- The ingot has no recipe yet and cannot be broken down. Nine ingots make a Veritanium Block, and a block gives nine back.",
            "- The block is acid proof and blast proof. No xenomorph and no yautja can break it. It muffles sound like wool.",
            "- It only drops for a diamond pickaxe or better. A veritanium pickaxe is fast; diamond and netherite are very slow."
        );
        page(
            "cloaking_device_8",
            new String[] { "cloaking_device" },
            "Cloaking Device",
            "- Hold it and left-click to cloak; left-click again to uncloak. It must stay in your inventory - drop or store it and the cloak turns off. Fit it in a worn gauntlet to use it with the cloak key (C).",
            "- Xenomorphs, the warden and sculk sensors still detect you. Water and rain reveal you fully. EM vision sees cloaked players.",
            "- Landing a melee hit reveals you for 2 seconds, then you re-cloak. Taking about 4 hearts of real damage at once overloads it: 60 seconds before it works again.",
            "- Elite yautja have a small chance to drop one. Put it in a crafting grid on its own to break it down into a Plasma Core."
        );
        page(
            "veritanium_whip_9",
            new String[] { "whip" },
            "Veritanium Whip",
            "- Left click cracks the whip (reach 6). Right click fires the grapple (range 32): it pulls mobs to you, or pulls you to the block and up onto it. Mobs too heavy to move pull you to them instead.",
            "- No fall damage while grappling. Takes sword enchantments (Sharpness, Fire Aspect, Looting...)."
        );
        page(
            "shuriken_10",
            new String[] { "shuriken" },
            "Shuriken",
            "Hold use to charge (1 second for full power), release to throw. It lodges in blocks - walk into it to pick it up - and drops when it hits a mob. Sometimes it breaks and leaves a veritanium shard."
        );
        page(
            "smart_disc_11",
            new String[] { "smart_disc" },
            "Smart Disc",
            "Throw it: it homes in, bounces between nearby targets, then comes back to you."
        );
        page(
            "combi_stick_12",
            new String[] { "combi_stick" },
            "Combi Stick",
            "Extends when you equip it. Left click attacks in a swipe, swipe, stab combo (the stab knocks back). Hold right click to throw it like a trident. Takes trident enchantments, including Loyalty."
        );
        page(
            "hand_caster_13",
            new String[] { "hand_caster" },
            "Hand Caster",
            "- Hold left click to charge, release to fire a plasma bolt where you aim. Uses Plasma Cores as ammo: 64 shots, reloading only when empty.",
            "- Shoulder caster: load it into a gauntlet's ammo slots. It sits on your back; select it with shift + right-click and it swings up onto your shoulder.",
            "- Hold right click to charge, release to fire. Without the predator helmet it fires where you look.",
            "- Wearing the predator helmet, it locks onto the nearest threat in front of you (32 blocks) in about a second - three laser dots close in on the target, in every vision mode. Threats are monsters, players and anything that can fight back, like marines or wolves; anything attacking you comes first. Cows, villagers and other harmless mobs are never locked. Middle mouse switches targets. Fired before the lock closes, the bolt goes where you look.",
            "- While you hold a charge yourself, middle mouse locks onto whatever creature you are looking at, harmless or not. Look at a block or the sky instead and the lock drops, so the bolt goes where you look.",
            "- With the mask on, X (rebindable) steps the targeting mode: Auto Fire (locks on, then charges and fires by itself - only at something attacking you), Auto Target (locks on, you right-click to fire) and Off (no lock; it follows your aim and fires where you look).",
            "- Data packs can add mobs to the entity tags avp_predator:shoulder_caster_ignored (never locked unless it attacks you) and avp_predator:shoulder_caster_targets (always counted as a threat).",
            "- Z (rebindable) stands the caster down: it folds away and will not target, aim or fire until you press Z again or reselect it."
        );
        page(
            "plasma_bow_14",
            new String[] { "plasma_bow" },
            "Plasma Bow",
            "Draws like a bow but needs no arrows - unlimited ammo. Fires red bolts that burst against blocks and enemies."
        );
        page(
            "veritanium_bow_15",
            new String[] { "veritanium_bow" },
            "Veritanium Bow",
            "A normal bow that uses arrows, but arrows hit 1.3x harder."
        );
        page(
            "plasma_sword_16",
            new String[] { "plasma_sword" },
            "Plasma Sword",
            "Hits harder than the veritanium sword and sets whatever it hits on fire. Hitting a flammable block lights it."
        );
        page(
            "battleaxe_17",
            new String[] { "battleaxe" },
            "Battleaxe",
            "A two-handed axe: 16 damage, as slow as an axe. Right click slams the ground (long cooldown)."
        );
        page(
            "yautja_grenades_18",
            new String[] { "pred_grenade_*" },
            "Yautja Grenades",
            "Right-click to throw (1-second cooldown). Explosive: TNT-sized blast. Fire and freeze: half the blast, then about 10 seconds of fire or ice; freeze can freeze weakened or passive mobs solid. Irradiated: a bigger blast that leaves a radiation cloud. Sticky: sticks to blocks and mobs."
        );
        page(
            "trip_mine_19",
            new String[] { "trip_mine" },
            "Trip Mine",
            "Place it on any surface. Anything that moves within 3 blocks triggers it; it explodes like TNT 3 seconds later. It never triggers on whoever placed it."
        );
        page(
            "hunters_journal_20",
            new String[] { "hunters_journal" },
            "Hunter's Journal",
            "Dr. Asha Revna's field notes on the yautja: their ranks, the honor code, being hunted, clan standing, the worshippers, capturing a yautja, and the controls. Right-click to read.",
            "Every player is given one the first time they join. Craft another from a mud block and a book, or find one, rarely, in village chests."
        );
        BLibViewers.hide(() -> select(new String[] {}).stream().map(ItemStack::new).toList());
    }

    private static void page(String key, String[] selectors, String title, String... text) {
        var lines = new ArrayList<Component>();
        lines.add(Component.literal(title).withStyle(ChatFormatting.BOLD));
        for (var line : text) {
            lines.add(Component.literal(line));
        }
        BLibViewers.registerInfo(
            new ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(NS, "info/" + key),
                () -> select(selectors).stream().map(ItemStack::new).toList(),
                List.copyOf(lines)
            )
        );
    }

    /** This mod's items matching the selectors, in selector order, each once. */
    static List<Item> select(String[] selectors) {
        var out = new LinkedHashSet<Item>();
        var excluded = new java.util.HashSet<String>();
        for (var s : selectors) {
            if (s.startsWith("!")) {
                excluded.add(s.substring(1));
            }
        }
        for (var s : selectors) {
            if (s.startsWith("!")) {
                continue;
            }
            if (s.startsWith("@")) {
                var id = s.substring(1);
                for (var name : new String[] { id, "wy_" + id, "uscm_" + id }) {
                    add(out, name, excluded);
                }
            } else if (s.startsWith("*") || s.endsWith("*")) {
                var prefix = s.endsWith("*") ? s.substring(0, s.length() - 1) : null;
                var suffix = s.startsWith("*") ? s.substring(1) : null;
                var matched = new ArrayList<String>();
                for (var key : BuiltInRegistries.ITEM.keySet()) {
                    if (!key.getNamespace().equals(NS)) {
                        continue;
                    }
                    var path = key.getPath();
                    if ((prefix == null || path.startsWith(prefix)) && (suffix == null || path.endsWith(suffix))) {
                        matched.add(path);
                    }
                }
                matched.sort(null);
                for (var name : matched) {
                    add(out, name, excluded);
                }
            } else {
                add(out, s, excluded);
            }
        }
        return List.copyOf(out);
    }

    private static void add(LinkedHashSet<Item> out, String name, java.util.Set<String> excluded) {
        if (excluded.contains(name)) {
            return;
        }
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(NS, name)).ifPresent(out::add);
    }
}
