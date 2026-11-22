package com.predator.common.gameplay.wright.piece;

import com.predator.mixin.PlayerShoulderInvoker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 8 - what some furniture pieces DO, beyond being furniture.
 * <ul>
 * <li><b>Instruments</b> - the hand drum, ritual drum, war drum and bone flute play when clicked with an empty hand:
 * the drums a deep, middle or small beat (the war drum carries far - "sounded before a hunt"), the flute a note of a
 * five-note scale, so a row of clicks makes a tune rather than noise. A note puff rises from each.</li>
 * <li><b>Parrot perch and bird cage</b> - click with a parrot on your shoulder and it hops onto the perch's bar (two
 * spots) or into the cage, and sits. Click the cage again to let it out; a perched parrot is told to stand by clicking
 * the parrot itself, as vanilla does. It stays the player's parrot throughout.</li>
 * <li><b>Smoke</b> - the incense burner sends up thin wisps; the shaman's smoke bowl a slow column of campfire smoke.
 * Client-side particles only: nothing ticks, nothing is saved.</li>
 * </ul>
 */
public final class PieceUses {

    /** A five-note (pentatonic) scale, as note-block pitches: every pair of notes sounds right together. */
    private static final float[] SCALE = { 0.707F, 0.794F, 0.891F, 1.059F, 1.189F, 1.414F, 1.587F, 1.782F };

    /**
     * Last time each player played an instrument: one note per 4 ticks. Each note is a sound sent to everyone in range
     * (the war drum's carries 48 blocks), so an autoclicker would otherwise flood every nearby client.
     */
    private static final java.util.Map<java.util.UUID, Long> LAST_NOTE = new java.util.concurrent.ConcurrentHashMap<>();

    private static final long NOTE_GAP = 4L;

    private PieceUses() {}

    /** {@return whether this player may play a note now} (and records it) */
    private static boolean mayPlay(Level level, Player player) {
        var now = level.getGameTime();
        var last = LAST_NOTE.get(player.getUUID());

        if (last != null && now - last < NOTE_GAP && now >= last) {
            return false;
        }

        LAST_NOTE.put(player.getUUID(), now);

        // Never grows without bound: a busy server forgets everyone once it holds more than a few hundred.
        if (LAST_NOTE.size() > 512) {
            LAST_NOTE.clear();
        }

        return true;
    }

    /** {@return the click's result when the piece has a use, else null (the piece's usual handling continues)} */
    public static @Nullable InteractionResult use(String id, BlockState state, Level level, BlockPos origin, Player player) {
        return switch (id) {
            case "hand_drum" -> beat(level, origin, player, 1.35F, 0.25F, 1.0F);
            case "ritual_drum" -> beat(level, origin, player, 0.95F, 0.15F, 1.4F);
            case "war_drum" -> beat(level, origin, player, 0.62F, 0.06F, 3.0F);
            case "bone_flute" -> flute(level, origin, player);
            case "parrot_perch" -> perch(state, level, origin, player);
            case "bird_cage" -> cage(state, level, origin, player);
            default -> null;
        };
    }

    private static InteractionResult beat(Level level, BlockPos pos, Player player, float pitch, float spread, float volume) {
        if (!player.getMainHandItem().isEmpty()) {
            return null;
        }

        if (!level.isClientSide && mayPlay(level, player)) {
            var p = pitch + (level.random.nextFloat() - 0.5F) * spread;
            sound(level, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), volume, p, player);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static InteractionResult flute(Level level, BlockPos pos, Player player) {
        if (!player.getMainHandItem().isEmpty()) {
            return null;
        }

        if (!level.isClientSide && mayPlay(level, player)) {
            sound(level, pos, SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.0F, SCALE[level.random.nextInt(SCALE.length)], player);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void sound(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch, Player player) {
        level.playSound(null, pos, sound, SoundSource.RECORDS, volume, pitch);
        level.gameEvent(player, GameEvent.NOTE_BLOCK_PLAY, pos);

        if (level instanceof ServerLevel server) {
            // The note puff's colour follows the pitch, as a note block's does.
            server.sendParticles(
                ParticleTypes.NOTE,
                pos.getX() + 0.5D,
                pos.getY() + 1.0D,
                pos.getZ() + 0.5D,
                0,
                Math.min(1.0D, pitch / 2.0D),
                0.0D,
                0.0D,
                1.0D
            );
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Parrots
    // ------------------------------------------------------------------------------------------------------------

    /** The perch's two spots on its bar, in the piece's own frame (north-facing, x across, block units). */
    // On the bar between its end hooks (hooks at x 1-4 and 11-14 px).
    private static final double[][] PERCH_SPOTS = { { 0.375D, 10.0D / 16.0D, 0.5D }, { 0.625D, 10.0D / 16.0D, 0.5D } };

    private static @Nullable InteractionResult perch(BlockState state, Level level, BlockPos origin, Player player) {
        if (!hasShoulderParrot(player)) {
            return null;
        }

        var bar = origin.above();

        for (var spot : PERCH_SPOTS) {
            var at = local(state.getValue(WrightPieceBlock.FACING), bar, spot);

            if (parrotsAt(level, at).isEmpty()) {
                if (!level.isClientSide) {
                    seatShoulderParrot((ServerLevel) level, player, at);
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return null;
    }

    private static @Nullable InteractionResult cage(BlockState state, Level level, BlockPos origin, Player player) {
        // On the stump in the middle, under the roof (the cage's inside is open: its bars are its only collision).
        var at = local(state.getValue(WrightPieceBlock.FACING), origin, new double[] { 0.5D, 7.0D / 16.0D, 0.56D });
        var inside = parrotsAt(level, at);

        if (!inside.isEmpty()) {
            // Let it out. ⚠ The bars are 3px apart and the roof is solid, so a parrot could never leave on its own: it
            // is
            // lifted out over the roof, then stands and is free.
            if (!level.isClientSide) {
                for (var parrot : inside) {
                    parrot.moveTo(origin.getX() + 0.5D, origin.getY() + 1.5D, origin.getZ() + 0.5D, parrot.getYRot(), 0.0F);
                    parrot.setOrderedToSit(false);
                    parrot.setInSittingPose(false);
                    parrot.setDeltaMovement(0.0D, 0.2D, 0.0D);
                }

                level.playSound(null, origin, SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 0.6F, 1.0F);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!hasShoulderParrot(player)) {
            return null;
        }

        if (!level.isClientSide) {
            seatShoulderParrot((ServerLevel) level, player, at);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean hasShoulderParrot(Player player) {
        return isParrot(player.getShoulderEntityLeft()) || isParrot(player.getShoulderEntityRight());
    }

    private static boolean isParrot(CompoundTag tag) {
        return !tag.isEmpty() && EntityType.byString(tag.getString("id")).orElse(null) == EntityType.PARROT;
    }

    private static java.util.List<Parrot> parrotsAt(Level level, Vec3 at) {
        return level.getEntitiesOfClass(Parrot.class, new AABB(at, at).inflate(0.3D, 0.4D, 0.3D), Parrot::isAlive);
    }

    /**
     * The shoulder parrot (left first) comes off and sits at {@code at}; the shoulder is cleared only once it is
     * placed.
     */
    private static void seatShoulderParrot(ServerLevel level, Player player, Vec3 at) {
        var left = isParrot(player.getShoulderEntityLeft());
        var tag = left ? player.getShoulderEntityLeft() : player.getShoulderEntityRight();
        var entity = EntityType.create(tag, level).orElse(null);

        if (!(entity instanceof Parrot parrot)) {
            return;
        }

        parrot.moveTo(at.x, at.y, at.z, player.getYRot() + 180.0F, 0.0F);
        parrot.setOrderedToSit(true);
        parrot.setInSittingPose(true);
        parrot.setDeltaMovement(Vec3.ZERO);

        if (level.addFreshEntity(parrot)) {
            if (left) {
                ((PlayerShoulderInvoker) player).avp_predator$setShoulderLeft(new CompoundTag());
            } else {
                ((PlayerShoulderInvoker) player).avp_predator$setShoulderRight(new CompoundTag());
            }

            level.playSound(null, parrot.blockPosition(), SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 0.6F, 1.0F);
        }
    }

    /** A point in the piece's north-facing frame, turned to its facing and placed at {@code block}. */
    private static Vec3 local(Direction facing, BlockPos block, double[] p) {
        double x = p[0] - 0.5D;
        double z = p[2] - 0.5D;
        double rx;
        double rz;

        switch (facing) {
            case SOUTH -> {
                rx = -x;
                rz = -z;
            }
            case WEST -> {
                rx = z;
                rz = -x;
            }
            case EAST -> {
                rx = -z;
                rz = x;
            }
            default -> {
                rx = x;
                rz = z;
            }
        }

        return new Vec3(block.getX() + 0.5D + rx, block.getY() + p[1], block.getZ() + 0.5D + rz);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Smoke
    // ------------------------------------------------------------------------------------------------------------

    /** Client particles for the smoking pieces (called from the piece's animateTick, origin part only). */
    public static void smoke(String id, Level level, BlockPos pos, RandomSource random) {
        switch (id) {
            case "incense_burner" -> {
                // Thin wisps curling up from the burner's top.
                if (random.nextFloat() < 0.55F) {
                    level.addParticle(
                        ParticleTypes.WHITE_SMOKE,
                        pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.15D,
                        pos.getY() + 13.0D / 16.0D,
                        pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.15D,
                        (random.nextDouble() - 0.5D) * 0.004D,
                        0.012D,
                        (random.nextDouble() - 0.5D) * 0.004D
                    );
                }
            }
            case "smoke_bowl" -> {
                // A slow, tall column like a campfire's, without fire.
                if (random.nextFloat() < 0.12F) {
                    level.addAlwaysVisibleParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        true,
                        pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D,
                        pos.getY() + 13.0D / 16.0D,
                        pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D,
                        0.0D,
                        0.04D,
                        0.0D
                    );
                }

                if (random.nextFloat() < 0.35F) {
                    level.addParticle(
                        ParticleTypes.SMOKE,
                        pos.getX() + 0.5D,
                        pos.getY() + 13.0D / 16.0D,
                        pos.getZ() + 0.5D,
                        0.0D,
                        0.015D,
                        0.0D
                    );
                }
            }
            default -> {}
        }
    }
}
