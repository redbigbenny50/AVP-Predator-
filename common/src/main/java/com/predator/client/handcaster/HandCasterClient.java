package com.predator.client.handcaster;

import com.predator.Predator;
import com.predator.common.gameplay.item.HandCasterItem;
import com.predator.common.network.packet.C2SHandCasterPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The hand caster's trigger and the holder's own charge sparks. Holding attack sends PRESS, letting go sends RELEASE
 * with the muzzle position, and switching item, dying or opening a screen sends CANCEL.
 * <p>
 * The server shows the sparks to everyone else; the holder's are drawn here. Vanilla's left click is disabled while one
 * is held (MixinMinecraft_HandCaster).
 */
public final class HandCasterClient {

    /** The plasma caster's charge colour and sizes, matching its server-side sparks. */
    private static final DustParticleOptions CHARGE = new DustParticleOptions(new Vector3f(0.42F, 0.78F, 1.0F), 0.22F);

    private static final DustParticleOptions CHARGE_FULL = new DustParticleOptions(new Vector3f(0.42F, 0.78F, 1.0F), 0.32F);

    /** The crackle: tinted dust instead of {@code ELECTRIC_SPARK}, whose fixed white sprite cannot be coloured. */
    private static final DustParticleOptions SPARK = new DustParticleOptions(new Vector3f(0.62F, 0.88F, 1.0F), 0.16F);

    /** The bright core of a full charge: tinted dust instead of {@code END_ROD}, which is always white. */
    private static final DustParticleOptions CHARGE_CORE = new DustParticleOptions(new Vector3f(0.70F, 0.90F, 1.0F), 0.28F);

    private static final double SPREAD_START = 0.16D;

    private static final double SPREAD_END = 0.05D;

    /** The attack key went down while holding a caster and has not been released yet. */
    private static boolean charging;

    /** Charging for real: pressed with shots loaded and not on cooldown. An empty caster's press is a reload. */
    private static boolean sparkling;

    private static int chargeTicks;

    /**
     * Muzzle offset from the eye along the player's look basis: forward toward the crosshair, side toward the main arm,
     * up perpendicular to both. Tune these to move the sparks.
     */
    private static final double MUZZLE_FORWARD = 0.62D;

    private static final double MUZZLE_SIDE = 0.26D;

    private static final double MUZZLE_UP = -0.08D;

    private HandCasterClient() {
        throw new UnsupportedOperationException();
    }

    public static boolean isHolding(@Nullable Player player) {
        return player != null && player.getMainHandItem().getItem() instanceof HandCasterItem;
    }

    /**
     * No-op kept for {@code HandCasterItemRenderer}'s call. The muzzle comes from the look basis instead (see
     * {@code freshTip}); the bone-matrix tip was wrong at most yaws. Delete with the renderer's call.
     */
    public static void setBarrelTip(Vec3 tip) {
        // Intentionally empty.
    }

    /**
     * The muzzle's world position, built from the player's own look basis. Unlike the renderer's bone matrix it does
     * not drift with yaw, is the same in first and third person, and needs no per-frame report.
     */
    private static @Nullable Vec3 freshTip(Minecraft minecraft) {
        var player = minecraft.player;

        if (player == null || minecraft.level == null) {
            return null;
        }

        var look = player.getLookAngle();
        var flat = Math.sqrt(look.x * look.x + look.z * look.z);

        // Straight up or straight down leaves no horizontal direction to take a side vector from; fall back to the
        // body's facing so the muzzle stays put instead of snapping.
        var side = flat < 1.0E-4
            ? sideFromBodyYaw(player)
            : new Vec3(-look.z / flat, 0.0D, look.x / flat);

        var up = side.cross(look).normalize();
        var hand = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;

        return player.getEyePosition()
            .add(look.scale(MUZZLE_FORWARD))
            .add(side.scale(MUZZLE_SIDE * hand))
            .add(up.scale(MUZZLE_UP));
    }

    private static Vec3 sideFromBodyYaw(net.minecraft.world.entity.player.Player player) {
        var yaw = Math.toRadians(player.yBodyRot);

        return new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
    }

    public static void clientTick(Minecraft minecraft) {
        var player = minecraft.player;

        if (player == null) {
            charging = false;
            sparkling = false;

            return;
        }

        var holding = isHolding(player) && minecraft.screen == null && player.isAlive();
        var down = minecraft.options.keyAttack.isDown();

        if (!charging && holding && down) {
            charging = true;
            chargeTicks = 0;
            sparkling = HandCasterItem.shots(player.getMainHandItem()) > 0
                && !player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem());
            send(C2SHandCasterPayload.of(C2SHandCasterPayload.PRESS));

            return;
        }

        if (charging && (!holding || !down)) {
            charging = false;
            sparkling = false;

            var tip = freshTip(minecraft);

            if (holding && tip != null) {
                send(new C2SHandCasterPayload(C2SHandCasterPayload.RELEASE, true, tip.x, tip.y, tip.z));
            } else {
                send(C2SHandCasterPayload.of(holding ? C2SHandCasterPayload.RELEASE : C2SHandCasterPayload.CANCEL));
            }

            return;
        }

        if (charging && sparkling) {
            chargeTicks++;
            spawnChargeSparks(
                minecraft,
                Math.min(1.0F, (float) chargeTicks / HandCasterItem.chargeTicks(player.getMainHandItem(), player))
            );
        }
    }

    /** Charge sparks at the muzzle, tightening as the charge builds. */
    private static void spawnChargeSparks(Minecraft minecraft, float progress) {
        var tip = freshTip(minecraft);

        if (tip == null) {
            return;
        }

        spawnSparksAt(minecraft, tip, progress);
    }

    /**
     * The plasma caster's charge sparks at a point. Shared with the shoulder caster, whose muzzle is on the back.
     *
     * @param minecraft the client
     * @param tip       the barrel tip
     * @param progress  the charge, 0 to 1
     */
    public static void spawnSparksAt(Minecraft minecraft, Vec3 tip, float progress) {
        if (minecraft.level == null) {
            return;
        }

        var random = minecraft.level.getRandom();
        var spread = SPREAD_START - (SPREAD_START - SPREAD_END) * progress;
        var count = 1 + Math.round(progress * 2.0F);

        for (var i = 0; i < count; i++) {
            minecraft.level.addParticle(
                progress > 0.6F ? CHARGE_FULL : CHARGE,
                tip.x + random.nextGaussian() * spread,
                tip.y + random.nextGaussian() * spread,
                tip.z + random.nextGaussian() * spread,
                0.0D,
                0.0D,
                0.0D
            );
        }

        minecraft.level.addParticle(
            SPARK,
            tip.x + random.nextGaussian() * spread,
            tip.y + random.nextGaussian() * spread,
            tip.z + random.nextGaussian() * spread,
            0.0D,
            0.0D,
            0.0D
        );

        if (progress > 0.6F) {
            minecraft.level.addParticle(CHARGE_CORE, tip.x, tip.y, tip.z, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void send(C2SHandCasterPayload payload) {
        Predator.MOD.networking().sendToServer(payload);
    }
}
