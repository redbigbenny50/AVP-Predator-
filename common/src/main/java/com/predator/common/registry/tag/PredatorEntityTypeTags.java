package com.predator.common.registry.tag;

import com.predator.PredatorResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PredatorEntityTypeTags {

    public static final TagKey<EntityType<?>> PREDATORS = create("predators");

    /** Every worshipper type (the base and the warrior). Facehugger hosts in avp_alien and Gigeresque. */
    public static final TagKey<EntityType<?>> WORSHIPPERS = create("worshippers");

    /**
     * Entity types the shoulder caster's auto lock never treats as a potential threat: mobs with an attack they do not
     * use on players (cats, foxes, axolotls) and the player's own people (villagers, colonists, worshippers). One that
     * IS attacking the player still counts. Add mobs with a data pack.
     */
    public static final TagKey<EntityType<?>> SHOULDER_CASTER_IGNORED = create("shoulder_caster_ignored");

    /**
     * Entity types the auto lock always treats as a potential threat, for modded fighters that do not look like it.
     * Ships empty. Never makes auto fire shoot; that is only for a mob actually attacking the player.
     */
    public static final TagKey<EntityType<?>> SHOULDER_CASTER_TARGETS = create("shoulder_caster_targets");

    /**
     * Hated enemies beyond the built-in xenomorph rule (every avp_alien entity, see YautjaPredicates): add any other
     * entity type to make yautja hunt it on sight. Ships with Ad Astra's hostile fauna as optional ids (they only take
     * effect with Ad Astra installed).
     */
    public static final TagKey<EntityType<?>> HATED_ENEMIES = TagKey.create(
        Registries.ENTITY_TYPE,
        PredatorResources.location("hated_enemies")
    );

    /**
     * avp_human's faction tags, read by id so avp_human need not be installed (an absent tag matches nothing). New
     * soldier units join these on avp_human's side, with no edit here.
     */
    public static final TagKey<EntityType<?>> HUMAN_SOLDIERS = foreign("avp_human", "soldiers");

    public static final TagKey<EntityType<?>> HUMAN_USCM = foreign("avp_human", "uscm");

    /** avp_alien's caste tags, read by id the same way, so a new strain's castes count as soon as they join them. */
    public static final TagKey<EntityType<?>> ALIEN_PREDALIENS = foreign("avp_alien", "predaliens");

    public static final TagKey<EntityType<?>> ALIEN_PREDALIEN_CHESTBURSTERS = foreign("avp_alien", "predalien_chestbursters");

    public static final TagKey<EntityType<?>> ALIEN_PREDALIEN_ADOLESCENTS = foreign("avp_alien", "predalien_adolescents");

    public static final TagKey<EntityType<?>> ALIEN_OVOMORPHS = foreign("avp_alien", "ovomorphs");

    public static final TagKey<EntityType<?>> ALIEN_CHESTBURSTERS = foreign("avp_alien", "chestbursters");

    public static final TagKey<EntityType<?>> ALIEN_ADOLESCENTS = foreign("avp_alien", "adolescents");

    public static final TagKey<EntityType<?>> ALIEN_FACEHUGGERS = foreign("avp_alien", "facehuggers");

    private static TagKey<EntityType<?>> foreign(String namespace, String path) {
        return TagKey.create(Registries.ENTITY_TYPE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    /**
     * Observers the predator cloak does not work on at all. By default every xenomorph plus the warden (which hunts by
     * vibration anyway; the cloak does not suppress game events).
     */
    public static final TagKey<EntityType<?>> CLOAK_IMMUNE = create("cloak_immune");

    /** Veritanium Shackles refuse these as too large, beside the size rule (praetorian height, royal width). */
    public static final TagKey<EntityType<?>> SHACKLE_TOO_LARGE = create("shackle_too_large");

    /**
     * Too small to shackle (ovomorphs, chestbursters, facehuggers, chickens, adolescents), beside the size rule
     * (Shackles.TOO_SHORT) and every baby.
     */
    public static final TagKey<EntityType<?>> SHACKLE_TOO_SMALL = create("shackle_too_small");

    /** Shackle bands: a horizontal body and four legs (a band round the body and each leg). */
    public static final TagKey<EntityType<?>> SHACKLE_QUADRUPED = create("shackle_quadruped");

    /** Shackle bands: an upright body on four legs and no arms (the creeper). */
    public static final TagKey<EntityType<?>> SHACKLE_UPRIGHT_FOUR_LEGS = create("shackle_upright_four_legs");

    /** Shackle bands: two legs and no arms (birds, the strider). */
    public static final TagKey<EntityType<?>> SHACKLE_TWO_LEGS = create("shackle_two_legs");

    /** Shackle bands: eight legs (spiders). */
    public static final TagKey<EntityType<?>> SHACKLE_EIGHT_LEGS = create("shackle_eight_legs");

    /**
     * Humanoids a yautja skins when it kills one unwatched, leaving a skinned corpse holding the victim's drops.
     * Vanilla villagers, traders and illagers, avp_human's marine and colonist, and Villagers Reborn humans (optional).
     * Babies are excluded in code.
     */
    public static final TagKey<EntityType<?>> SKINNABLE = create("skinnable");

    /**
     * Kills worth a yautja's taunting laugh: praetorians, predaliens, crushers, queens, empresses and harbingers
     * (through avp_alien's caste tags) plus vanilla bosses. Anything big and armoured also counts via YautjaTaunts'
     * rule.
     */
    public static final TagKey<EntityType<?>> TAUNT_WORTHY_KILLS = create("taunt_worthy_kills");

    /** Escape-chance tiers for a netted creature. Tags first, bounding box as the fallback. See NetEscape. */
    public static final TagKey<EntityType<?>> NET_ESCAPE_NONE = create("net_escape_none");

    public static final TagKey<EntityType<?>> NET_ESCAPE_MEDIUM = create("net_escape_medium");

    public static final TagKey<EntityType<?>> NET_ESCAPE_MEDIUM_LARGE = create("net_escape_medium_large");

    public static final TagKey<EntityType<?>> NET_ESCAPE_LARGE = create("net_escape_large");

    public static final TagKey<EntityType<?>> NET_ESCAPE_HUGE = create("net_escape_huge");

    /**
     * Things a capture net cannot hold. A tag so packs and avp_alien can add their own bosses. Fails open: if the
     * generated file is missing, every boss is netable.
     */
    public static final TagKey<EntityType<?>> NET_IMMUNE = create("net_immune");

    /**
     * Entity types visible in the thermal vision; others are skipped in the gbuffer pass while thermal is active, so
     * they show the cold world behind them. Populated by datagen with warm-blooded mobs; data packs can add more.
     */
    public static final TagKey<EntityType<?>> THERMAL_VISIBLE = create("thermal_visible");

    /**
     * Entity types that read as naturally hot in thermal vision: every bone's block light is floored at maximum, so
     * they show bright orange/red/white. Also add them to {@link #THERMAL_VISIBLE}, or they are not drawn at all.
     */
    public static final TagKey<EntityType<?>> THERMAL_HOT = create("thermal_hot");

    /**
     * Entity types visible in the EM vision; others are skipped in the gbuffer pass while EM is active. Datagen fills
     * it with end-realm beings, arthropods, the warden, guardians, breezes, shulkers and Gigeresque's xenos. The
     * undead, golems and slimes are in neither this nor the thermal list, so they are background in both visions (owner
     * ruling).
     */
    public static final TagKey<EntityType<?>> EM_VISIBLE = create("em_visible");

    /**
     * Thermal heat tiers; a data pack can move any mob between them. A mob in no tier reads at ambient, which is right
     * for the undead, arthropods, constructs and xenomorphs.
     */
    public static final TagKey<EntityType<?>> HEAT_WARM_BLOODED_LARGE = create("heat/warm_blooded_large");

    public static final TagKey<EntityType<?>> HEAT_WARM_BLOODED = create("heat/warm_blooded");

    public static final TagKey<EntityType<?>> HEAT_WARM_BLOODED_SMALL = create("heat/warm_blooded_small");

    public static final TagKey<EntityType<?>> HEAT_COLD_BLOODED = create("heat/cold_blooded");

    /** The faintest reading there is - below {@link #HEAT_COLD_BLOODED}. Fish, squid, guardians. */
    public static final TagKey<EntityType<?>> HEAT_COLD_BLOODED_AQUATIC = create("heat/cold_blooded_aquatic");

    /**
     * Made of fire. Reads past the top of the gradient. State-dependent heat (a swelling creeper, a charging ghast,
     * anything burning) is decided in code.
     */
    public static final TagKey<EntityType<?>> HEAT_BURNING = create("heat/burning");

    /**
     * Size overrides for the body gradient; empty by default. The default comes from the live bounding box, so these
     * are only for mobs whose box misrepresents the body. Softening only: how much heat varies from core to
     * extremities, not how hot overall (the tier decides that).
     */
    public static final TagKey<EntityType<?>> HEAT_SIZE_TINY = create("heat/size/tiny");

    public static final TagKey<EntityType<?>> HEAT_SIZE_SMALL = create("heat/size/small");

    public static final TagKey<EntityType<?>> HEAT_SIZE_MEDIUM = create("heat/size/medium");

    public static final TagKey<EntityType<?>> HEAT_SIZE_LARGE = create("heat/size/large");

    /**
     * State-change tier shift: {@code heat/state_shift/<trigger>/<tier>} - a listed mob jumps to that tier while the
     * trigger is active, instead of {@link #HEAT_BURNING}. Triggers are fixed and detected in
     * {@code PredatorHeatMaterials}: {@code on_fire} (any entity), {@code swelling} (any Creeper subclass),
     * {@code charging} (any Ghast subclass). Tier names match the {@code heat/} tag paths, plus {@code ambient}.
     */
    public static TagKey<EntityType<?>> heatStateShift(String trigger, String tierName) {
        return STATE_SHIFT_CACHE.computeIfAbsent(
            trigger + "/" + tierName,
            path -> create("heat/state_shift/" + path)
        );
    }

    private static final Map<String, TagKey<EntityType<?>>> STATE_SHIFT_CACHE = new ConcurrentHashMap<>();

    private static TagKey<EntityType<?>> create(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, PredatorResources.location(name));
    }
}
