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
 * Lets a block model element carry {@value #KEY} ({@code origin} pivot in pixels, {@code angles} x/y/z in degrees,
 * matrix built Z * Y * X like Blockbench) to turn by any angle on all three axes, unlike vanilla's single-axis 22.5
 * degree steps. The deserializer mixin returns a placeholder {@link BlockElementRotation}, this class maps it to the
 * real turn, and {@code MixinFaceBakery_FreeRotation} applies it while baking, so the result is ordinary baked quads.
 */
public final class FreeElementRotations {

    public static final String KEY = "avp_predator:rotation";

    /**
     * Placeholder rotation -> the real turn. MapMaker's weak keys compare by identity, so equal placeholders never
     * share an entry and a reloaded model never keeps an old one alive.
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
        // Angle 0 on Y, so anything else that reads the placeholder (or vanilla, if our hook is skipped) doesn't turn
        // it.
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
