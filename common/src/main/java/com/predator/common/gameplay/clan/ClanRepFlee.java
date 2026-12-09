package com.predator.common.gameplay.clan;

import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.challenge.YoungbloodChallenge;
import com.predator.common.gameplay.effect.PredatorMud;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaProvocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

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

    private record Fight(
        UUID player,
        boolean playerStarted
    ) {}

    /** Server thread only; entries die with the yautja. */
    private static final Map<Yautja, Fight> FIGHTS = new WeakHashMap<>();

    private ClanRepFlee() {}

    /** From Yautja.hurt, before the hit lands: the first blow says who started it. */
    public static void struckBy(Yautja yautja, Player player) {
        if (!counts(yautja) || player.isCreative() || player.isSpectator()) {
            return;
        }

        var fight = FIGHTS.get(yautja);

        if (fight == null || !fight.player().equals(player.getUUID())) {
            FIGHTS.put(yautja, new Fight(player.getUUID(), yautja.getTarget() != player));
        }
    }

    /** Once a second from the yautja's tick. */
    public static void tick(Yautja yautja) {
        if (!(yautja.level() instanceof ServerLevel level) || !counts(yautja)) {
            return;
        }

        var fight = FIGHTS.get(yautja);

        // The yautja came for a player first: it started this one.
        if (fight == null && yautja.getTarget() instanceof ServerPlayer target && !target.isCreative() && !target.isSpectator()) {
            fight = new Fight(target.getUUID(), false);
            FIGHTS.put(yautja, fight);
        }

        if (fight == null) {
            return;
        }

        var player = level.getServer().getPlayerList().getPlayer(fight.player());

        if (player == null || !player.isAlive()) {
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
