package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.PredatorResources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public class PredatorSoundEvents {

    private static final BLibRegistry<SoundEvent> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.SOUND_EVENT);

    public static final BLibHolder<SoundEvent> ITEM_ARMOR_EQUIP_VERITANIUM = create("item.armor.equip_veritanium");

    public static final BLibHolder<SoundEvent> JUKEBOX_SOUNDS_PREDATOR_MUSIC_1 = create("jukebox_sounds.predator_music_1");

    /** Plays locally when the helmet's vision mode is cycled. Client-only. */
    public static final BLibHolder<SoundEvent> VISION_SWAP = create("vision.vision_swap");

    /**
     * One beep per countdown step, pitched up per panel column (see GauntletSelfDestruct), so the sequence rises as the
     * panels burn down.
     */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_COUNTDOWN = create("gauntlet.destruct_countdown");

    /** The wrist gauntlet's door opening as the GUI opens. */
    public static final BLibHolder<SoundEvent> GAUNTLET_OPEN = create("gauntlet.open");

    /** The door closing as the GUI closes. */
    public static final BLibHolder<SoundEvent> GAUNTLET_CLOSE = create("gauntlet.close");

    /**
     * The chain firing out. Deploy and retract are separate clips so the audio fits a grapple of any length: deploy on
     * launch, retract on release. Named "grapple" so they can follow the grapple if it moves to the gauntlet.
     */
    public static final BLibHolder<SoundEvent> GRAPPLE_CHAIN_DEPLOY = create("grapple.chain_deploy");

    /**
     * The shuriken being wound up, played at the start of the one-second draw so it covers the whole wind-up.
     */
    public static final BLibHolder<SoundEvent> SHURIKEN_CHARGE = create("shuriken.charge");

    /**
     * The shuriken reaching full charge. A separate clip, so it plays only when the charge completes, not on an early
     * release.
     */
    public static final BLibHolder<SoundEvent> SHURIKEN_CHARGE_END = create("shuriken.charge_end");

    /** The plasma bow, brought out. */
    public static final BLibHolder<SoundEvent> PLASMA_BOW_EQUIP = create("plasma_bow.equip");

    /** Drawing it back. Plays once, as the draw begins. */
    public static final BLibHolder<SoundEvent> PLASMA_BOW_DRAW = create("plasma_bow.draw");

    /**
     * The charge held at full draw, looped. sounds.json lists the clip three times at 0.92, 1.00 and 1.09 pitch, and
     * one is picked each time the loop starts; the pitch stays fixed for a hold.
     */
    public static final BLibHolder<SoundEvent> PLASMA_BOW_HOLD = create("plasma_bow.hold");

    /** Loosing a bolt. */
    public static final BLibHolder<SoundEvent> PLASMA_BOW_FIRE = create("plasma_bow.fire");

    /** The bolt bursting on whatever it met. */
    public static final BLibHolder<SoundEvent> PLASMA_BOW_HIT = create("plasma_bow.hit");

    /** The shuriken, brought out. */
    public static final BLibHolder<SoundEvent> SHURIKEN_EQUIP = create("shuriken.equip");

    /** The shuriken, thrown. No flight loop: its flight is near-instant. */
    public static final BLibHolder<SoundEvent> SHURIKEN_THROW = create("shuriken.throw");

    /** The disc striking a block: the fallback when the material is not one of the three below. */
    public static final BLibHolder<SoundEvent> SMART_DISC_HIT_GENERAL = create("smart_disc.hit_general");

    /** The disc striking wood: anything with vanilla's wood sound type. */
    public static final BLibHolder<SoundEvent> SMART_DISC_HIT_WOOD = create("smart_disc.hit_wood");

    /** The disc striking metal: iron, copper, netherite, chains. */
    public static final BLibHolder<SoundEvent> SMART_DISC_HIT_METAL = create("smart_disc.hit_metal");

    /** The disc striking stone or ore, deepslate included. */
    public static final BLibHolder<SoundEvent> SMART_DISC_HIT_STONE = create("smart_disc.hit_stone");

    /** The disc biting a living thing. */
    public static final BLibHolder<SoundEvent> SMART_DISC_HIT_ENTITY = create("smart_disc.hit_entity");

    /** The smart disc, brought out. */
    public static final BLibHolder<SoundEvent> SMART_DISC_EQUIP = create("smart_disc.equip");

    /** The smart disc, thrown. */
    public static final BLibHolder<SoundEvent> SMART_DISC_THROW = create("smart_disc.throw");

    /**
     * The disc in flight, looped client-side from the entity (SmartDiscSoundInstance) so it can stop when the disc
     * comes home or is caught.
     */
    public static final BLibHolder<SoundEvent> SMART_DISC_LOOP = create("smart_disc.loop");

    /** The disc coming home. */
    public static final BLibHolder<SoundEvent> SMART_DISC_RETURN = create("smart_disc.return");

    /** The lash extending, on the click. */
    public static final BLibHolder<SoundEvent> WHIP_ATTACK = create("whip.attack");

    /** The tip cracking at full extension, with the sparks. */
    public static final BLibHolder<SoundEvent> WHIP_CRACK = create("whip.crack");

    /** The whip coiling in the hand: on equip, and when a whip attack ends. */
    public static final BLibHolder<SoundEvent> WHIP_EQUIP = create("whip.equip");

    /** The chain winding back in, played when the grapple ends, however long it lasted. */
    public static final BLibHolder<SoundEvent> GRAPPLE_CHAIN_RETRACT = create("grapple.chain_retract");

    /** The gauntlet fires a veritanium dart. */
    public static final BLibHolder<SoundEvent> GAUNTLET_DART = create("gauntlet.dart");

    /** The gauntlet fires a fire pellet. */
    public static final BLibHolder<SoundEvent> GAUNTLET_PELLET = create("gauntlet.pellet");

    /** The gauntlet launches a net. */
    public static final BLibHolder<SoundEvent> GAUNTLET_NET = create("gauntlet.net");

    /** Trigger pulled with no ammunition of the selected kind. */
    public static final BLibHolder<SoundEvent> GAUNTLET_EMPTY = create("gauntlet.empty");

    /** A net closing on a mob. */
    public static final BLibHolder<SoundEvent> PROJECTILE_NET_CATCH = create("projectile.net_catch");

    /** A fire pellet striking something. */
    public static final BLibHolder<SoundEvent> PROJECTILE_PELLET_HIT = create("projectile.pellet_hit");

    /** All four arming panels reach 9. */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_ARMED = create("gauntlet.destruct_armed");

    /** Arming cancelled from the worn GUI, and a successful disarm of a placed one. */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_ARMED_CANCEL = create("gauntlet.destruct_armed_cancel");

    /** A panel click on the disarm screen. */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_DISARM_BUTTON = create("gauntlet.destruct_disarm_button");

    /** A disarm panel that just matched the code above it. */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_DISARM_CONFIRM = create("gauntlet.destruct_disarm_button_confirm");

    /** Cloak engaging. */
    public static final BLibHolder<SoundEvent> CLOAK_ON = create("cloak.cloak_on");

    /** Cloak dropping, whether switched off, broken by damage, or shorted out by water. */
    public static final BLibHolder<SoundEvent> CLOAK_OFF = create("cloak.cloak_off");

    /** Looping electrical crackle while water is shorting an engaged cloak out. */
    public static final BLibHolder<SoundEvent> CLOAK_WET_LOOP = create("cloak.cloak_wet_loop");

    /** The caster swinging up off the back. */
    public static final BLibHolder<SoundEvent> CASTER_DEPLOY = create("caster.caster_deploy");

    /** The two-second charge whine, started once as the charge begins. */
    public static final BLibHolder<SoundEvent> CASTER_CHARGE = create("caster.caster_charge");

    /** The bolt leaving. */
    public static final BLibHolder<SoundEvent> CASTER_FIRE = create("caster.caster_fire");

    // The hand caster's own events, pointed in sounds.json at the plasma caster's sounds as placeholders; replacing
    // them only needs sounds.json.
    public static final BLibHolder<SoundEvent> HAND_CASTER_CHARGE = create("hand_caster.charge");

    public static final BLibHolder<SoundEvent> HAND_CASTER_FIRE = create("hand_caster.fire");

    public static final BLibHolder<SoundEvent> HAND_CASTER_RELOAD = create("hand_caster.reload");

    /** The unmasked roar. Plays once when the mask breaks. */
    public static final BLibHolder<SoundEvent> YAUTJA_ROAR = create("yautja.roar");

    /** The shoulder caster folding away: the laser initiation recording reversed (CASTER_DEPLOY plays it forwards). */
    public static final BLibHolder<SoundEvent> CASTER_RETRACT = create("caster.caster_retract");

    /**
     * The shoulder caster swinging up when selected: a short servo whir (caster/servo_raise), about the length of the
     * swing-up clip. Swapping the recording is a sounds.json change only.
     */
    public static final BLibHolder<SoundEvent> SHOULDER_CASTER_EQUIP = create("shoulder_caster.equip");

    /** The shoulder caster folding back down when deselected (caster/servo_lower). */
    public static final BLibHolder<SoundEvent> SHOULDER_CASTER_STOW = create("shoulder_caster.stow");

    /** The shoulder caster's lock closing on a target, heard by the shooter (caster/lock_on). */
    public static final BLibHolder<SoundEvent> SHOULDER_CASTER_LOCK = create("shoulder_caster.lock");

    /**
     * The lock closing in (caster/locking_on, about as long as the triangle takes), heard by the shooter and stopped if
     * the target is lost first.
     */
    public static final BLibHolder<SoundEvent> SHOULDER_CASTER_LOCKING = create("shoulder_caster.locking");

    /**
     * Plays with the rise when the shoulder caster is selected with the mask on (caster/laser_initiation), and when
     * targeting comes on with the caster already up.
     */
    public static final BLibHolder<SoundEvent> SHOULDER_CASTER_INITIATE = create("shoulder_caster.initiate");

    /**
     * The caster holding its charge: a seamless 4.2 s composite loop. CASTER_CHARGE is its first 2 s faded in. The hand
     * caster plays it client-side (CasterChargeLoopSounds) for as long as the button is held.
     */
    public static final BLibHolder<SoundEvent> CASTER_CHARGE_LOOP = create("caster.charge_loop");

    /** The smoke bomb a Hunter drops when it escapes near death, just before it warps away. Trimmed to 1.2 s. */
    public static final BLibHolder<SoundEvent> YAUTJA_SMOKE_BOMB = create("yautja.smoke_bomb");

    /**
     * The countdown for a 3-second fuse (trip mine once armed, sticky grenade once stuck), stretched to exactly 3.0 s
     * so the final tone ends on the detonation. If either fuse moves from 60 ticks, this no longer lines up.
     */
    public static final BLibHolder<SoundEvent> EXPLOSIVE_TIMER_BEEP = create("explosive.timer_beep");

    /**
     * The predator's clicking: heard by the hunted player alone during phase 1 and as they fall asleep under the
     * Hunter's Moon, and the yautja's ambient sound while it stalks (cloaked or with a target).
     */
    public static final BLibHolder<SoundEvent> YAUTJA_CLICK = create("yautja.click");

    /** The yautja's ambient sound when it is not stalking. */
    public static final BLibHolder<SoundEvent> YAUTJA_IDLE = create("yautja.idle");

    /** Climbing exertion: vaults, mantles, standing hops. See YautjaSounds. */
    public static final BLibHolder<SoundEvent> YAUTJA_CLIMB = create("yautja.climb");

    /** Long-jump exertion: the running leap and the fall-back leap. */
    public static final BLibHolder<SoundEvent> YAUTJA_LONG_JUMP = create("yautja.long_jump");

    /** Registered for a yautja charge move, but not played yet: there is no such move. */
    public static final BLibHolder<SoundEvent> YAUTJA_CHARGE = create("yautja.charge");

    /**
     * A non-Hunter yautja's death cry: four recordings at three pitches each in sounds.json. A Hunter has no cry; its
     * armed gauntlet's self-destruct laugh is its death.
     */
    public static final BLibHolder<SoundEvent> YAUTJA_DEATH = create("yautja.death");

    /** Taking damage: nine recordings at random (two double as death cries). */
    public static final BLibHolder<SoundEvent> YAUTJA_HURT = create("yautja.hurt");

    /** A weapon swing grunt. See YautjaSounds.attack. */
    public static final BLibHolder<SoundEvent> YAUTJA_ATTACK = create("yautja.attack");

    /** The battleaxe slam and a combo's finishing blow. See YautjaSounds.heavyAttack. */
    public static final BLibHolder<SoundEvent> YAUTJA_HEAVY_ATTACK = create("yautja.heavy_attack");

    /** The taunting laugh, one of four recordings at random. See YautjaTaunts. */
    public static final BLibHolder<SoundEvent> YAUTJA_TAUNT = create("yautja.taunt");

    /**
     * The self-destruct laugh, cut to the 20-second countdown, peaking just before the blast. Played client-side
     * (DestructLaughSounds) so it follows the gauntlet and fades out when disarmed. Streamed.
     */
    public static final BLibHolder<SoundEvent> GAUNTLET_DESTRUCT_LAUGH = create("gauntlet.destruct_laugh");

    /**
     * The skinned corpse: OPEN when its inventory is opened, HIT repeating while it is mined, BREAK (louder) when it
     * gives and when a corpse is placed. See SkinnedCorpseSoundType.
     */
    public static final BLibHolder<SoundEvent> CORPSE_OPEN = create("corpse.open");

    public static final BLibHolder<SoundEvent> CORPSE_HIT = create("corpse.hit");

    public static final BLibHolder<SoundEvent> CORPSE_BREAK = create("corpse.break");

    /**
     * The battleaxe: equip and put-away as a pair, and three strikes, one per swing of the yautja's combo (horizontal,
     * left diagonal, right diagonal); a player's hit picks any of the three. See BattleaxeSounds.
     */
    public static final BLibHolder<SoundEvent> BATTLEAXE_EQUIP = create("battleaxe.equip");

    public static final BLibHolder<SoundEvent> BATTLEAXE_PUTAWAY = create("battleaxe.putaway");

    public static final BLibHolder<SoundEvent> BATTLEAXE_STRIKE_HORIZONTAL = create("battleaxe.strike_horizontal");

    public static final BLibHolder<SoundEvent> BATTLEAXE_STRIKE_LEFT = create("battleaxe.strike_left");

    public static final BLibHolder<SoundEvent> BATTLEAXE_STRIKE_RIGHT = create("battleaxe.strike_right");

    /** The slam's downswing: strike 2 at 0.9 pitch (set in sounds.json), so it is heavier than a plain swing. */
    public static final BLibHolder<SoundEvent> BATTLEAXE_SLAM_SWING = create("battleaxe.slam_swing");

    /** The plasma sword ignite (taking it out) and shut-off (putting it away). See PlasmaSwordItem. */
    public static final BLibHolder<SoundEvent> PLASMA_SWORD_EQUIP = create("plasma_sword.equip");

    public static final BLibHolder<SoundEvent> PLASMA_SWORD_PUTAWAY = create("plasma_sword.putaway");

    /** The two plasma sword swings, separate so each can be timed to its own peak (PlasmaSwordItem). */
    public static final BLibHolder<SoundEvent> PLASMA_SWORD_ATTACK_1 = create("plasma_sword.attack1");

    public static final BLibHolder<SoundEvent> PLASMA_SWORD_ATTACK_2 = create("plasma_sword.attack2");

    /**
     * avp_human's freeze and ice-break sounds, played by the stand-in freeze (FreezeBridge) only when avp_human is not
     * installed; with it, avp_human's own copies play.
     */
    public static final BLibHolder<SoundEvent> STAND_IN_FREEZE_SOLID = create("freeze.freeze_solid");

    public static final BLibHolder<SoundEvent> STAND_IN_FROZEN_BREAK = create("freeze.frozen_break");

    private static BLibHolder<SoundEvent> create(String path) {
        return REGISTRY.createHolder(path, () -> SoundEvent.createVariableRangeEvent(PredatorResources.location(path)));
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
