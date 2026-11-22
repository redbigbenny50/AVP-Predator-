package com.predator.client.shouldercaster;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nov 18 - the shoulder caster's clips, read from its animation file and sampled by time.
 * <p>
 * [stated] "you can copy the preds anims for it": these are the yautja's {@code caster.idle / aim / ready / shoot /
 * disarm}, re-based on the player model. His model is authored DEPLOYED - its bind pose is the yautja's
 * {@code caster.ready} - so each clip is the yautja's value minus {@code caster.ready}: {@code ready} is the bind pose
 * and {@code idle} is the stow. Keyframes interpolate linearly, which is all the copied clips use.
 * <p>
 * Pure Java plus Gson, so sampling can be checked outside the game.
 */
public final class ShoulderCasterClips {

    /** One clip. */
    public static final class Clip {

        /** Seconds; zero for a clip that only holds a pose. */
        public final float length;

        final Map<String, Channel> rotation = new HashMap<>();

        final Map<String, Channel> position = new HashMap<>();

        Clip(float length) {
            this.length = length;
        }
    }

    /** One channel's keyframes, sorted by time. */
    static final class Channel {

        final float[] times;

        final float[][] values;

        Channel(float[] times, float[][] values) {
            this.times = times;
            this.values = values;
        }

        float[] sample(float time) {
            if (time <= times[0]) {
                return values[0];
            }

            for (var i = 1; i < times.length; i++) {
                if (time <= times[i]) {
                    var span = times[i] - times[i - 1];
                    var f = span > 0.0F ? (time - times[i - 1]) / span : 1.0F;
                    var a = values[i - 1];
                    var b = values[i];
                    return new float[] { a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f };
                }
            }

            return values[values.length - 1];
        }
    }

    private final Map<String, Clip> clips;

    private ShoulderCasterClips(Map<String, Clip> clips) {
        this.clips = clips;
    }

    /**
     * Reads a bedrock animation file.
     *
     * @param json the parsed file
     * @return the clips
     */
    public static ShoulderCasterClips parse(JsonObject json) {
        var clips = new HashMap<String, Clip>();

        for (var entry : json.getAsJsonObject("animations").entrySet()) {
            var object = entry.getValue().getAsJsonObject();
            var clip = new Clip(object.has("animation_length") ? object.get("animation_length").getAsFloat() : 0.0F);

            if (object.has("bones")) {
                for (var bone : object.getAsJsonObject("bones").entrySet()) {
                    var channels = bone.getValue().getAsJsonObject();

                    if (channels.has("rotation")) {
                        clip.rotation.put(bone.getKey(), channel(channels.get("rotation")));
                    }

                    if (channels.has("position")) {
                        clip.position.put(bone.getKey(), channel(channels.get("position")));
                    }
                }
            }

            clips.put(entry.getKey(), clip);
        }

        return new ShoulderCasterClips(clips);
    }

    private static Channel channel(JsonElement element) {
        if (element.isJsonArray()) {
            return new Channel(new float[] { 0.0F }, new float[][] { vector(element.getAsJsonArray()) });
        }

        var object = element.getAsJsonObject();

        if (object.has("vector")) {
            return new Channel(new float[] { 0.0F }, new float[][] { vector(object.getAsJsonArray("vector")) });
        }

        List<float[]> keys = new ArrayList<>();

        for (var key : object.entrySet()) {
            float time;

            try {
                time = Float.parseFloat(key.getKey());
            } catch (NumberFormatException exception) {
                continue;
            }

            var value = key.getValue();
            var vector = value.isJsonArray() ? value.getAsJsonArray() : value.getAsJsonObject().getAsJsonArray("vector");
            var v = vector(vector);
            keys.add(new float[] { time, v[0], v[1], v[2] });
        }

        keys.sort((a, b) -> Float.compare(a[0], b[0]));
        var times = new float[keys.size()];
        var values = new float[keys.size()][];

        for (var i = 0; i < keys.size(); i++) {
            times[i] = keys.get(i)[0];
            values[i] = new float[] { keys.get(i)[1], keys.get(i)[2], keys.get(i)[3] };
        }

        return new Channel(times, values);
    }

    private static float[] vector(JsonArray array) {
        return new float[] { array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat() };
    }

    /**
     * {@return a clip by name, or null}
     *
     * @param name the clip
     */
    public Clip clip(String name) {
        return clips.get(name);
    }

    /**
     * Writes a clip's values at a time into a pose. Past the end the last frame holds.
     *
     * @param name the clip
     * @param time seconds into it
     * @param pose the pose to write
     */
    public void apply(String name, float time, ShoulderCasterPose pose) {
        var clip = clips.get(name);

        if (clip == null) {
            return;
        }

        var bones = new java.util.HashSet<String>();
        bones.addAll(clip.rotation.keySet());
        bones.addAll(clip.position.keySet());

        for (var bone : bones) {
            var rotation = clip.rotation.get(bone);
            var position = clip.position.get(bone);
            var r = rotation != null ? rotation.sample(time) : new float[3];
            var p = position != null ? position.sample(time) : new float[3];
            pose.setOffset(bone, new float[] { r[0], r[1], r[2], p[0], p[1], p[2] });
        }
    }
}
