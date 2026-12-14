package com.predator.fabric.data.tag;

import com.alien.common.registry.tag.AlienItemTags;
import com.blib.api.common.tag.v1.CommonItemTags;
import com.predator.Predator;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorItemTags;
import com.predator.compatibility.avp_alien.AVPAlien;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;

import java.util.concurrent.CompletableFuture;

public class PredatorItemTagProvider extends FabricTagProvider.ItemTagProvider {

    public PredatorItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        addArmors();

        // The predator mask is ignored by Gigeresque facehuggers.
        getOrCreateTagBuilder(PredatorItemTags.FACEHUGGER_PROOF_HELMETS)
            .add(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get());
        // A chiseled bookshelf only takes items in vanilla's bookshelf_books tag.
        getOrCreateTagBuilder(ItemTags.BOOKSHELF_BOOKS).add(PredatorItems.HUNTERS_JOURNAL.get());
        addAutomatedTagItems();
        addCasterWorthyWeapons();
        addTauntWorthyWeapons();

        // Built from strings, not gated on AVPHuman.MOD.isLoaded(): a mod left off the datagen classpath makes such a
        // gate read false and silently drops the tag. addOptionalTag resolves to nothing without avp_human. Includes
        // tridents, maces,
        // vanilla's weapon enchantability tags (so modded weapons count) and the shared "c" weapon tags.
        getOrCreateTagBuilder(PredatorItemTags.HOSTILE_WEAPONS)
            // The enchantability tags are optional entries: datagen refuses a required reference to a tag that only
            // vanilla's data defines. They still pull in every item when the game loads.
            .addTag(ItemTags.AXES)
            .addTag(ItemTags.SWORDS)
            .addOptionalTag(ItemTags.WEAPON_ENCHANTABLE)
            .addOptionalTag(ItemTags.SHARP_WEAPON_ENCHANTABLE)
            .addOptionalTag(ItemTags.TRIDENT_ENCHANTABLE)
            .addOptionalTag(ItemTags.MACE_ENCHANTABLE)
            .addOptionalTag(ItemTags.BOW_ENCHANTABLE)
            .addOptionalTag(ItemTags.CROSSBOW_ENCHANTABLE)
            .add(
                Items.BOW,
                Items.CROSSBOW,
                Items.TRIDENT,
                Items.MACE
            )
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/melee_weapon"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/ranged_weapon"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/spear"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/mace"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/bow"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "tools/crossbow"))
            .addOptionalTag(siblingId("avp_human", "guns"));

        // What the gauntlet's slots accept (GauntletMenu reads only this tag). Everything the gauntlet can cycle to
        // must be here, including the chain whip and casters, or it can be selected but never loaded.
        getOrCreateTagBuilder(PredatorItemTags.GAUNTLET_AMMUNITION)
            .add(PredatorItems.VERITANIUM_DART.get())
            .add(PredatorItems.FIRE_PELLET.get())
            .add(PredatorItems.NET.get())
            .add(PredatorItems.CHAIN_WHIP.get())
            // In the tag or it cycles in the gauntlet but cannot be placed in its slot.
            .add(PredatorItems.PLASMA_SHURIKEN.get())
            // The hand caster goes into a gauntlet ammo slot as the shoulder caster.
            .add(PredatorItems.HAND_CASTER.get())
            // The Wolf's caster is a hand caster in every tag.
            .add(PredatorItems.WOLF_HAND_CASTER.get());

        // The only items the yautja screen's main hand accepts: its loadout's hand weapons, without the plasma
        // shuriken (gauntlet-fired) or the hand caster (player-only).
        getOrCreateTagBuilder(PredatorItemTags.YAUTJA_HAND_WEAPONS)
            .add(PredatorItems.VERITANIUM_SWORD.get())
            .add(PredatorItems.VERITANIUM_AXE.get())
            .add(PredatorItems.BATTLEAXE.get())
            .add(PredatorItems.COMBI_STICK.get())
            .add(PredatorItems.PLASMA_SWORD.get())
            .add(PredatorItems.VERITANIUM_BOW.get())
            .add(PredatorItems.PLASMA_BOW.get())
            .add(PredatorItems.SHURIKEN.get())
            .add(PredatorItems.SMART_DISC.get());

        // The yautja rack's whitelist: every hand weapon (by tag), the plasma shuriken and its ammunition. Healing
        // items are accepted through Yautja.isHealingItem, since potions cannot be told apart by a tag.
        getOrCreateTagBuilder(PredatorItemTags.YAUTJA_RACK_ITEMS)
            .addTag(PredatorItemTags.YAUTJA_HAND_WEAPONS)
            .add(PredatorItems.PLASMA_SHURIKEN.get())
            .add(Items.ARROW)
            .add(PredatorItems.VERITANIUM_ARROW.get())
            .add(PredatorItems.VERITANIUM_DART.get())
            .add(PredatorItems.NET.get())
            .add(PredatorItems.FIRE_PELLET.get())
            .add(com.predator.common.registry.init.PredatorBlocks.TRIP_MINE_BLOCK.get().asItem())
            .add(PredatorItems.CHAIN_WHIP.get());

        // What the yautja's screen refuses: player-only weapons.
        getOrCreateTagBuilder(PredatorItemTags.YAUTJA_FORBIDDEN)
            .add(PredatorItems.HAND_CASTER.get())
            // The Wolf's caster is a hand caster in every tag.
            .add(PredatorItems.WOLF_HAND_CASTER.get());

        // Every bow draws from minecraft:arrows — this is what lets vanilla and veritanium bows fire it.
        getOrCreateTagBuilder(net.minecraft.tags.ItemTags.ARROWS)
            .add(PredatorItems.VERITANIUM_ARROW.get());

        getOrCreateTagBuilder(PredatorItemTags.CLOAK_CORES)
            .add(PredatorItems.CLOAKING_DEVICE.get());

        // Loyalty (and the rest of the trident set) on the combi stick and spears, since they drop unenchanted. Riptide
        // shares the throw's right-click; if that conflicts, override riptide in a datapack.
        getOrCreateTagBuilder(ItemTags.TRIDENT_ENCHANTABLE)
            .add(PredatorItems.COMBI_STICK.get())
            .add(PredatorItems.VERITANIUM_SPEAR.get())
            .add(PredatorItems.XENO_SPEAR.get());

        // Durability too: the stick wears out, so Unbreaking and Mending must be allowed.
        getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE)
            .add(PredatorItems.COMBI_STICK.get())
            .add(PredatorItems.VERITANIUM_SPEAR.get())
            .add(PredatorItems.XENO_SPEAR.get())
            .add(PredatorItems.WORSHIPPER_SHIELD.get())
            .add(PredatorItems.WAR_PAINTED_DRONE_SHIELD.get());

        // The Armorer's dog armour wears out like vanilla's and is dyed like it (wolf armour's overlay tints only
        // items in minecraft:dyeable).
        for (var kind : com.predator.common.gameplay.item.mount.MountArmor.values()) {
            if (!kind.isHorse()) {
                getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(PredatorItems.MOUNT_ARMOR.get(kind).get());
                getOrCreateTagBuilder(ItemTags.DYEABLE).add(PredatorItems.MOUNT_ARMOR.get(kind).get());
            }
        }

        // Never in an arena loadout or reward set: the valuables (and the convention tags other mods fill).
        getOrCreateTagBuilder(PredatorItemTags.ARENA_VALUABLES)
            .add(
                Items.DIAMOND,
                Items.EMERALD,
                Items.GOLD_INGOT,
                Items.GOLD_NUGGET,
                Items.RAW_GOLD,
                Items.IRON_INGOT,
                Items.IRON_NUGGET,
                Items.RAW_IRON,
                Items.NETHERITE_INGOT,
                Items.NETHERITE_SCRAP,
                Items.COPPER_INGOT,
                Items.RAW_COPPER,
                Items.LAPIS_LAZULI,
                Items.AMETHYST_SHARD,
                Items.QUARTZ,
                Items.NETHER_STAR,
                Items.ECHO_SHARD
            )
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:gems"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:ingots"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:nuggets"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:raw_materials"));
        // What infinite ammo keeps topped up besides arrows: avp_human's ammo, and the shared convention tag.
        getOrCreateTagBuilder(PredatorItemTags.ARENA_AMMO)
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("avp_human:ammo_items"))
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:ammo"));
        // Never in an arena loadout or reward: things whose use outlives the fight.
        getOrCreateTagBuilder(PredatorItemTags.ARENA_REFUSED)
            .add(Items.EGG, Items.EXPERIENCE_BOTTLE, Items.ENDER_EYE, Items.LEAD, Items.BUNDLE);
        // Extra arena round rewards a pack allows (empty).
        getOrCreateTagBuilder(PredatorItemTags.ARENA_REWARDS_ALLOWED);

        // Weapons the Metalsmith may hone that its own rules miss (empty; for packs).
        getOrCreateTagBuilder(com.predator.common.gameplay.workstation.sharpen.Sharpening.SHARPENABLE);

        // Items a yautja can heal with. Empty, so data packs can add items: the Healing II potion is recognised by type
        // in Yautja.isHealingItem, since every potion is the same item.
        getOrCreateTagBuilder(PredatorItemTags.YAUTJA_HEALING_ITEMS);

        // Trophy Hunter: swords and axes only.
        getOrCreateTagBuilder(PredatorItemTags.TROPHY_HUNTER_ENCHANTABLE)
            .addTag(net.minecraft.tags.ItemTags.SWORDS)
            .addTag(net.minecraft.tags.ItemTags.AXES);

        // What the yautja screen's armour slots accept: predator armour only.
        getOrCreateTagBuilder(PredatorItemTags.YAUTJA_ARMOR)
            .add(com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get())
            .add(com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE.get())
            .add(com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS.get())
            .add(com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_BOOTS.get());

        // MixinHumanoidModel_BattleaxePose reads only this tag, so anything held in both hands belongs here.
        getOrCreateTagBuilder(PredatorItemTags.TWO_HANDED)
            .add(PredatorItems.BATTLEAXE.get())
            .add(PredatorItems.COMBI_STICK.get())
            .add(PredatorItems.VERITANIUM_SPEAR.get())
            .add(PredatorItems.XENO_SPEAR.get());

        // Items whose own right click must beat the worn gauntlet's. Vanilla's lead passes on a right-click at air,
        // which would hand the click to the gauntlet. The whip is not here: the grapple is the gauntlet's now.
        getOrCreateTagBuilder(PredatorItemTags.BLOCKS_GAUNTLET_FIRE)
            .add(Items.LEAD)
            .add(PredatorItems.COMBI_STICK.get())
            // Right click is the spear's throw too.
            .add(PredatorItems.VERITANIUM_SPEAR.get())
            .add(PredatorItems.XENO_SPEAR.get())
            // Two hands on the haft and right click is the slam. The worn gauntlet still shows; it just cannot fire.
            .add(PredatorItems.BATTLEAXE.get());

        // Tags are additive, so "every bow enchantment but Mending" cannot be expressed. The veritanium bow gets both
        // the bow and durability tags; the plasma bow only the bow tag (no Mending or Unbreaking; Infinity is harmless
        // as it never consumes ammo).
        getOrCreateTagBuilder(ItemTags.BOW_ENCHANTABLE)
            .add(PredatorItems.VERITANIUM_BOW.get())
            .add(PredatorItems.PLASMA_BOW.get())
            // The hand caster takes bow enchantments (Infinity refused separately).
            .add(PredatorItems.HAND_CASTER.get())
            // The Wolf's caster is a hand caster in every tag.
            .add(PredatorItems.WOLF_HAND_CASTER.get());

        getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(PredatorItems.VERITANIUM_BOW.get());

        // The whip takes sword enchantments; Fire Aspect and Sharpness have their own tags, so it joins the whole
        // melee family.
        getOrCreateTagBuilder(ItemTags.SWORD_ENCHANTABLE).add(PredatorItems.WHIP.get());
        getOrCreateTagBuilder(ItemTags.SHARP_WEAPON_ENCHANTABLE).add(PredatorItems.WHIP.get());
        getOrCreateTagBuilder(ItemTags.FIRE_ASPECT_ENCHANTABLE).add(PredatorItems.WHIP.get());
        getOrCreateTagBuilder(ItemTags.WEAPON_ENCHANTABLE).add(PredatorItems.WHIP.get());
        getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(PredatorItems.WHIP.get());

        getOrCreateTagBuilder(ItemTags.FREEZE_IMMUNE_WEARABLES)
            .addTag(PredatorItemTags.PREDATOR_ARMORS);

        addCompatibilityTags();
    }

    /**
     * Weapons whose wielder is a trophy worth a laugh: avp_human's sniper, Old Painless and smartgun (optional ids),
     * and the heavy-hitting predator weapons.
     */
    private void addTauntWorthyWeapons() {
        var tauntWorthy = getOrCreateTagBuilder(PredatorItemTags.TAUNT_WORTHY_WEAPONS);

        for (var gun : new String[] { "m42a3_sniper_rifle", "old_painless", "m56_smartgun" }) {
            tauntWorthy.addOptional(siblingId("avp_human", gun));
        }

        tauntWorthy
            .add(PredatorItems.BATTLEAXE.get())
            .add(PredatorItems.COMBI_STICK.get())
            .add(PredatorItems.PLASMA_BOW.get())
            .add(PredatorItems.PLASMA_SWORD.get())
            .add(PredatorItems.HAND_CASTER.get())
            // The Wolf's caster is a hand caster in every tag.
            .add(PredatorItems.WOLF_HAND_CASTER.get());
    }

    /**
     * The weapons that justify bringing the plasma caster out: ranged heavy weapons that outgun the yautja at reach
     * (pulse rifle, F903WE, M4RA, smartgun, Old Painless, rocket launcher, sniper). Shotguns, the flamethrower and the
     * pistol are short-range or weak, so they are out. Optional, string-built ids; the sentry turret is recognised by
     * entity id in {@code PlasmaCaster.isSentryTurret}.
     */
    private void addCasterWorthyWeapons() {
        var casterWorthy = getOrCreateTagBuilder(PredatorItemTags.CASTER_WORTHY_WEAPONS);

        for (
            var gun : new String[] {
                "f903we_rifle",
                "m41a_pulse_rifle",
                "m42a3_sniper_rifle",
                "m4ra_battle_rifle",
                "m56_smartgun",
                "m6b_rocket_launcher",
                "old_painless"
            }
        ) {
            casterWorthy.addOptional(siblingId("avp_human", gun));
        }
    }

    /**
     * {@return an id in another mod's namespace, built from strings, for tag and item ids} No class from that mod may
     * be touched: a sibling that is not on the datagen classpath (avp_alien and avp_human are today, see
     * fabric/build.gradle) would make a class reference throw at generation time and silently drop the whole provider.
     */
    private static ResourceLocation siblingId(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private void addAutomatedTagItems() {
        // Armor
        var headArmorTagProvider = getOrCreateTagBuilder(ItemTags.HEAD_ARMOR);
        var chestArmorTagProvider = getOrCreateTagBuilder(ItemTags.CHEST_ARMOR);
        var legArmorTagProvider = getOrCreateTagBuilder(ItemTags.LEG_ARMOR);
        var footArmorTagProvider = getOrCreateTagBuilder(ItemTags.FOOT_ARMOR);

        // Blocks
        var buttonTagProvider = getOrCreateTagBuilder(ItemTags.BUTTONS);
        var doorTagProvider = getOrCreateTagBuilder(ItemTags.DOORS);
        var fenceTagProvider = getOrCreateTagBuilder(ItemTags.FENCES);
        var slabTagProvider = getOrCreateTagBuilder(ItemTags.SLABS);
        var stairsTagProvider = getOrCreateTagBuilder(ItemTags.STAIRS);
        var trapdoorTagProvider = getOrCreateTagBuilder(ItemTags.TRAPDOORS);
        var wallTagBuilder = getOrCreateTagBuilder(ItemTags.WALLS);

        // Tools
        var axeTagProvider = getOrCreateTagBuilder(ItemTags.AXES);
        var hoeTagProvider = getOrCreateTagBuilder(ItemTags.HOES);
        var pickaxeTagProvider = getOrCreateTagBuilder(ItemTags.PICKAXES);
        var shovelTagProvider = getOrCreateTagBuilder(ItemTags.SHOVELS);

        // Weapons
        var swordTagProvider = getOrCreateTagBuilder(ItemTags.SWORDS);

        Predator.MOD.registries()
            .getAllHolders(BuiltInRegistries.ITEM)
            .forEach(holder -> {
                var item = holder.get();

                if (item instanceof ArmorItem armorItem) {
                    switch (armorItem.getType()) {
                        case HELMET -> headArmorTagProvider.add(item);
                        case CHESTPLATE -> chestArmorTagProvider.add(item);
                        case LEGGINGS -> legArmorTagProvider.add(item);
                        case BOOTS -> footArmorTagProvider.add(item);
                        case BODY -> { /* NO-OP */ }
                    }
                }

                if (item instanceof BlockItem blockItem) {
                    var block = blockItem.getBlock();

                    if (block instanceof ButtonBlock) {
                        buttonTagProvider.add(item);
                    }

                    if (block instanceof DoorBlock) {
                        doorTagProvider.add(item);
                    }

                    if (block instanceof FenceBlock) {
                        fenceTagProvider.add(item);
                    }

                    if (block instanceof SlabBlock) {
                        slabTagProvider.add(item);
                    }

                    if (block instanceof StairBlock) {
                        stairsTagProvider.add(item);
                    }

                    if (block instanceof TrapDoorBlock) {
                        trapdoorTagProvider.add(item);
                    }

                    if (block instanceof WallBlock) {
                        wallTagBuilder.add(item);
                    }
                }

                if (item instanceof AxeItem) {
                    axeTagProvider.add(item);
                }

                if (item instanceof HoeItem) {
                    hoeTagProvider.add(item);
                }

                if (item instanceof PickaxeItem) {
                    pickaxeTagProvider.add(item);
                }

                if (item instanceof ShovelItem) {
                    shovelTagProvider.add(item);
                }

                if (item instanceof SwordItem) {
                    swordTagProvider.add(item);
                }
            });
    }

    private void addArmors() {
        getOrCreateTagBuilder(PredatorItemTags.JUNGLE_PREDATOR_ARMOR)
            .add(
                PredatorArmorItems.JUNGLE_PREDATOR_BOOTS.get(),
                PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE.get(),
                PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get(),
                PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS.get()
            );

        getOrCreateTagBuilder(PredatorItemTags.PREDATOR_ARMORS)
            .addTag(PredatorItemTags.JUNGLE_PREDATOR_ARMOR);
    }

    private void addCompatibilityTags() {
        getOrCreateTagBuilder(CommonItemTags.MUSIC_DISCS)
            .add(PredatorItems.PREDATOR_MUSIC_DISC_1.get());

        if (AVPAlien.MOD.isLoaded()) {
            getOrCreateTagBuilder(AlienItemTags.FACEHUGGER_RESISTANT_HELMETS)
                .add(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get());
        }
    }
}
