package com.predator.client.shouldercaster;

import com.predator.client.sound.CasterChargeLoopSounds;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import com.predator.common.network.packet.S2CShoulderCasterPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Nov 18 - what every client knows about every shoulder caster in view: OTHER players' charge and target, from the
 * server, and where each muzzle was drawn this frame.
 * <p>
 * The local player's own target is {@link ShoulderCasterClient}'s - it is the one choosing it - so the lasers and the
 * reticle read it from there, with no round trip.
 */
public final class ShoulderCasterState {

    private record Remote(
        boolean charging,
        int targetId,
        boolean locked,
        long targetSince
    ) {}

    private record Muzzle(
        Vec3 position,
        long frame
    ) {}

    private static final Map<Integer, Remote> REMOTE = new HashMap<>();

    private static final Map<Integer, Muzzle> MUZZLES = new HashMap<>();

    private static long frame;

    private static boolean inLevel;

    private static boolean levelDrawn;

    private ShoulderCasterState() {
        throw new UnsupportedOperationException();
    }

    /**
     * A shooter's charge and target arrived.
     *
     * @param payload the state
     */
    public static void onPayload(S2CShoulderCasterPayload payload) {
        var minecraft = Minecraft.getInstance();

        if (minecraft.level == null) {
            return;
        }

        var before = REMOTE.get(payload.entityId());
        var since = before != null && before.targetId() == payload.targetId() ? before.targetSince() : minecraft.level.getGameTime();
        REMOTE.put(payload.entityId(), new Remote(payload.charging(), payload.targetId(), payload.locked(), since));

        // The hold loop, for everyone in earshot - only on a change, so a new target does not restart it.
        if (before == null || before.charging() != payload.charging()) {
            CasterChargeLoopSounds.onCharge(payload.entityId(), payload.charging(), payload.chargeTicks());
        }
    }

    /**
     * {@return a shooter's target entity id, or -1}
     *
     * @param player the shooter
     */
    public static int targetOf(Player player) {
        if (player == Minecraft.getInstance().player) {
            return ShoulderCasterClient.targetId();
        }

        var remote = REMOTE.get(player.getId());
        return remote != null ? remote.targetId() : -1;
    }

    /**
     * {@return how far a shooter's lock has closed, 0 to 1}
     *
     * @param player      the shooter
     * @param partialTick the frame's partial tick
     */
    public static float lockProgress(Player player, float partialTick) {
        if (player == Minecraft.getInstance().player) {
            return ShoulderCasterClient.lockProgress(partialTick);
        }

        var remote = REMOTE.get(player.getId());

        if (remote == null || remote.targetId() < 0) {
            return 0.0F;
        }

        if (remote.locked()) {
            return 1.0F;
        }

        // Another player's lock: only "locked or not" comes over the wire, so the closing is timed here from when the
        // target first appeared - held just short of closed until the server says it has.
        var level = Minecraft.getInstance().level;
        var elapsed = level != null ? level.getGameTime() - remote.targetSince() + partialTick : 0.0F;
        return Mth.clamp(elapsed / ShoulderCaster.LOCK_TICKS, 0.0F, 0.95F);
    }

    /** A new frame: muzzles recorded before this are stale, and the world is being drawn. */
    public static void beginFrame() {
        frame++;
        inLevel = true;
    }

    /** The world is drawn; whatever is drawn now (the inventory's player) is not in it. */
    public static void endFrame() {
        inLevel = false;
        levelDrawn = true;
    }

    /** {@return whether the world was drawn this frame - so the camera captured with it is this frame's} */
    public static boolean levelDrawnThisFrame() {
        return levelDrawn;
    }

    /** The frame is finished with the world's camera. */
    public static void consumeLevelDrawn() {
        levelDrawn = false;
    }

    /** {@return whether the world is being drawn - so a pose is the camera's} */
    public static boolean inLevel() {
        return inLevel;
    }

    /**
     * Where a muzzle was drawn this frame.
     *
     * @param entityId the shooter
     * @param position the muzzle in the world
     */
    public static void recordMuzzle(int entityId, Vec3 position) {
        MUZZLES.put(entityId, new Muzzle(position, frame));
    }

    /**
     * {@return a shooter's muzzle - where it was drawn this frame, or worked out from the body when it was not drawn
     * (first person, or out of view)}
     *
     * @param player      the shooter
     * @param partialTick the frame's partial tick
     */
    public static Vec3 muzzle(Player player, float partialTick) {
        var drawn = MUZZLES.get(player.getId());

        if (drawn != null && drawn.frame() == frame) {
            return drawn.position();
        }

        return ShoulderCaster.muzzle(
            player,
            player.getPosition(partialTick),
            Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot)
        );
    }

    /** Forgets everything - a new world. */
    public static void clear() {
        REMOTE.clear();
        MUZZLES.clear();
    }
}
