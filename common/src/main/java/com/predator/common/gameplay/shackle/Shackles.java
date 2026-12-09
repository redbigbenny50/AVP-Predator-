package com.predator.common.gameplay.shackle;

import com.predator.Predator;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaHealing;
import com.predator.common.gameplay.net.PredatorNet;
import com.predator.common.network.packet.S2CShackleStatePayload;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Veritanium Shackles: bind a mob (not a player, nothing praetorian-sized or too small) so it cannot move or attack,
 * then lead it with a lead, cord or chain. Sneak-right-click with an empty hand frees it and returns the shackles.
 * Yautja rules live in PredatorCaptureRules. Holds like the net: serverAiStep cancelled and the GOAP agent off, state
 * in the mob's own NBT.
 */
public final class Shackles {

    /** Taller than this is praetorian size: the praetorian and predalien are 3.98. */
    public static final float TOO_TALL = 3.9F;

    /** Wider than this is royal size (a queen is 2.6). The crusher is refused by tag. */
    public static final float TOO_WIDE = 2.5F;

    /** Shorter than this is too small (a chicken is 0.7); a wolf (0.85) and a pig (0.9) can still be bound. */
    public static final float TOO_SHORT = 0.75F;

    /**
     * A mob no wider than {@link #TOO_SLIM} and shorter than {@link #SLIM_TOO_SHORT} is also too small: bats, parrots
     * and vexes are tall enough to pass the height check alone.
     */
    public static final float TOO_SLIM = 0.5F;

    public static final float SLIM_TOO_SHORT = 1.0F;

    /** Client side: the entity ids the server has said are bound (drawn and kept from walking). */
    private static final Set<Integer> CLIENT_SHACKLED = ConcurrentHashMap.newKeySet();

    private Shackles() {}

    /** {@return whether this entity is bound} On the client, as the server last said. */
    public static boolean isShackled(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }

        if (entity.level().isClientSide) {
            return CLIENT_SHACKLED.contains(entity.getId());
        }

        return entity instanceof ShackledMob shackled && shackled.avp_predator$isShackled();
    }

    public static boolean isShackledOnClient(int entityId) {
        return CLIENT_SHACKLED.contains(entityId);
    }

    public static void setOnClient(int entityId, boolean shackled) {
        if (shackled) {
            CLIENT_SHACKLED.add(entityId);
        } else {
            CLIENT_SHACKLED.remove(entityId);
        }
    }

    /** Entity ids are per session and reused: forget them all on leaving a world. */
    public static void clearClient() {
        CLIENT_SHACKLED.clear();
    }

    /**
     * Right-click on a mob. {@return the result, or null to let the click go on as usual} Runs before the mob's own
     * interaction (a villager's trade screen, a wolf sitting), so the shackles work on every mob.
     */
    public static @Nullable InteractionResult interact(Mob mob, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        var client = mob.level().isClientSide;

        // Freeing: sneak and right-click with an empty main hand.
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && player.isSecondaryUseActive() && isShackled(mob)) {
            if (!client) {
                release(mob, player);
            }

            return InteractionResult.sidedSuccess(client);
        }

        if (!stack.is(PredatorItems.VERITANIUM_SHACKLES.get()) || isShackled(mob)) {
            return null;
        }

        if (client) {
            // The server decides; this only keeps the click from also opening a trade screen or the like.
            return InteractionResult.SUCCESS;
        }

        var refusal = refusal(mob);

        if (refusal != null) {
            player.displayClientMessage(Component.translatable(refusal), true);
            return InteractionResult.FAIL;
        }

        bind(mob);

        // Shackling a yautja counts as capturing one.
        if (mob instanceof Yautja yautja && player instanceof ServerPlayer serverPlayer) {
            com.predator.common.gameplay.clan.ClanRepEvents.onYautjaCaptured(serverPlayer, yautja);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResult.CONSUME;
    }

    /** {@return the message key saying why this mob cannot be bound, or null when it can} */
    private static @Nullable String refusal(Mob mob) {
        if (
            mob.getBbHeight() >= TOO_TALL
                || mob.getBbWidth() >= TOO_WIDE
                || mob.getType().is(PredatorEntityTypeTags.SHACKLE_TOO_LARGE)
                || mob.getType().is(PredatorEntityTypeTags.NET_IMMUNE)
        ) {
            return "message.avp_predator.shackles.too_large";
        }

        if (mob.getType().is(BOSSES)) {
            return "message.avp_predator.shackles.too_large";
        }

        // Too small: small mobs, babies, and the small xeno stages (by tag).
        var slim = mob.getBbWidth() <= TOO_SLIM && mob.getBbHeight() < SLIM_TOO_SHORT;

        if (
            mob.getBbHeight() < TOO_SHORT || slim || mob.isBaby() || mob.getType().is(PredatorEntityTypeTags.SHACKLE_TOO_SMALL)
        ) {
            return "message.avp_predator.shackles.too_small";
        }

        // Event mobs: binding one would stall an arena round or challenge, and a death squad yautja leaves with its
        // hunt.
        if (
            com.predator.common.gameplay.arena.ArenaFights.isArenaMob(mob)
                || mob.getTags().contains(com.predator.common.gameplay.challenge.YoungbloodChallenge.MEMBER_TAG)
                || mob.getTags().contains(com.predator.common.gameplay.hunt.HuntDirector.DEATH_SQUAD_TAG)
        ) {
            return "message.avp_predator.shackles.event";
        }

        // The yautja rule (and any other mod's capture rules), shared with the chain, cord and lead.
        return com.blib.api.common.capture.v1.CaptureRules.denial(mob, com.blib.api.common.capture.v1.CaptureRules.TOOL_SHACKLES);
    }

    /** Modded bosses, by the shared {@code c:bosses} tag (the vanilla ones are in the net-immune tag). */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> BOSSES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ENTITY_TYPE,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    public static void bind(Mob mob) {
        mob.getNavigation().stop();
        calmCreeper(mob);
        // Let go of whatever it carries (a host, a rider), or it never would.
        mob.ejectPassengers();
        mob.setTarget(null);
        mob.setAggressive(false);
        mob.xxa = 0.0F;
        mob.yya = 0.0F;
        mob.zza = 0.0F;
        mob.setSpeed(0.0F);
        setGoapEnabled(mob, false);
        ((ShackledMob) mob).avp_predator$setShackled(true);
        // Never despawns from now on, even after release: the flag is saved with the mob and nothing clears it.
        mob.setPersistenceRequired();

        // A shackled yautja is disarmed: its weapons and shoulder caster are gone for good.
        if (mob instanceof Yautja yautja) {
            yautja.disarm();
        }
        mob.level().playSound(null, mob.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        broadcast(mob, true);
    }

    /** Frees the mob and hands the shackles back (into the inventory, or dropped when it is full). */
    public static void release(Mob mob, @Nullable Player player) {
        if (!(mob instanceof ShackledMob shackled) || !shackled.avp_predator$isShackled()) {
            return;
        }

        shackled.avp_predator$setShackled(false);

        // The net switches the same agent off: only give the mob its mind back if no net still holds it.
        if (!PredatorNet.isNetted(mob)) {
            setGoapEnabled(mob, true);
        }

        var shackles = new ItemStack(PredatorItems.VERITANIUM_SHACKLES.get());

        if (player == null || !player.getInventory().add(shackles)) {
            mob.spawnAtLocation(shackles);
        }

        mob.level().playSound(null, mob.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        broadcast(mob, false);
    }

    /** A bound mob that dies drops its shackles, so the uncraftable item is never lost to a kill. */
    public static void onDeathDrops(Mob mob) {
        if (mob instanceof ShackledMob shackled && shackled.avp_predator$isShackled()) {
            shackled.avp_predator$setShackled(false);
            mob.spawnAtLocation(new ItemStack(PredatorItems.VERITANIUM_SHACKLES.get()));
            broadcast(mob, false);
        }
    }

    /*
     * No drop on discard: molts, Carry On and avp_human's captures discard a mob but restore it still bound, so a drop
     * would duplicate the shackles. Mobs that can vanish without their NBT are refused at binding.
     */

    /**
     * Holds a bound mob still: its GOAP agent off (BLib does not save that switch), a creeper's fuse let down unless it
     * was lit by hand. {@return whether the agent is held, or there is none} - false while the agent is not built yet.
     */
    public static boolean holdAgent(Mob mob) {
        calmCreeper(mob);

        if (mob instanceof com.blib.api.common.goap.v1.GOAPUser<?> user) {
            var agent = user.blib$getGOAPAgentOrNull();

            if (agent == null) {
                return false;
            }

            agent.setEnabled(false);
        }

        return true;
    }

    /**
     * A creeper's fuse runs in tick, not a goal, so one bound mid-swell would still go off. Let down, unless a player
     * lit it with flint and steel.
     */
    public static void calmCreeper(Mob mob) {
        if (mob instanceof net.minecraft.world.entity.monster.Creeper creeper && !creeper.isIgnited() && creeper.getSwellDir() > 0) {
            creeper.setSwellDir(-1);
        }
    }

    /** A bound mob that turns into another (a villager struck by lightning, a cured zombie) stays bound. */
    public static void onConverted(Mob from, @Nullable Mob to) {
        if (to != null && isShackled(from)) {
            ((ShackledMob) from).avp_predator$setShackled(false);
            bind(to);
        }
    }

    /**
     * Once a second, a bound yautja may use its own healing items, since its goals (which would do it) are held. Its
     * armour never comes back.
     */
    public static void tickBoundYautja(Yautja yautja) {
        if (yautja.level() instanceof ServerLevel level && yautja.tickCount % 20 == 0 && YautjaHealing.wantsToHeal(yautja)) {
            YautjaHealing.useOne(level, yautja);
        }
    }

    /** {@return whether a yautja's own reactions (dodge, climb, leap) may run this tick} Not while bound. */
    public static boolean yautjaActs(Yautja yautja) {
        if (!isShackled(yautja)) {
            return true;
        }

        tickBoundYautja(yautja);
        return false;
    }

    /** BLib runs its GOAP agent from LivingEntity.tick, not serverAiStep, so the agent is switched off as well. */
    private static void setGoapEnabled(Mob mob, boolean enabled) {
        if (mob instanceof com.blib.api.common.goap.v1.GOAPUser<?> user) {
            var agent = user.blib$getGOAPAgentOrNull();

            if (agent != null) {
                agent.setEnabled(enabled);
            }
        }
    }

    /** Hands a player who has just started seeing a bound mob its state, or it would be drawn unbound. */
    public static void onStartTracking(Entity tracked, Player observer) {
        if (observer instanceof ServerPlayer player && isShackled(tracked)) {
            Predator.MOD.networking().sendToClient(player, new S2CShackleStatePayload(tracked.getId(), true));
        }
    }

    private static void broadcast(Mob mob, boolean shackled) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }

        for (var player : level.players()) {
            Predator.MOD.networking().sendToClient(player, new S2CShackleStatePayload(mob.getId(), shackled));
        }
    }
}
