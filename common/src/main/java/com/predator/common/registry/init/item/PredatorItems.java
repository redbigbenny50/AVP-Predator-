package com.predator.common.registry.init.item;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.blib.api.common.registry.v1.impl.BLibAzureLibIdentityRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.item.CloakingDeviceItem;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.MudBucketItem;
import com.predator.common.gameplay.item.ShurikenItem;
import com.predator.common.gameplay.item.SmartDiscItem;
import com.predator.common.gameplay.item.battleaxe.BattleaxeItem;
import com.predator.common.gameplay.item.bow.PlasmaBowItem;
import com.predator.common.gameplay.item.bow.VeritaniumBowItem;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import com.predator.common.gameplay.whip.WhipItem;
import com.predator.common.registry.init.PredatorTiers;
import com.predator.common.registry.key.PredatorJukeboxSongKeys;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiscFragmentItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;

import java.util.function.Supplier;

public class PredatorItems {

    public static final BLibRegistry<Item> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibAzureLibIdentityRegistry IDENTITY_REGISTRY = Predator.MOD.registries().createAzureLibIdentityRegistry();

    public static final BLibHolder<Item> PREDATOR_MUSIC_DISC_1 = create(
        "predator_music_disc_1",
        new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(PredatorJukeboxSongKeys.PREDATOR_MUSIC_1)
    );

    public static final BLibHolder<Item> PREDATOR_MUSIC_DISC_1_FRAGMENT = create(
        "predator_music_disc_1_fragment",
        () -> new DiscFragmentItem(new Item.Properties())
    );

    /** The whip / grapple. Everything it needs lives in {@code common.gameplay.whip}; see WhipTuning. */
    public static final BLibHolder<Item> WHIP = create("whip", WhipItem::new);

    /**
     * The chain whip: the gauntlet's grapple. Loaded like ammunition but never spent.
     * <p>
     * ⚠ A plain Item — it does nothing in the hand. Its behaviour lives in the gauntlet's launcher, because that is
     * what fires it.
     */
    public static final BLibHolder<Item> CHAIN_WHIP = create("chain_whip", () -> new Item(new Item.Properties().stacksTo(1)));

    /** An ordinary bow that hits 1.3x harder. Muscle-powered, so a yautja's THROWN tier multiplier applies. */
    public static final BLibHolder<Item> VERITANIUM_BOW = create("veritanium_bow", VeritaniumBowItem::new);

    /** Draws like a bow, needs no arrows, fires a bursting bolt. Device-powered, so the TECH multiplier applies. */
    public static final BLibHolder<Item> PLASMA_BOW = create("plasma_bow", PlasmaBowItem::new);

    /** A two-handed axe: harder than any vanilla axe, as slow as one, and a ground slam on right click. */
    public static final BLibHolder<Item> BATTLEAXE = create("battleaxe", BattleaxeItem::new);

    public static final BLibHolder<Item> SHURIKEN = create("shuriken", ShurikenItem::new);

    public static final BLibHolder<Item> SMART_DISC = create("smart_disc", SmartDiscItem::new);

    /** [stated] fired from the gauntlet, homes on ONE target, returns — 20% to break into two shards on a hit. */
    public static final BLibHolder<Item> PLASMA_SHURIKEN = create("plasma_shuriken", new Item.Properties().stacksTo(16).fireResistant());

    /** [stated] crafted from a gauntlet (or, later, a hand caster) alone in the grid; the plasma shuriken's core. */
    public static final BLibHolder<Item> PLASMA_CORE = create("plasma_core", new Item.Properties().fireResistant());

    /** [stated] the plasma caster, handheld, for players — hold left click to charge, release to fire. */
    public static final BLibHolder<Item> HAND_CASTER = create(
        "hand_caster",
        () -> new com.predator.common.gameplay.item.HandCasterItem(new Item.Properties())
    );

    /**
     * Nov 24 - the Wolf's Plasma Caster, the first Champion's guaranteed drop: +50% damage to xenomorphs and half the
     * charge time (HandCasterItem#isWolfCaster). ⚠ Its OWN item, not a marked hand caster, so JEI, EMI and REI list it
     * and EMI Loot shows it in the Wolf's drops. It is a HandCasterItem, so every hand caster rule (the gauntlet slot,
     * enchanting, reloading, the renderer) applies to it unchanged.
     */
    public static final BLibHolder<Item> WOLF_HAND_CASTER = create(
        "wolf_hand_caster",
        () -> new com.predator.common.gameplay.item.HandCasterItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC))
    );

    /** [stated] "These arrows bypass armor defense." */
    public static final BLibHolder<Item> VERITANIUM_ARROW = create(
        "veritanium_arrow",
        () -> new com.predator.common.gameplay.item.VeritaniumArrowItem(new Item.Properties())
    );

    /** [stated] more damage than the sword, sets things alight, lights blocks by hitting them. */
    public static final BLibHolder<Item> PLASMA_SWORD = create(
        "plasma_sword",
        () -> new com.predator.common.gameplay.item.PlasmaSwordItem(new Item.Properties())
    );

    public static final BLibHolder<Item> MUD_BUCKET = create("mud_bucket", MudBucketItem::new);

    public static final BLibHolder<Item> CLOAKING_DEVICE = create("cloaking_device", CloakingDeviceItem::new);

    public static final BLibHolder<Item> VERITANIUM_AXE = create(
        "veritanium_axe",
        () -> new AxeItem(
            PredatorTiers.VERITANIUM,
            new Item.Properties().fireResistant().attributes(AxeItem.createAttributes(PredatorTiers.VERITANIUM, 6.0F, -3.1F))
        )
    );

    public static final BLibHolder<Item> VERITANIUM_HOE = create(
        "veritanium_hoe",
        () -> new HoeItem(
            PredatorTiers.VERITANIUM,
            new Item.Properties().fireResistant().attributes(HoeItem.createAttributes(PredatorTiers.VERITANIUM, -2.0F, -1.0F))
        )
    );

    public static final BLibHolder<Item> VERITANIUM_PICKAXE = create(
        "veritanium_pickaxe",
        () -> new PickaxeItem(
            PredatorTiers.VERITANIUM,
            new Item.Properties().fireResistant().attributes(PickaxeItem.createAttributes(PredatorTiers.VERITANIUM, 1.0F, -2.8F))
        )
    );

    public static final BLibHolder<Item> VERITANIUM_SHARD = create("veritanium_shard", new Item.Properties().fireResistant());

    /**
     * [stated] "veritanium scrap its made buy 9 veritanium shards ... also you can use it to craft 9 veritanium shards
     * so its a compression item however its also used to craft veritanium tools." — the pickaxe, shovel and hoe.
     */
    public static final BLibHolder<Item> VERITANIUM_SCRAP = create("veritanium_scrap", new Item.Properties().fireResistant());

    /**
     * Nov 29 - [stated] "sell a veritanium ingot from the clan leader too at the moment its not craftable until we make
     * the lava forge. it has no use at the moment". Nine make a Veritanium Block, and a block gives nine back; the
     * ingot itself has no recipe and cannot be broken down ([stated] so the shop price holds).
     */
    public static final BLibHolder<Item> VERITANIUM_INGOT = create("veritanium_ingot", new Item.Properties().fireResistant());

    /** Nov 29 - binds a creature; shop only ([stated] "shackles are uncraftable"). See Shackles. */
    public static final BLibHolder<Item> VERITANIUM_SHACKLES = create(
        "veritanium_shackles",
        () -> new com.predator.common.gameplay.item.VeritaniumShacklesItem(new Item.Properties().stacksTo(16).fireResistant())
    );

    /**
     * Nov 30 - "Among the Hunters", Dr. Asha Revna's field notes on the yautja. Every player is given one
     * (HuntersJournal); one mud block and a book make another; rarely found in village chests.
     */
    public static final BLibHolder<com.predator.common.gameplay.item.HuntersJournalItem> HUNTERS_JOURNAL = create(
        "hunters_journal",
        () -> new com.predator.common.gameplay.item.HuntersJournalItem(new Item.Properties().stacksTo(1))
    );

    /** Gauntlet ammunition. ⚠ Stacks to 16 like the shuriken — a hunter carries a few, not a bandolier. */
    public static final BLibHolder<Item> NET = create("net", new Item.Properties().stacksTo(16).fireResistant());

    /** The collapsible spear. ⚠ Single stack with durability — it is a weapon, not ammunition. */
    public static final BLibHolder<CombiStickItem> COMBI_STICK = create("combi_stick", CombiStickItem::new);

    /**
     * Nov 8 - the worshipper warriors' spears (warrior drops only, no recipe): the jagged veritanium scrap on a jungle
     * plank pole (9), and the xenomorph-tail spear (10). Combi-stick mechanics, faster, less damage.
     */
    public static final BLibHolder<com.predator.common.gameplay.item.combistick.SpearItem> VERITANIUM_SPEAR = create(
        "veritanium_spear",
        () -> new com.predator.common.gameplay.item.combistick.SpearItem(
            com.predator.common.gameplay.item.combistick.SpearItem.Kind.VERITANIUM
        )
    );

    public static final BLibHolder<com.predator.common.gameplay.item.combistick.SpearItem> XENO_SPEAR = create(
        "xeno_spear",
        () -> new com.predator.common.gameplay.item.combistick.SpearItem(com.predator.common.gameplay.item.combistick.SpearItem.Kind.XENO)
    );

    /**
     * Nov 8 - the worshipper warriors' shields (warrior drops only): the narrow oval of stretched leather (vanilla
     * shield durability), and the war-painted drone head (avp_predator's own copy - needs nothing from avp_alien).
     */
    public static final BLibHolder<com.predator.common.gameplay.item.worshipper.WorshipperShieldItem> WORSHIPPER_SHIELD = create(
        "worshipper_shield",
        () -> new com.predator.common.gameplay.item.worshipper.WorshipperShieldItem(new Item.Properties().durability(336))
    );

    public static final BLibHolder<com.predator.common.gameplay.item.worshipper.WorshipperShieldItem> WAR_PAINTED_DRONE_SHIELD = create(
        "war_painted_drone_shield",
        () -> new com.predator.common.gameplay.item.worshipper.WorshipperShieldItem(new Item.Properties().durability(400))
    );

    /** The player's wrist gauntlet — five ammunition slots and a cloak housing, opened by right-clicking. */
    public static final BLibHolder<GauntletItem> GAUNTLET = create("gauntlet", GauntletItem::new);

    /**
     * Ammunition for the wrist bracer.
     * <p>
     * A plain item on purpose — it is fired from the gauntlet, not thrown by hand, so it needs no use behaviour of its
     * own. The gauntlet is what will consume it.
     */
    public static final BLibHolder<Item> VERITANIUM_DART = create("veritanium_dart", new Item.Properties().fireResistant());

    /** Gauntlet incendiary round — see {@code FirePelletProjectile}. */
    public static final BLibHolder<Item> FIRE_PELLET = create("fire_pellet", new Item.Properties().fireResistant());

    public static final BLibHolder<Item> VERITANIUM_SHOVEL = create(
        "veritanium_shovel",
        () -> new ShovelItem(
            PredatorTiers.VERITANIUM,
            new Item.Properties().fireResistant().attributes(ShovelItem.createAttributes(PredatorTiers.VERITANIUM, 1.5F, -3.0F))
        )
    );

    public static final BLibHolder<SwordItem> VERITANIUM_SWORD = PredatorItems.create(
        "veritanium_sword",
        () -> new SwordItem(
            PredatorTiers.VERITANIUM,
            new Item.Properties().fireResistant().attributes(SwordItem.createAttributes(PredatorTiers.VERITANIUM, 3, -2.4F))
        )
    );

    // ---------------------------------------------------------------- yautja grenades (his Oct 3 spec)

    public static final BLibHolder<Item> PRED_GRENADE_EXPLOSIVE = grenade(
        "pred_grenade_explosive",
        com.predator.common.gameplay.item.grenade.GrenadeKind.EXPLOSIVE
    );

    public static final BLibHolder<Item> PRED_GRENADE_FIRE = grenade(
        "pred_grenade_fire",
        com.predator.common.gameplay.item.grenade.GrenadeKind.FIRE
    );

    public static final BLibHolder<Item> PRED_GRENADE_STICKY = grenade(
        "pred_grenade_sticky",
        com.predator.common.gameplay.item.grenade.GrenadeKind.STICKY
    );

    public static final BLibHolder<Item> PRED_GRENADE_FREEZE = grenade(
        "pred_grenade_freeze",
        com.predator.common.gameplay.item.grenade.GrenadeKind.FREEZE
    );

    public static final BLibHolder<Item> PRED_GRENADE_IRRADIATED = grenade(
        "pred_grenade_irradiated",
        com.predator.common.gameplay.item.grenade.GrenadeKind.IRRADIATED
    );

    private static BLibHolder<Item> grenade(String name, com.predator.common.gameplay.item.grenade.GrenadeKind kind) {
        return create(
            name,
            () -> new com.predator.common.gameplay.item.grenade.YautjaGrenadeItem(kind, new Item.Properties().stacksTo(16))
        );
    }

    /** [stated] yautja blood "can be bottled" — an empty glass bottle used on the blood trail. */
    public static final BLibHolder<Item> YAUTJA_BLOOD_BOTTLE = create(
        "yautja_blood_bottle",
        new Item.Properties().stacksTo(16).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)
    );

    /** Nov 8 - a fallen pet's spirit (the Shaman's Spirit Totem calls it back). */
    public static final BLibHolder<com.predator.common.gameplay.workstation.spirit.PetTotemItem> PET_TOTEM = create(
        "pet_totem",
        () -> new com.predator.common.gameplay.workstation.spirit.PetTotemItem(new Item.Properties().stacksTo(1).fireResistant())
    );

    /** Nov 8 - a Tracker bounty. */
    public static final BLibHolder<com.predator.common.gameplay.workstation.bounty.BountyMapItem> BOUNTY_MAP = create(
        "bounty_map",
        () -> new com.predator.common.gameplay.workstation.bounty.BountyMapItem(new Item.Properties().stacksTo(1))
    );

    /** Nov 8 - the Armorer Table's mount armour, one per {@link com.predator.common.gameplay.item.mount.MountArmor}. */
    public static final java.util.Map<com.predator.common.gameplay.item.mount.MountArmor, BLibHolder<com.predator.common.gameplay.item.mount.MountArmorItem>> MOUNT_ARMOR =
        mountArmor();

    private static java.util.Map<com.predator.common.gameplay.item.mount.MountArmor, BLibHolder<com.predator.common.gameplay.item.mount.MountArmorItem>> mountArmor() {
        var map =
            new java.util.EnumMap<com.predator.common.gameplay.item.mount.MountArmor, BLibHolder<com.predator.common.gameplay.item.mount.MountArmorItem>>(
                com.predator.common.gameplay.item.mount.MountArmor.class
            );

        for (var kind : com.predator.common.gameplay.item.mount.MountArmor.values()) {
            map.put(kind, create(kind.id(), () -> new com.predator.common.gameplay.item.mount.MountArmorItem(kind)));
        }

        return java.util.Collections.unmodifiableMap(map);
    }

    private static BLibHolder<Item> create(String name, Item.Properties properties) {
        return create(name, () -> new Item(properties));
    }

    private static <T extends Item> BLibHolder<T> create(String name, Supplier<T> itemSupplier) {
        return REGISTRY.createHolder(name, itemSupplier);
    }

    public static void initialize() {
        REGISTRY.registerAll();

        // 🚨 Nov 22 BUG FIX - on a DEDICATED SERVER the worn gauntlet drew flat in the middle of the screen with no
        // arm,
        // and floated off the arm in third person. These four were only ever registered from the CLIENT setup
        // (PredatorClient). Since BLib's Oct 29 change it is the SERVER that hands an equipped identity item its
        // animation id (AzItemIdentity.tick, once a tick per living entity), and a dedicated server never runs client
        // setup - so its registry had no predator items, no id was ever given, and no clip could play. Singleplayer
        // hid it: the built-in server shares the client's registry. Registered here, in common setup, the way
        // avp_human registers its guns.
        // ⚠ Any future predator item with its own animator must be added HERE, not in PredatorClient.
        IDENTITY_REGISTRY.register(GAUNTLET);
        IDENTITY_REGISTRY.register(COMBI_STICK);
        IDENTITY_REGISTRY.register(HAND_CASTER);
        IDENTITY_REGISTRY.register(WOLF_HAND_CASTER);
        IDENTITY_REGISTRY.register(BATTLEAXE);
    }
}
