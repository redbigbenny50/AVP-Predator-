package com.predator.fabric.data.tag;

import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.EntityType;

import java.util.concurrent.CompletableFuture;

public class PredatorEntityTypeTagProvider extends FabricTagProvider.EntityTypeTagProvider {

    public PredatorEntityTypeTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        // The arena: extra opponents (the worshippers are not monsters), bosses (only with the arenaBosses rule), and
        // mobs never offered (eggs, parasites and cocoons would carry the fight out of the arena).
        getOrCreateTagBuilder(com.predator.common.gameplay.arena.ArenaOpponents.EXTRA)
            .add(com.predator.common.registry.init.PredatorEntityTypes.WORSHIPPER.get())
            .add(com.predator.common.registry.init.PredatorEntityTypes.WORSHIPPER_WARRIOR.get());
        getOrCreateTagBuilder(com.predator.common.gameplay.arena.ArenaOpponents.BOSSES)
            .add(
                net.minecraft.world.entity.EntityType.ENDER_DRAGON,
                net.minecraft.world.entity.EntityType.WITHER,
                net.minecraft.world.entity.EntityType.ELDER_GUARDIAN,
                net.minecraft.world.entity.EntityType.WARDEN
            )
            .addOptionalTag(net.minecraft.resources.ResourceLocation.parse("c:bosses"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:queen"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_queen"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_queen"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_queen"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:empress"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_empress"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_empress"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_empress"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:harbinger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_harbinger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_harbinger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_harbinger"));
        getOrCreateTagBuilder(com.predator.common.gameplay.arena.ArenaOpponents.NEVER)
            .add(net.minecraft.world.entity.EntityType.GIANT)
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_aberrant_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_nether_facehugger"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_aberrant_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_nether_ovomorph"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:predalien_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_predalien_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_predalien_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_aberrant_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_nether_chestburster"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:royal_cocoon"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_royal_cocoon"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_royal_cocoon"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_royal_cocoon"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:ovipositor"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:empress_ovipositor"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:carrier"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:aberrant_carrier"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:irradiated_carrier"))
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_alien:nether_carrier"));

        // Net escape tiers: vanilla mobs here; avp_alien's castes come from its side. Untagged mobs fall back to their
        // bounding box (see NetEscape).
        getOrCreateTagBuilder(PredatorEntityTypeTags.NET_ESCAPE_MEDIUM)
            .add(
                EntityType.ZOMBIE,
                EntityType.SKELETON,
                EntityType.HUSK,
                EntityType.STRAY,
                EntityType.DROWNED,
                EntityType.WITHER_SKELETON,
                EntityType.PILLAGER,
                EntityType.VINDICATOR,
                EntityType.WITCH,
                EntityType.ZOMBIE_VILLAGER,
                EntityType.CREEPER,
                EntityType.ENDERMAN,
                EntityType.PIGLIN,
                EntityType.ZOMBIFIED_PIGLIN,
                EntityType.PIGLIN_BRUTE
            )
            // Villagers Reborn (slimpatch) variants of the vanilla types above.
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "pillager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "vindicator"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "human_zombie_villager"));

        getOrCreateTagBuilder(PredatorEntityTypeTags.NET_ESCAPE_MEDIUM_LARGE)
            .add(
                EntityType.SPIDER,
                EntityType.CAVE_SPIDER,
                EntityType.POLAR_BEAR,
                EntityType.HOGLIN,
                EntityType.ZOGLIN,
                EntityType.EVOKER,
                EntityType.ILLUSIONER
            )
            // Villagers Reborn (slimpatch) evoker.
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "evoker"));

        getOrCreateTagBuilder(PredatorEntityTypeTags.NET_ESCAPE_LARGE)
            .add(EntityType.RAVAGER, EntityType.IRON_GOLEM);

        getOrCreateTagBuilder(PredatorEntityTypeTags.NET_ESCAPE_HUGE)
            .add(EntityType.WARDEN, EntityType.ENDER_DRAGON, EntityType.WITHER);

        addPredators();
        addCloakImmune();
        addNetImmune();
        addShackleTags();
        addSkinnable();
        addTauntWorthyKills();
        addThermalVisible();
        addThermalHot();
        addEmVisible();
        addHeatTiers();
        addPredatorHeat();
        addHatedEnemies();
        addSpaceHazardImmunities();
        addGigeresqueHosts();
        addShoulderCasterTargeting();
        // The worshipper types.
        getOrCreateTagBuilder(PredatorEntityTypeTags.WORSHIPPERS)
            .add(com.predator.common.registry.init.PredatorEntityTypes.WORSHIPPER.get())
            .add(com.predator.common.registry.init.PredatorEntityTypes.WORSHIPPER_WARRIOR.get());

        // Cross-mod tags, named by string and never gated on isLoaded(). avp_alien and avp_human are on the datagen
        // runtime classpath now (fabric/build.gradle), but a sibling left compile-only once made such a gate read false
        // and dropped the tags, so nothing here depends on a sibling being loaded.
        addRadiationResistant();
        addHatedByXenomorphs();
        addHosts();
    }

    private void addPredators() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.PREDATORS)
            .add(PredatorEntityTypes.YAUTJA.get());
    }

    /**
     * Observers the cloak does not work on: the warden, and avp_alien's aliens tag by string. Never import avp_alien
     * classes here: a missing class silently stops the whole provider generating.
     */
    private void addCloakImmune() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.CLOAK_IMMUNE)
            .add(EntityType.WARDEN)
            .addOptionalTag(siblingEntityTag("avp_alien", "aliens"));
    }

    /** Kills worth a yautja's laugh: avp_alien's heavy castes (optional sibling tags) and the vanilla bosses. */
    private void addTauntWorthyKills() {
        var tag = getOrCreateTagBuilder(PredatorEntityTypeTags.TAUNT_WORTHY_KILLS)
            .add(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN, EntityType.ELDER_GUARDIAN, EntityType.RAVAGER);

        for (var caste : new String[] { "praetorians", "predaliens", "crushers", "queens", "empresses", "harbingers" }) {
            tag.addOptionalTag(siblingEntityTag("avp_alien", caste));
        }
    }

    /**
     * Humanoids a yautja skins when it kills one unwatched. avp_human's and Villagers Reborn's are optional ids, so
     * this never depends on those mods.
     */
    private void addSkinnable() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.SKINNABLE)
            .add(
                EntityType.VILLAGER,
                EntityType.WANDERING_TRADER,
                EntityType.PILLAGER,
                EntityType.VINDICATOR,
                EntityType.EVOKER,
                EntityType.ILLUSIONER,
                EntityType.WITCH
            )
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "marine"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "colonist"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "male_villager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "female_villager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "human_trader"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "pillager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "vindicator"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "evoker"));
    }

    /**
     * Veritanium Shackles: too large (beyond the size rule: Ravager, Giant, avp_alien's large castes), too small, and
     * the band layouts (quadrupeds round each leg and the torso, and so on). Unlisted mobs are bound round the arms and
     * chest. avp_alien tags are optional.
     */
    private void addShackleTags() {
        var tooLarge = getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_TOO_LARGE).add(EntityType.RAVAGER, EntityType.GIANT);

        // Crushers count as praetorian-sized too.
        for (var caste : new String[] { "praetorians", "predaliens", "crushers", "queens", "harbingers" }) {
            tooLarge.addOptionalTag(siblingEntityTag("avp_alien", caste));
        }

        // Too small: chickens and the small xeno stages (optional). Babies and the size rule are handled in code.
        var tooSmall = getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_TOO_SMALL).add(EntityType.CHICKEN);

        for (var stage : new String[] { "ovomorphs", "chestbursters", "facehuggers", "adolescents" }) {
            tooSmall.addOptionalTag(siblingEntityTag("avp_alien", stage));
        }

        getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_QUADRUPED)
            .add(
                EntityType.COW,
                EntityType.MOOSHROOM,
                EntityType.PIG,
                EntityType.SHEEP,
                EntityType.GOAT,
                EntityType.HORSE,
                EntityType.DONKEY,
                EntityType.MULE,
                EntityType.SKELETON_HORSE,
                EntityType.ZOMBIE_HORSE,
                EntityType.LLAMA,
                EntityType.TRADER_LLAMA,
                EntityType.CAMEL,
                EntityType.WOLF,
                EntityType.CAT,
                EntityType.OCELOT,
                EntityType.FOX,
                EntityType.POLAR_BEAR,
                EntityType.PANDA,
                EntityType.HOGLIN,
                EntityType.ZOGLIN,
                EntityType.SNIFFER,
                EntityType.ARMADILLO,
                EntityType.TURTLE,
                EntityType.AXOLOTL
            )
            .addOptionalTag(siblingEntityTag("avp_alien", "runners"))
            .addOptionalTag(siblingEntityTag("avp_alien", "prowlers"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "marine_dog"));
        getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_UPRIGHT_FOUR_LEGS).add(EntityType.CREEPER);
        getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_TWO_LEGS).add(EntityType.CHICKEN, EntityType.PARROT, EntityType.STRIDER);
        getOrCreateTagBuilder(PredatorEntityTypeTags.SHACKLE_EIGHT_LEGS).add(EntityType.SPIDER, EntityType.CAVE_SPIDER);
    }

    /**
     * What a capture net cannot hold: the vanilla bosses and armour stands. avp_alien adds its own. The tag fails open,
     * so an empty one would make everything catchable.
     */
    private void addNetImmune() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.NET_IMMUNE)
            .add(EntityType.WITHER)
            .add(EntityType.ENDER_DRAGON)
            .add(EntityType.WARDEN)
            .add(EntityType.ELDER_GUARDIAN)
            // Not a mob you fight.
            .add(EntityType.ARMOR_STAND);
    }

    private static net.minecraft.resources.ResourceLocation siblingEntityTag(String namespace, String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    /** A sibling mod's entity-type tag as a key, so it can be built without that mod on the datagen classpath. */
    private static net.minecraft.tags.TagKey<EntityType<?>> siblingEntityTagKey(String namespace, String path) {
        return net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE,
            siblingEntityTag(namespace, path)
        );
    }

    /**
     * Thermal visibility: every heat tier, plus players, creepers and ghasts. Built from the tier tags so the two can't
     * drift apart, and a data pack adding a mob to a tier makes it visible too.
     */
    private void addThermalVisible() {
        // Built from the heat tiers, never hand-listed.
        getOrCreateTagBuilder(PredatorEntityTypeTags.THERMAL_VISIBLE)
            .addTag(PredatorEntityTypeTags.HEAT_WARM_BLOODED_LARGE)
            .addTag(PredatorEntityTypeTags.HEAT_WARM_BLOODED)
            .addTag(PredatorEntityTypeTags.HEAT_WARM_BLOODED_SMALL)
            .addTag(PredatorEntityTypeTags.HEAT_COLD_BLOODED)
            .addTag(PredatorEntityTypeTags.HEAT_COLD_BLOODED_AQUATIC)
            .addTag(PredatorEntityTypeTags.HEAT_BURNING)
            // The player has no tier tag. Creepers and ghasts heat up on a state change rather than by tier.
            .add(
                EntityType.PLAYER,
                EntityType.CREEPER,
                EntityType.GHAST
            );
    }

    /** Thermally hot entities, read as fully lit whatever the light: blaze, ghast, magma cube, strider. */
    private void addThermalHot() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.THERMAL_HOT)
            .add(
                EntityType.BLAZE,
                EntityType.GHAST,
                EntityType.MAGMA_CUBE,
                EntityType.STRIDER
            );
    }

    /**
     * Thermal heat tiers, by biology rather than hostility: an illager is as warm as a villager, a zombie is cold.
     * Arthropods, the other end beings, the warden and xenomorphs are left out and show on EM only; guardians and the
     * Ender Dragon are in a tier AND on EM, so they show in both visions. The undead, golems and slimes are in no tier
     * and not on EM either, so they are background in both visions (owner ruling).
     */
    private void addHeatTiers() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_WARM_BLOODED_LARGE)
            .add(
                // People. The illager family are villagers by another name — same species, same body heat.
                EntityType.VILLAGER,
                EntityType.WANDERING_TRADER,
                EntityType.PILLAGER,
                EntityType.VINDICATOR,
                EntityType.EVOKER,
                EntityType.ILLUSIONER,
                EntityType.WITCH,
                // Large mammals
                EntityType.COW,
                EntityType.MOOSHROOM,
                EntityType.PIG,
                EntityType.SHEEP,
                EntityType.GOAT,
                EntityType.HORSE,
                EntityType.DONKEY,
                EntityType.MULE,
                EntityType.LLAMA,
                EntityType.TRADER_LLAMA,
                EntityType.CAMEL,
                EntityType.POLAR_BEAR,
                EntityType.PANDA,
                EntityType.HOGLIN,
                EntityType.RAVAGER,
                // A mammal, not a fish.
                EntityType.DOLPHIN,
                // A beast rather than a construct, so it reads as warm as anything else alive.
                EntityType.ENDER_DRAGON
            )
            // Villagers Reborn (slimpatch): human-shaped and warm, like the vanilla villagers and illagers above.
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "evoker"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "female_villager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "human_trader"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "male_villager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "pillager"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "vindicator"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("slimpatch", "wandering_trader"));

        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_WARM_BLOODED)
            .add(
                EntityType.WOLF,
                EntityType.FOX,
                EntityType.CAT,
                EntityType.OCELOT,
                EntityType.PIGLIN,
                EntityType.PIGLIN_BRUTE,
                EntityType.CHICKEN,
                EntityType.PARROT,
                EntityType.RABBIT,
                EntityType.SNIFFER,
                EntityType.ARMADILLO,
                EntityType.STRIDER
            )
            // Gigeresque's neomorph and mutant lines show on thermal: flesh, not chitin. Group tags, optional.
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresquemutants"))
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresqueneos"));

        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_WARM_BLOODED_SMALL)
            .add(EntityType.BAT);

        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_COLD_BLOODED)
            .add(
                // Amphibians and reptiles: findable, but plainly not prey-warm.
                EntityType.FROG,
                EntityType.TADPOLE,
                EntityType.TURTLE,
                EntityType.AXOLOTL
            );

        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_COLD_BLOODED_AQUATIC)
            .add(
                EntityType.COD,
                EntityType.SALMON,
                EntityType.TROPICAL_FISH,
                EntityType.PUFFERFISH,
                EntityType.SQUID,
                EntityType.GLOW_SQUID,
                // Cold like the water around them; the armour is what puts them on electromagnetic instead.
                EntityType.GUARDIAN,
                EntityType.ELDER_GUARDIAN
            );

        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_BURNING)
            .add(
                // Made of fire. A ghast is NOT here — it only burns while charging, which is decided in code.
                EntityType.BLAZE,
                EntityType.MAGMA_CUBE,
                // Ordnance in flight. Primed TNT only exists once the fuse is lit, so it is always hot.
                EntityType.FIREBALL,
                EntityType.SMALL_FIREBALL,
                EntityType.DRAGON_FIREBALL,
                EntityType.TNT
            );
    }

    private void addPredatorHeat() {
        // A yautja runs hot. Cloaking hides it, not its heat, so mud is a real counter to another hunter's thermal.
        getOrCreateTagBuilder(PredatorEntityTypeTags.HEAT_WARM_BLOODED_LARGE)
            .add(PredatorEntityTypes.YAUTJA.get())
            // The worshippers are people, so they read as warm as a villager.
            .add(PredatorEntityTypes.WORSHIPPER.get())
            .add(PredatorEntityTypes.WORSHIPPER_WARRIOR.get());
    }

    /**
     * Electromagnetic visibility: arthropods, spirits, End creatures, sculk, armoured and constructed mobs, xenomorphs.
     */
    private void addEmVisible() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.EM_VISIBLE)
            .add(
                // Arthropods — small but biological
                EntityType.BEE,
                EntityType.CAVE_SPIDER,
                EntityType.SILVERFISH,
                EntityType.SPIDER,
                // Spirits and small flyers. A ghast shows on thermal only while charging, so it lives here otherwise.
                EntityType.ALLAY,
                EntityType.VEX,
                EntityType.GHAST,
                // End-realm creatures
                EntityType.ENDERMAN,
                EntityType.ENDER_DRAGON,
                EntityType.ENDERMITE,
                // Sculk: the warden runs cold, so EM is the only way to see it coming.
                EntityType.WARDEN,
                // Armoured and half-machine: faint on thermal, plain here.
                EntityType.GUARDIAN,
                EntityType.ELDER_GUARDIAN,
                // Constructs and the things they throw, which have no real thermal signature.
                EntityType.BREEZE,
                EntityType.SHULKER,
                EntityType.SHULKER_BULLET,
                EntityType.SNOWBALL,
                EntityType.WIND_CHARGE,
                EntityType.BREEZE_WIND_CHARGE
            )
            // Gigeresque's xenomorphs: every creature except the neomorph and mutant lines (warm, see
            // HEAT_WARM_BLOODED). Its group tags plus two ids they miss; all optional.
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresqueclassic"))
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresqueaqua"))
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresquerunners"))
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresquetemplebeasts"))
            .addOptionalTag(siblingEntityTag("gigeresque", "gigeresquemisc"))
            .addOptional(siblingEntityTag("gigeresque", "rom_alien"))
            .addOptional(siblingEntityTag("gigeresque", "aqua_egg"));
    }

    /**
     * The shoulder caster's auto-lock blacklist and opt-in list. The blacklist holds mobs with an attack they never
     * turn on a player, plus the player's own people (villagers, traders, colonists, worshippers). The opt-in list
     * ships empty.
     */
    private void addShoulderCasterTargeting() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.SHOULDER_CASTER_IGNORED)
            .add(EntityType.VILLAGER)
            .add(EntityType.WANDERING_TRADER)
            .add(EntityType.ALLAY)
            .add(EntityType.AXOLOTL)
            .add(EntityType.CAT)
            .add(EntityType.FOX)
            .add(EntityType.FROG)
            .add(EntityType.OCELOT)
            .add(EntityType.PARROT)
            .add(EntityType.RABBIT)
            .add(EntityType.SNOW_GOLEM)
            .addTag(PredatorEntityTypeTags.WORSHIPPERS)
            .addOptional(net.minecraft.resources.ResourceLocation.parse("avp_human:colonist"));
        getOrCreateTagBuilder(PredatorEntityTypeTags.SHOULDER_CASTER_TARGETS);
    }

    /**
     * Modded hostiles the yautja hunts ({@code YautjaPredicates}): unarmed mobs that are not hated are only fought in
     * self-defence. Ad Astra's hostile fauna, as the marines hate them.
     */
    private void addHatedEnemies() {
        getOrCreateTagBuilder(PredatorEntityTypeTags.HATED_ENEMIES)
            // Ad Astra. Mirrors the community avp_ad_astra datapack's marine list.
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "star_crawler"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "zombified_mogler"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "zombified_pygro"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "sulfur_creeper"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "corrupted_lunarian"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "pygro"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "pygro_brute"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "martian_raptor"))
            .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "mogler"));
    }

    /**
     * Ad Astra and Stellaris hazard immunities for yautja: heat, cold, acid rain and radiation by tag. Oxygen is not a
     * tag, since it depends on the mask: {@code Yautja.isInvulnerableTo} handles it. Raw ids, as neither mod is on the
     * datagen classpath.
     */
    private void addSpaceHazardImmunities() {
        var ad_astra = new String[] { "can_survive_extreme_heat", "can_survive_extreme_cold", "can_survive_in_acid_rain" };

        for (var path : ad_astra) {
            getOrCreateTagBuilder(
                net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", path)
                )
            ).addTag(PredatorEntityTypeTags.PREDATORS);
        }

        getOrCreateTagBuilder(
            net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ENTITY_TYPE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("stellaris", "radiations_invulnerable")
            )
        ).addTag(PredatorEntityTypeTags.PREDATORS);
    }

    /**
     * Gigeresque hosts: the PREDATORS tag joins {@code gigeresque:neohost} and {@code gigeresque:classicalienhost},
     * merged with Gigeresque's own lists; inert without Gigeresque.
     */
    private void addGigeresqueHosts() {
        // Neomorph spores, and the classic facehugger.
        for (var path : new String[] { "neohost", "classicalienhost" }) {
            getOrCreateTagBuilder(
                net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gigeresque", path)
                )
            ).addTag(PredatorEntityTypeTags.PREDATORS).addTag(PredatorEntityTypeTags.WORSHIPPERS);
        }
    }

    private void addRadiationResistant() {
        getOrCreateTagBuilder(siblingEntityTagKey("avp_human", "radiation_resistant"))
            .addTag(PredatorEntityTypeTags.PREDATORS);
    }

    private void addHatedByXenomorphs() {
        getOrCreateTagBuilder(siblingEntityTagKey("avp_alien", "hated_by_xenomorphs"))
            .addTag(PredatorEntityTypeTags.PREDATORS);
    }

    private void addHosts() {
        getOrCreateTagBuilder(siblingEntityTagKey("avp_alien", "hosts"))
            .addTag(PredatorEntityTypeTags.PREDATORS)
            // The worshippers join the host lists.
            .addTag(PredatorEntityTypeTags.WORSHIPPERS);
    }
}
