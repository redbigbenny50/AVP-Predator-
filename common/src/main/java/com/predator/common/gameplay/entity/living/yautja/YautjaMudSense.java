package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.gameplay.effect.PredatorMud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Dec 1 - mud hides a player from the yautja themselves, not only from a mask's heat sight. [stated] "yautja lose track
 * of you if you are muddy they dont give up a fight if youre already engaged theres a timer before they give up", then:
 * "If you hit it while muddy it loses the effect for 10 seconds just like if you mud up it has 10 seconds to still hit
 * you. It loses you after no contact in 10 seconds while you have the mud effect and after 60 seconds it give up trying
 * to fight you". Hunters too, with the hunt waiting rather than ending ("Yes, but the hunt waits").
 * <ul>
 * <li>A muddy player a yautja is not fighting is never picked as a target: it does not see them.</li>
 * <li>CONTACT is either of them hitting the other. Each contact gives it {@link #LOSE_TICKS} of sight again. Mudding up
 * mid-fight counts as contact, so it has those ten seconds to land a hit.</li>
 * <li>{@link #LOSE_TICKS} with no contact and it loses track: it drops the target.</li>
 * <li>{@link #GIVE_UP_TICKS} with no contact and it gives up the fight: the grudge from being struck or aimed at
 * (YautjaProvocation) is forgotten, so when the mud wears off an unarmed player is left alone. Until then the grudge
 * stands, and the mud wearing off puts the player straight back in the fight.</li>
 * <li>A Hunter never gives up: the hunt waits for the mud to wear off (HuntDirector).</li>
 * </ul>
 * Asked from {@code YautjaPredicates.isValidTarget}, which every target sensor and the combat graph use, from
 * {@code YautjaAimSense} (it cannot feel a weapon held on it by someone it cannot see) and from the hunt director.
 * <p>
 * Server side. One entry per yautja fighting a muddy player, held weakly so a yautja that unloads or dies takes its
 * entry with it.
 * </p>
 */
public final class YautjaMudSense {

    /** No contact for this long and it loses track of a muddy player. 10 seconds. */
    public static final int LOSE_TICKS = 200;

    /** No contact for this long and it gives up the fight. 60 seconds. */
    public static final int GIVE_UP_TICKS = 1200;

    /** A hit this recent counts as contact. */
    private static final int CONTACT_TICKS = 20;

    private record Track(
        UUID target,
        long lastContact
    ) {}

    private static final Map<Yautja, Track> TRACKS = new WeakHashMap<>();

    private YautjaMudSense() {}

    /** {@return whether mud has hidden this target from this yautja} Never true on the client or for non-players. */
    public static boolean hidden(Yautja yautja, LivingEntity target) {
        if (yautja.level().isClientSide || !(target instanceof Player player)) {
            return false;
        }

        var track = TRACKS.get(yautja);
        var ours = track != null && track.target().equals(player.getUUID());

        if (!PredatorMud.isMuddy(player)) {
            if (ours) {
                TRACKS.remove(yautja);
            }

            return false;
        }

        var now = yautja.level().getGameTime();

        if (inContact(yautja, player)) {
            TRACKS.put(yautja, new Track(player.getUUID(), now));
            return false;
        }

        if (!ours) {
            // Mudded up mid-fight: it has the ten seconds to land a hit.
            if (yautja.getTarget() == player) {
                TRACKS.put(yautja, new Track(player.getUUID(), now));
                return false;
            }

            return true;
        }

        var since = now - track.lastContact();

        if (since < LOSE_TICKS) {
            return false;
        }

        if (since >= GIVE_UP_TICKS && !player.getUUID().equals(yautja.getHuntedPlayer())) {
            TRACKS.remove(yautja);
            YautjaProvocation.forget(yautja, player);
        }

        return true;
    }

    /** Either of them hit the other just now. */
    private static boolean inContact(Yautja yautja, Player player) {
        var struckIt = yautja.getLastHurtByMob() == player
            && yautja.tickCount - yautja.getLastHurtByMobTimestamp() < CONTACT_TICKS;
        var struckYou = player.getLastHurtByMob() == yautja
            && player.tickCount - player.getLastHurtByMobTimestamp() < CONTACT_TICKS;
        return struckIt || struckYou;
    }
}
