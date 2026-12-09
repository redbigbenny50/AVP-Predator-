package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.gameplay.effect.PredatorMud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Mud hides a player from yautja, not only from heat sight. A muddy player it is not fighting is never targeted.
 * Contact (either hitting the other, or mudding up mid-fight) gives it {@link #LOSE_TICKS} of sight; after that it
 * drops the target, and after {@link #GIVE_UP_TICKS} without contact it forgets its grudge (YautjaProvocation). A
 * Hunter never gives up: the hunt waits for the mud to wear off. Server side; entries are held weakly per yautja.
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
