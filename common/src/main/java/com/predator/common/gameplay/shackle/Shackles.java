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
 * Nov 29 - Veritanium Shackles: bind a creature so it cannot act, and lead it home.
 * <h2>His rulings</h2>
 * <ul>
 * <li>"binds an enemy that cant break out"; "you can attach a lead to a bound enemy and they will follow you" (a lead,
 * a capture cord or a capture chain); "they dont move on their own"; bound mobs "cant attack".</li>
 * <li>Right-click a creature with the shackles. Players cannot be bound. A bound mob never despawns and can still be
 * hurt and killed.</li>
 * <li>"anything praetorian size is too large for the shackle": "This creature is too large to bind."</li>
 * <li>"you get shackles back", freed by "shift right click with an empty hand"; "shackles are uncraftable".</li>
 * <li>Yautja: "only non-hunters and you must weaken them ... ie breaking off all their armor" - "this yautja cannot be
 * caught" for a Hunter, "this yautja hasnt been weakened" otherwise. A bound yautja "can heal but it cannot regain its
 * armor". Nov 30 - the yautja rule now lives in BLib's capture rules (see PredatorCaptureRules): only the shackles
 * catch a yautja, at 15% health or under (only boots left) or frozen solid at any health; never a Hunter or a Champion.
 * A lead, cord or chain can then be put on a shackled yautja to move it.</li>
 * </ul>
 * <h2>How it holds</h2> The net's own pattern (MixinMob_NettedHold, verified there): serverAiStep is cancelled -
 * sensing, targets, goals, attacks - and BLib's GOAP agent is switched off, but the body stays in vanilla's movement,
 * so a lead or chain still pulls it. The state lives on the mob's own NBT and tick: a pen of bound mobs costs nothing
 * extra, and nothing is lost on unload or restart.
 */
public final class Shackles {

    /** Taller than this is praetorian size: the praetorian and predalien are 3.98. */
    public static final float TOO_TALL = 3.9F;

    /** Wider than this is royal size (a queen is 2.6). The crusher is refused by tag: [stated] "a quad prae". */
    public static final float TOO_WIDE = 2.5F;

    /**
     * Nov 29 - [stated] small mobs are "too small": shorter than this (a chicken is 0.7) is refused, which also takes
     * in cats, foxes, rabbits, bees, frogs, axolotls, fish, silverfish and endermites. A wolf (0.85) and a pig (0.9)
     * can still be bound.
     */
    public static final float TOO_SHORT = 0.75F;

    /**
     * Dec 6 - tester: "you can bind a bat and parrot". Height alone let them through: a bat and a parrot are small but
     * their boxes are 0.9 tall (and only 0.5 wide), over the line above - this note used to list them as refused,
     * wrongly. A mob no wider than {@link #TOO_SLIM} and shorter than {@link #SLIM_TOO_SHORT} is too small as well: the
     * bat, the parrot and the vex (0.4 x 0.8). Nothing a block or more tall is caught by it.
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

        // Nov 29 - shackling a yautja "counts as capturing one": -100 with its clan.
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

        // Nov 29 - [stated] "this beast is too small": small mobs, babies, and the small xeno stages (by tag).
        var slim = mob.getBbWidth() <= TOO_SLIM && mob.getBbHeight() < SLIM_TOO_SHORT;

        if (
            mob.getBbHeight() < TOO_SHORT || slim || mob.isBaby() || mob.getType().is(PredatorEntityTypeTags.SHACKLE_TOO_SMALL)
        ) {
            return "message.avp_predator.shackles.too_small";
        }

        // Nov 29 - mobs that belong to an event: binding one would hold up an arena round or a challenge forever, and
        // a death squad yautja leaves with its hunt (taking the shackles with it).
        if (
            com.predator.common.gameplay.arena.ArenaFights.isArenaMob(mob)
                || mob.getTags().contains(com.predator.common.gameplay.challenge.YoungbloodChallenge.MEMBER_TAG)
                || mob.getTags().contains(com.predator.common.gameplay.hunt.HuntDirector.DEATH_SQUAD_TAG)
        ) {
            return "message.avp_predator.shackles.event";
        }

        // Nov 30 - the yautja rule (and any other mod's capture rules), shared with the chain, cord and lead.
        return com.blib.api.common.capture.v1.CaptureRules.denial(mob, com.blib.api.common.capture.v1.CaptureRules.TOOL_SHACKLES);
    }

    /** Nov 29 - modded bosses, by the shared {@code c:bosses} tag (the vanilla ones are in the net-immune tag). */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> BOSSES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ENTITY_TYPE,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    public static void bind(Mob mob) {
        mob.getNavigation().stop();
        calmCreeper(mob);
        // Nov 29 - whatever it was carrying is let go: a xeno carrying off a host, a spider's skeleton rider. Held
        // still for good, it would otherwise never set them down.
        mob.ejectPassengers();
        mob.setTarget(null);
        mob.setAggressive(false);
        mob.xxa = 0.0F;
        mob.yya = 0.0F;
        mob.zza = 0.0F;
        mob.setSpeed(0.0F);
        setGoapEnabled(mob, false);
        ((ShackledMob) mob).avp_predator$setShackled(true);
        // Someone's prisoner now: it must never wander off or despawn. Dec 2 - [stated] "Shackled preds gain
        // persistence
        // if they dont already do, even when released from the shackle": this flag is saved with the mob and nothing
        // clears it, so it holds after release too (and a yautja never despawns by distance anyway).
        mob.setPersistenceRequired();

        // Dec 2 - [stated] "a yautja once shackled is disarmed": its weapons and shoulder caster are gone for good.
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
     * Nov 29 - ⚠ NO DROP ON DISCARD. Checked and ruled out: avp_alien's molts (EntityTransitionUtil), Carry On and
     * avp_human's captures all save a mob's NBT and then discard it - the restored mob is still bound (AvpShackled is
     * in that NBT), so dropping the shackles on discard would duplicate them. The ways a bound mob could be discarded
     * WITHOUT its NBT being kept - a Hunter or death squad leaving, an event clearing up - are refused at binding.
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
     * ⚠ A creeper's swelling is not a goal: SwellGoal only sets the direction, and the fuse itself runs in tick, so a
     * creeper bound mid-swell would still go off. Let down - unless a player lit it with flint and steel.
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
     * Once a second for a bound yautja: [stated] "it can heal" - with its own healing items, which a bound yautja would
     * otherwise never use (healing is one of its goals, and goals are what is held). Its armour stays as it is: nothing
     * in the yautja ever puts a lost piece back.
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
