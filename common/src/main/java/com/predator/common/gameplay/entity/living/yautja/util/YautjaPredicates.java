package com.predator.common.gameplay.entity.living.yautja.util;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class YautjaPredicates {

    public static boolean isThreateningTarget(@NotNull Yautja yautja, @NotNull LivingEntity potentialTarget) {
        return isValidTarget(yautja, potentialTarget);
    }

    public static boolean isValidTarget(@NotNull Yautja yautja, @NotNull LivingEntity potentialTarget) {
        // Worshippers serve the yautja and never fight them, so they are never prey, not even when a stray spear of
        // theirs hits one. First, so no later rule (challenge, Hunter, armed mob) can make one a target.
        if (isWorshipper(potentialTarget)) {
            return false;
        }

        // A Youngblood Challenge yautja fights only its challenger (and whatever attacks it) while the honorable fight
        // runs.
        var challengeRule = com.predator.common.gameplay.challenge.YoungbloodChallenge.targetRule(yautja, potentialTarget);

        if (challengeRule != null) {
            return challengeRule;
        }

        // Mud hides a player (YautjaMudSense). Before the Hunter rule below, so a Hunter loses its muddy prey too; the
        // hunt
        // waits for the mud to wear off.
        if (com.predator.common.gameplay.entity.living.yautja.YautjaMudSense.hidden(yautja, potentialTarget)) {
            return false;
        }

        // The alien truce comes first: while it holds no marine is a target, armed or not, Hunter or not.
        if (YautjaAlienTruce.spares(yautja, potentialTarget)) {
            return false;
        }

        // A Hunter's own prey, and the defences it was sent at, are always fair game: the honor code below only allows
        // fights with armed players, but a Hunter fights its prey armed or not.
        if (
            yautja.getHuntedPlayer() != null && !BLibEntityPredicates.isInvulnerable(potentialTarget)
                && (yautja.getHuntedPlayer().equals(potentialTarget.getUUID()) || potentialTarget == yautja.getTarget())
                && !(potentialTarget instanceof Yautja)
        ) {
            return true;
        }

        return switch (potentialTarget) {
            case Yautja yautja1 -> false;
            case Creeper creeper -> false;
            case Player player -> !BLibEntityPredicates.isInvulnerable(player)
                && (player.getMainHandItem().is(PredatorItemTags.HOSTILE_WEAPONS)
                    || com.predator.common.gameplay.entity.living.yautja.YautjaProvocation.isProvokedBy(yautja, player)
                    || (yautja.getLastAttacker() != null && yautja.getLastAttacker().is(player)));
            default -> {
                // Honor code for xenos: adults are worthy prey; facehuggers, eggs, chestbursters and adolescents are
                // not (unless
                // they attack it), but predaliens always are. Matched by avp_alien's caste tags (read by id, so no
                // dependency),
                // which a new strain's castes join; the id-path test stays as a fallback for anything not tagged. The
                // predalien check comes first so a predalien chestburster is still hunted.
                var typeKey = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(potentialTarget.getType());

                if ("avp_alien".equals(typeKey.getNamespace())) {
                    var path = typeKey.getPath();

                    var type = potentialTarget.getType();

                    if (
                        type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_PREDALIENS)
                            || type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_PREDALIEN_CHESTBURSTERS)
                            || type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_PREDALIEN_ADOLESCENTS)
                            || path.contains("predalien")
                    ) {
                        yield true;
                    }

                    if (
                        type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_OVOMORPHS)
                            || type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_CHESTBURSTERS)
                            || type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_ADOLESCENTS)
                            || path.contains("ovomorph")
                            || path.contains("chestburster")
                            || path.contains("adolescent")
                    ) {
                        yield false;
                    }

                    if (type.is(com.predator.common.registry.tag.PredatorEntityTypeTags.ALIEN_FACEHUGGERS) || path.contains("facehugger")) {
                        // Beneath notice until it targets the yautja or hits it. Self-defence only.
                        yield (potentialTarget instanceof Mob hugger && hugger.getTarget() != null && hugger.getTarget().is(yautja))
                            || (yautja.getLastAttacker() != null && yautja.getLastAttacker().is(potentialTarget));
                    }

                    // A fully chained queen (or empress/harbinger, see isFullyBound) is not a worthy hunt; it may be
                    // fought only if it
                    // strikes the yautja.
                    if (isFullyBound(potentialTarget)) {
                        yield yautja.getLastAttacker() != null && yautja.getLastAttacker().is(potentialTarget);
                    }

                    // Every adult caste: worthy prey on sight.
                    yield true;
                }

                if (potentialTarget.getType().is(com.predator.common.registry.tag.PredatorEntityTypeTags.HATED_ENEMIES)) {
                    yield true;
                }

                // Villagers and wandering traders (from any mod) are never prey on sight, even armed by mods like
                // Villager
                // Retaliation; fought only when they strike the yautja.
                if (potentialTarget instanceof net.minecraft.world.entity.npc.AbstractVillager) {
                    yield yautja.getLastAttacker() != null && yautja.getLastAttacker().is(potentialTarget);
                }

                if (potentialTarget instanceof Mob || potentialTarget instanceof Monster) {
                    yield potentialTarget.getMainHandItem().is(PredatorItemTags.HOSTILE_WEAPONS)
                        || (yautja.getLastAttacker() != null && yautja.getLastAttacker().is(potentialTarget));
                }

                yield yautja.getLastAttacker() != null && yautja.getLastAttacker().is(potentialTarget);
            }
        };
    }

    /** {@return whether this is a worshipper (any type in avp_predator:worshippers), which a yautja never attacks} */
    public static boolean isWorshipper(@NotNull LivingEntity entity) {
        return entity.getType().is(com.predator.common.registry.tag.PredatorEntityTypeTags.WORSHIPPERS)
            || entity instanceof com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
    }

    /** Per creature type: [getBindManager, isFullyBound], or an empty array for a type that cannot be chained. */
    private static final java.util.Map<Class<?>, java.lang.reflect.Method[]> BIND_LOOKUP = new java.util.concurrent.ConcurrentHashMap<>();

    private static final java.lang.reflect.Method[] NOT_BINDABLE = new java.lang.reflect.Method[0];

    /**
     * {@return whether this avp_alien creature is held by all four capture chains} Calls avp_alien's own
     * {@code getBindManager().isFullyBound()} on any creature that has one, so the two mods agree and new chainable
     * castes need no change here. Looked up by name once per type (no avp_alien dependency); any failure reads as "not
     * bound", so a renamed method never makes a yautja spare everything.
     */
    private static boolean isFullyBound(LivingEntity entity) {
        var methods = BIND_LOOKUP.computeIfAbsent(entity.getClass(), type -> {
            try {
                var getBindManager = type.getMethod("getBindManager");
                return new java.lang.reflect.Method[] { getBindManager, getBindManager.getReturnType().getMethod("isFullyBound") };
            } catch (ReflectiveOperationException | LinkageError ignored) {
                return NOT_BINDABLE;
            }
        });

        if (methods.length == 0) {
            return false;
        }

        try {
            var manager = methods[0].invoke(entity);
            return manager != null && Boolean.TRUE.equals(methods[1].invoke(manager));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private YautjaPredicates() {
        throw new UnsupportedOperationException();
    }
}
