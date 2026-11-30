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
 * Nov 29 - running from a yautja (the team doc's ruling of Nov 28).
 * <ul>
 * <li>"its for only you innitiating it and then running": a player who attacks a yautja that was ignoring them, or
 * fighting something else, and then gets away loses 150 with its clan.</li>
 * <li>"If it innitiates the attack it deems you worthy and if you run and lose it then you lose the lower amount": 50,
 * and "the running from a pred should only count if you escape".</li>
 * <li>"the rep loss is only waived if the yautja started it" and you got away in mud.</li>
 * </ul>
 * Getting away means getting further than the yautja's own escape distance (YautjaProvocation: 64 blocks) or out of its
 * dimension. A player who logs off, dies or kills it has not fled. Hunters (the hunt has its own rules), arena and
 * Youngblood Challenge yautja are not counted. Checked once a second from the yautja's own tick; nothing is kept for a
 * yautja nobody is fighting.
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
        // Nov 29 - a death squad is part of a hunt, like its Hunter: surviving it is not running from a fight.
        return !yautja.isHunter() && !ArenaFights.isArenaMob(yautja) && !yautja.getTags().contains(YoungbloodChallenge.MEMBER_TAG)
            && !yautja.getTags().contains(com.predator.common.gameplay.hunt.HuntDirector.DEATH_SQUAD_TAG);
    }
}
