package com.predator.common.gameplay.clan;

import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.challenge.YoungbloodChallenge;
import com.predator.common.gameplay.effect.PredatorMud;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaProvocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Reputation lost for running from a yautja. A player who started the fight and gets away loses 150 with its clan; one
 * the yautja attacked first loses 50, waived if they got away in mud. Getting away means passing
 * {@code YautjaProvocation.ESCAPE_DISTANCE} (64 blocks) or leaving its dimension; logging off, dying or killing it is
 * not fleeing. Hunters, death squads, arena and Youngblood Challenge yautja do not count. Checked once a second from
 * the yautja's tick.
 */
public final class ClanRepFlee {

    public static final int STARTED_IT = -150;

    public static final int IT_STARTED = -50;

    /**
     * A fight ends quietly once neither side has touched or targeted the other for this long (a minute); walking away
     * after that is not running from a fight.
     */
    private static final long CONTACT_TIMEOUT_TICKS = 60L * 20L;

    private static final class Fight {

        private final UUID player;

        /**
         * The player object the fight began with. A player who dies and respawns (or relogs) comes back as a new object
         * under the same UUID and entity id, so this is how a death is told apart from running away when the
         * doImmediateRespawn game rule skips the death screen.
         */
        private final WeakReference<Player> body;

        private final boolean playerStarted;

        private long lastContactTick;

        private Fight(Player player, boolean playerStarted, long now) {
            this.player = player.getUUID();
            this.body = new WeakReference<>(player);
            this.playerStarted = playerStarted;
            this.lastContactTick = now;
        }

        UUID player() {
            return player;
        }

        boolean sameBody(Player other) {
            return body.get() == other;
        }

        boolean playerStarted() {
            return playerStarted;
        }
    }

    /** Server thread only; entries die with the yautja. */
    private static final Map<Yautja, Fight> FIGHTS = new WeakHashMap<>();

    private ClanRepFlee() {}

    /** From Yautja.hurt, before the hit lands: the first blow says who started it. */
    public static void struckBy(Yautja yautja, Player player) {
        if (!counts(yautja) || player.isCreative() || player.isSpectator()) {
            return;
        }

        var fight = FIGHTS.get(yautja);
        var now = yautja.level().getGameTime();

        if (fight == null || !fight.sameBody(player)) {
            FIGHTS.put(yautja, new Fight(player, yautja.getTarget() != player, now));
        } else {
            fight.lastContactTick = now;
        }
    }

    /** Once a second from the yautja's tick. */
    public static void tick(Yautja yautja) {
        if (!(yautja.level() instanceof ServerLevel level) || !counts(yautja)) {
            return;
        }

        var fight = FIGHTS.get(yautja);
        var now = level.getGameTime();

        // The yautja came for a player first: it started this one.
        if (fight == null && yautja.getTarget() instanceof ServerPlayer target && !target.isCreative() && !target.isSpectator()) {
            fight = new Fight(target, false, now);
            FIGHTS.put(yautja, fight);
        }

        if (fight == null) {
            return;
        }

        var player = level.getServer().getPlayerList().getPlayer(fight.player());

        // Dead, logged off, or already respawned/relogged as a new player object: none of these is fleeing.
        if (player == null || !player.isAlive() || !fight.sameBody(player)) {
            FIGHTS.remove(yautja);
            return;
        }

        // Still hunting the player, or just hit by them: the fight is live.
        if (
            yautja.getTarget() == player || player.getLastHurtByMob() == yautja && player.getLastHurtByMobTimestamp() > player.tickCount
                - 40
        ) {
            fight.lastContactTick = now;
        }

        // Nobody has touched or targeted anybody for a minute: the fight is over, and leaving is not fleeing.
        if (now - fight.lastContactTick > CONTACT_TIMEOUT_TICKS || now < fight.lastContactTick) {
            FIGHTS.remove(yautja);
            return;
        }

        var escaped = player.level() != yautja.level()
            || yautja.distanceToSqr(player) > YautjaProvocation.ESCAPE_DISTANCE * YautjaProvocation.ESCAPE_DISTANCE;

        if (!escaped) {
            return;
        }

        FIGHTS.remove(yautja);
        var clan = YautjaClan.of(yautja);

        if (fight.playerStarted()) {
            ClanReputation.change(player, clan, STARTED_IT, "ran from a fight you started");
        } else if (PredatorMud.remainingTicks(player) <= 0) {
            ClanReputation.change(player, clan, IT_STARTED, "escaped a yautja");
        }
    }

    private static boolean counts(Yautja yautja) {
        // A death squad is part of a hunt, like its Hunter: surviving it is not running from a fight.
        return !yautja.isHunter() && !ArenaFights.isArenaMob(yautja) && !yautja.getTags().contains(YoungbloodChallenge.MEMBER_TAG)
            && !yautja.getTags().contains(com.predator.common.gameplay.hunt.HuntDirector.DEATH_SQUAD_TAG);
    }
}
