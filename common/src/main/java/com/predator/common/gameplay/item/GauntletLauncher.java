package com.predator.common.gameplay.item;

import com.predator.common.gameplay.entity.projectile.FirePelletProjectile;
import com.predator.common.gameplay.entity.projectile.NetProjectile;
import com.predator.common.gameplay.entity.projectile.VeritaniumDartProjectile;
import com.predator.common.gameplay.item.gauntlet.GauntletAmmo;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.gameplay.whip.WhipGrapple;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Fires the selected ammunition type from a player's worn gauntlet (the yautja uses its own wrist attack). */
public final class GauntletLauncher {

    /** Ticks between shots, matching the yautja's own wrist cooldown. */
    public static final int COOLDOWN_TICKS = 20;

    /** The fire pellet's faster cadence, in ticks. */
    public static int PELLET_COOLDOWN_TICKS = 6;

    /** A fully charged arrow is 3.0. */
    public static float PELLET_SPEED = 3.0F;

    private static final float DART_SPEED = 2.6F;

    private static final float NET_SPEED = 1.4F;

    /**
     * Where a round leaves the gauntlet, relative to the eye, in blocks, so a shot does not flash through the camera.
     * SIDE is toward the gauntlet arm (sign applied per arm), DOWN below eye level, FORWARD ahead. Non-final for
     * tuning.
     */
    private static float MUZZLE_SIDE = 0.4F;

    private static float MUZZLE_DOWN = 0.6F;

    private static float MUZZLE_FORWARD = 0.5F;

    private GauntletLauncher() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether anything was fired} Fires the selected type (shift+right-click cycles it), not the first loaded
     * slot.
     */
    public static boolean fire(Level level, Player player, ItemStack gauntlet) {
        if (level.isClientSide) {
            return false;
        }

        var ammo = GauntletItem.selected(gauntlet);

        // The shoulder caster charges and fires through ShoulderCaster, never through here.
        if (ammo == GauntletAmmo.PLASMA_CASTER) {
            return false;
        }

        var contents = new GauntletContents(gauntlet);

        // Anything with no item (a future device entry) is denied rather than silently firing nothing.
        if (ammo.itemPath() == null) {
            deny(level, player, ammo);

            return false;
        }

        var slot = contents.firstSlotOf(ammo);

        if (slot < 0) {
            deny(level, player, ammo);

            return false;
        }

        if (!launch(level, player, ammo)) {
            return false;
        }

        // Non-consumable types (the chain whip) are devices, not rounds: firing leaves the magazine as it was.
        if (!ammo.consumable()) {
            player.getCooldowns().addCooldown(gauntlet.getItem(), COOLDOWN_TICKS);

            return true;
        }

        var round = contents.getItem(slot);

        round.shrink(1);
        contents.setItem(slot, round.isEmpty() ? ItemStack.EMPTY : round);

        player.getCooldowns().addCooldown(gauntlet.getItem(), ammo == GauntletAmmo.FIRE_PELLET ? PELLET_COOLDOWN_TICKS : COOLDOWN_TICKS);

        return true;
    }

    /**
     * Moves a freshly built projectile from the eye to the gauntlet's wrist, using the player's own look basis so it
     * stays on the gauntlet at any angle. The gauntlet arm is opposite the main arm. {@code shootFromRotation} only
     * sets velocity, so this can run after it.
     */
    private static void placeAtMuzzle(Player player, Projectile projectile) {
        var look = player.getViewVector(1.0F);
        var up = player.getUpVector(1.0F);
        var right = look.cross(up).normalize();
        var toGauntlet = GauntletItem.arm(player) == HumanoidArm.LEFT ? -1.0 : 1.0;
        var muzzle = player.getEyePosition()
            .add(look.scale(MUZZLE_FORWARD))
            .add(right.scale(MUZZLE_SIDE * toGauntlet))
            .subtract(new Vec3(0.0, MUZZLE_DOWN, 0.0));

        projectile.setPos(muzzle.x, muzzle.y, muzzle.z);
    }

    /** Tells the player why nothing fired, since the magazine cannot be seen without opening the GUI. */
    private static void deny(Level level, Player player, com.predator.common.gameplay.item.gauntlet.GauntletAmmo ammo) {
        player.displayClientMessage(
            net.minecraft.network.chat.Component.translatable(
                ammo.missingKey(),
                net.minecraft.network.chat.Component.translatable(ammo.nameKey())
            ),
            true
        );

        level.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            PredatorSoundEvents.GAUNTLET_EMPTY.get(),
            SoundSource.PLAYERS,
            1.0F,
            1.0F
        );
    }

    private static boolean launch(Level level, Player player, com.predator.common.gameplay.item.gauntlet.GauntletAmmo ammo) {
        return switch (ammo) {
            case DART -> {
                var dart = new VeritaniumDartProjectile(level, player);

                dart.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, DART_SPEED, 1.0F);
                placeAtMuzzle(player, dart);
                level.addFreshEntity(dart);
                level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    PredatorSoundEvents.GAUNTLET_DART.get(),
                    SoundSource.PLAYERS,
                    0.7F,
                    1.6F
                );

                yield true;
            }
            case FIRE_PELLET -> {
                var pellet = new FirePelletProjectile(level, player);

                pellet.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, PELLET_SPEED, 0.0F);
                placeAtMuzzle(player, pellet);
                level.addFreshEntity(pellet);
                level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    PredatorSoundEvents.GAUNTLET_PELLET.get(),
                    SoundSource.PLAYERS,
                    0.6F,
                    1.4F
                );

                yield true;
            }
            case CHAIN_WHIP -> {
                // A toggle: firing while already hooked lets go.
                if (WhipGrapple.isGrappling(player)) {
                    WhipGrapple.release(player);

                    yield true;
                }

                yield WhipGrapple.fire(level, player);
            }
            case PLASMA_SHURIKEN -> {
                var shuriken = new com.predator.common.gameplay.entity.projectile.PlasmaShurikenProjectile(level, player);

                shuriken.shootFromRotation(
                    player,
                    player.getXRot(),
                    player.getYRot(),
                    0.0F,
                    com.predator.common.gameplay.entity.projectile.PlasmaShurikenProjectile.LAUNCH_SPEED,
                    0.0F
                );
                placeAtMuzzle(player, shuriken);
                // After aiming: it locks the one target nearest where the player is looking.
                shuriken.lockTarget();
                level.addFreshEntity(shuriken);
                level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    PredatorSoundEvents.SMART_DISC_THROW.get(),
                    SoundSource.PLAYERS,
                    0.8F,
                    1.3F
                );

                yield true;
            }
            case NET -> {
                var net = new NetProjectile(level, player);

                net.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, NET_SPEED, 1.0F);
                placeAtMuzzle(player, net);
                level.addFreshEntity(net);
                level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    PredatorSoundEvents.GAUNTLET_NET.get(),
                    SoundSource.PLAYERS,
                    0.8F,
                    1.0F
                );

                yield true;
            }
            // Never reached: fire() hands the shoulder caster back earlier. Listed so the switch is exhaustive.
            case PLASMA_CASTER -> false;
        };
    }

    /** {@return the gauntlet held in either hand, main hand first, or empty} */
    public static ItemStack heldGauntlet(Player player) {
        if (player.getMainHandItem().is(PredatorItems.GAUNTLET.get())) {
            return player.getMainHandItem();
        }

        if (player.getOffhandItem().is(PredatorItems.GAUNTLET.get())) {
            return player.getOffhandItem();
        }

        return ItemStack.EMPTY;
    }
}
