package com.predator.client.shouldercaster;

import java.util.HashMap;
import java.util.Map;

/**
 * Which clip each player's shoulder caster is playing: stowed ({@code caster.idle}) when not selected, swinging up
 * ({@code caster.aim} then {@code caster.ready}) when selected, folding away ({@code caster.disarm}) when deselected,
 * and {@code caster.shoot} on a shot. A caster first seen already selected starts deployed instead of replaying the
 * swing.
 */
public final class ShoulderCasterAnimator {

    private enum State {

        STOWED("caster.idle"),
        DEPLOYING("caster.aim"),
        READY("caster.ready"),
        FIRING("caster.shoot"),
        STOWING("caster.disarm");

        final String clip;

        State(String clip) {
            this.clip = clip;
        }
    }

    /** Clip lengths when the file gives none, seconds. */
    private static final double FALLBACK_LENGTH = 0.5D;

    /** One player's caster. */
    public static final class Playback {

        private State state;

        private double start;

        private long lastFiredAt;

        private double lastSeen;

        /** The aim being eased toward, degrees: yaw, pitch. */
        float aimYaw;

        float aimPitch;

        double aimTime = Double.NaN;

        Playback(boolean deployed, long firedAt, double now) {
            state = deployed ? State.READY : State.STOWED;
            start = now;
            lastFiredAt = firedAt;
            lastSeen = now;
        }

        /** {@return the clip to sample} */
        public String clip() {
            return state.clip;
        }

        /**
         * {@return seconds into the clip}
         *
         * @param now the time now, seconds
         */
        public float time(double now) {
            return (float) Math.max(0.0D, now - start);
        }

        /**
         * {@return how much of the aim to apply - none stowed, all deployed, in between while swinging}
         *
         * @param now   the time now, seconds
         * @param clips the clips, for their lengths
         */
        public float aimWeight(double now, ShoulderCasterClips clips) {
            return switch (state) {
                case READY, FIRING -> 1.0F;
                case STOWED -> 0.0F;
                case DEPLOYING -> (float) Math.min(1.0D, time(now) / length(clips, state));
                case STOWING -> (float) Math.max(0.0D, 1.0D - time(now) / length(clips, state));
            };
        }
    }

    private static final Map<Integer, Playback> PLAYBACK = new HashMap<>();

    private ShoulderCasterAnimator() {
        throw new UnsupportedOperationException();
    }

    private static double length(ShoulderCasterClips clips, State state) {
        var clip = clips.clip(state.clip);
        return clip != null && clip.length > 0.0F ? clip.length : FALLBACK_LENGTH;
    }

    /**
     * Moves a player's caster on for this frame.
     *
     * @param entityId the player
     * @param deployed whether the shoulder caster is the selected ammo
     * @param firedAt  the game time of the caster's last shot, or -1
     * @param now      the time now, seconds
     * @param clips    the clips
     * @return the caster's playback
     */
    public static Playback update(int entityId, boolean deployed, long firedAt, double now, ShoulderCasterClips clips) {
        var playback = PLAYBACK.get(entityId);

        // A player gone from view for over 2 s starts fresh in the pose its selection says, rather than finishing an
        // old swing.
        if (playback == null || now - playback.lastSeen > 2.0D) {
            playback = new Playback(deployed, firedAt, now);
            PLAYBACK.put(entityId, playback);
            return playback;
        }

        playback.lastSeen = now;
        var elapsed = now - playback.start;

        switch (playback.state) {
            case STOWED -> {
                if (deployed) {
                    enter(playback, State.DEPLOYING, now);
                }
            }
            case DEPLOYING -> {
                if (!deployed) {
                    enter(playback, State.STOWING, now);
                } else if (elapsed >= length(clips, State.DEPLOYING)) {
                    enter(playback, State.READY, now);
                }
            }
            case READY -> {
                if (!deployed) {
                    enter(playback, State.STOWING, now);
                }
            }
            case FIRING -> {
                if (!deployed) {
                    enter(playback, State.STOWING, now);
                } else if (elapsed >= length(clips, State.FIRING)) {
                    enter(playback, State.READY, now);
                }
            }
            case STOWING -> {
                if (deployed) {
                    enter(playback, State.DEPLOYING, now);
                } else if (elapsed >= length(clips, State.STOWING)) {
                    enter(playback, State.STOWED, now);
                }
            }
        }

        // A shot since the last frame: the recoil, when deployed. A player returning after 2 s starts with the
        // current shot time, so a shot fired out of view does not replay.
        if (firedAt > playback.lastFiredAt) {
            playback.lastFiredAt = firedAt;

            if (playback.state == State.READY || playback.state == State.FIRING) {
                enter(playback, State.FIRING, now);
            }
        }

        return playback;
    }

    private static void enter(Playback playback, State state, double now) {
        playback.state = state;
        playback.start = now;
    }

    /**
     * The player is in view with no caster up (no gauntlet worn, or none loaded). Remembered as stowed, so putting the
     * gauntlet on with the caster selected swings it up instead of it appearing already raised.
     */
    public static void absent(int entityId, double now) {
        var playback = PLAYBACK.get(entityId);

        if (playback == null || playback.state != State.STOWED) {
            playback = new Playback(false, -1L, now);
            PLAYBACK.put(entityId, playback);
        }

        playback.lastSeen = now;
    }

    /** Forgets every player; a new world. */
    public static void clear() {
        PLAYBACK.clear();
    }
}
