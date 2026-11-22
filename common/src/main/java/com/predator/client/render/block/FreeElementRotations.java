package com.predator.client.render.block;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.concurrent.ConcurrentMap;

/**
 * Nov 20 - [stated] "need the flowers exactly as they were cant be rotated make it work any angle."
 * <p>
 * A vanilla block model element can only turn on one axis by -45, -22.5, 22.5 or 45 degrees. An element that carries
 * {@value #KEY} instead turns by any angle on all three axes, so a Blockbench model comes into the game exactly as it
 * was made:
 *
 * <pre>
 * "avp_predator:rotation": {"origin": [8, 9, 4.5], "angles": [12.5, -30, 7]}
 * </pre>
 *
 * {@code origin} is the pivot in model pixels, {@code angles} are Blockbench's x, y, z rotation in degrees (applied z,
 * then y, then x, the same order Blockbench uses). The element's {@code from}/{@code to} box is the cube before it
 * turns. Vanilla's {@code rotation} key still works as before on every other element.
 * <p>
 * How it reaches the baked model: the element deserializer hands back a placeholder {@link BlockElementRotation} for
 * such an element (see {@code MixinBlockElementDeserializer_FreeRotation}); this class remembers the real turn for that
 * exact placeholder object, and {@code MixinFaceBakery_FreeRotation} turns every vertex with it when the quads are
 * baked. Nothing happens at render time: the result is ordinary baked quads, so Sodium, Iris and the vision render them
 * like any other block.
 */
public final class FreeElementRotations {

    public static final String KEY = "avp_predator:rotation";

    /**
     * Placeholder rotation -> the real turn. Weak, identity-keyed keys (MapMaker's weak keys compare by identity), so
     * two placeholders with equal fields never share an entry and a reloaded model never keeps an old one alive.
     */
    private static final ConcurrentMap<BlockElementRotation, Turn> TURNS = new MapMaker().weakKeys().makeMap();

    private record Turn(
        Vector3f origin,
        Matrix3f matrix
    ) {}

    private FreeElementRotations() {}

    /** Reads the {@value #KEY} object of an element and returns the placeholder the element keeps as its rotation. */
    public static BlockElementRotation read(JsonObject json) {
        var origin = vector(json, "origin").mul(1.0F / 16.0F);
        var angles = vector(json, "angles");
        var matrix = new Matrix3f()
            .rotationZ((float) Math.toRadians(angles.z()))
            .rotateY((float) Math.toRadians(angles.y()))
            .rotateX((float) Math.toRadians(angles.x()));
        // The placeholder's own fields are never used for the turn: angle 0 on Y keeps anything else that reads them
        // (and vanilla, should our bakery hook ever be skipped) from turning the element at all.
        var placeholder = new BlockElementRotation(new Vector3f(origin), Direction.Axis.Y, 0.0F, false);
        TURNS.put(placeholder, new Turn(origin, matrix));
        return placeholder;
    }

    /** Turns one vertex (in 0..1 block units) when {@code rotation} is one of ours. {@return whether it was ours} */
    public static boolean apply(Vector3f vertex, BlockElementRotation rotation) {
        var turn = TURNS.get(rotation);

        if (turn == null) {
            return false;
        }

        vertex.sub(turn.origin());
        turn.matrix().transform(vertex);
        vertex.add(turn.origin());
        return true;
    }

    private static Vector3f vector(JsonObject json, String name) {
        JsonArray array = GsonHelper.getAsJsonArray(json, name);

        if (array.size() != 3) {
            throw new JsonParseException("Expected 3 " + name + " values in " + KEY + ", found: " + array.size());
        }

        return new Vector3f(
            GsonHelper.convertToFloat(array.get(0), name + "[0]"),
            GsonHelper.convertToFloat(array.get(1), name + "[1]"),
            GsonHelper.convertToFloat(array.get(2), name + "[2]")
        );
    }
}
