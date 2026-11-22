package com.predator.client.shouldercaster;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nov 18 - the shoulder caster's model: his {@code shoulder_caster.bbmodel}, exported to a bedrock geo file, read and
 * posed here.
 * <h2>Why it is drawn by hand and not through BLib</h2> BLib animates three kinds of thing - entities, block entities
 * and items - and the shoulder caster is none of them: it is a piece of the hand caster that rides on a player's back
 * while that hand caster sits in a worn gauntlet. Every client needs it on every player in view, posed by a deploy
 * state that comes from the gauntlet and aimed at a target that comes from the network. So the geo file and the
 * animation file are read directly, the pose is worked out here, and {@code ShoulderCasterLayer} draws the quads.
 * <h2>The space everything is worked in</h2> Blockbench's own: pixels, y up, the player facing -z, its left on -x - the
 * numbers he sees in Blockbench. The bedrock file stores pivots and cube origins with x negated and bone rotations with
 * x and y negated (Blockbench's bedrock export), and they are turned back on reading. Rotations apply Z, then Y, then
 * X, about each group's pivot - the same order BLib's {@code RenderUtil.rotateMatrixAroundBone} uses - so a clip that
 * plays on the yautja plays the same way here.
 * <p>
 * Pure Java plus Gson, with no Minecraft types, so the posing can be checked outside the game.
 */
public final class ShoulderCasterGeo {

    /** One group. */
    public static final class Bone {

        public final String name;

        public final float[] pivot;

        public final float[] rotation;

        public final List<Cube> cubes = new ArrayList<>();

        public final List<Bone> children = new ArrayList<>();

        Bone(String name, float[] pivot, float[] rotation) {
            this.name = name;
            this.pivot = pivot;
            this.rotation = rotation;
        }
    }

    /** One cube, box UV. */
    public static final class Cube {

        final float[] from;

        final float[] to;

        final int[] size;

        final float[] uv;

        final float inflate;

        final float[] pivot;

        final float[] rotation;

        Cube(float[] from, int[] size, float[] uv, float inflate, float[] pivot, float[] rotation) {
            this.from = from;
            this.size = size;
            this.to = new float[] { from[0] + size[0], from[1] + size[1], from[2] + size[2] };
            this.uv = uv;
            this.inflate = inflate;
            this.pivot = pivot;
            this.rotation = rotation;
        }
    }

    /** Receives every face of the posed model. */
    @FunctionalInterface
    public interface QuadSink {

        /**
         * One face.
         *
         * @param positions four corners, x y z each, in Blockbench pixels
         * @param normal    the face's unit normal
         * @param uvs       four u v pairs, 0 to 1, in the same corner order
         */
        void quad(double[] positions, double[] normal, float[] uvs);
    }

    /**
     * The faces, each as the vanilla corner order (top left, bottom left, bottom right, top right seen from outside).
     */
    private static final String[] FACES = { "north", "east", "south", "west", "up", "down" };

    private static final int[][][] CORNERS = {
        { { 1, 1, 0 }, { 1, 0, 0 }, { 0, 0, 0 }, { 0, 1, 0 } },
        { { 1, 1, 1 }, { 1, 0, 1 }, { 1, 0, 0 }, { 1, 1, 0 } },
        { { 0, 1, 1 }, { 0, 0, 1 }, { 1, 0, 1 }, { 1, 1, 1 } },
        { { 0, 1, 0 }, { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 } },
        { { 0, 1, 0 }, { 0, 1, 1 }, { 1, 1, 1 }, { 1, 1, 0 } },
        { { 0, 0, 1 }, { 0, 0, 0 }, { 1, 0, 0 }, { 1, 0, 1 } }
    };

    private static final double[][] NORMALS = { { 0, 0, -1 }, { 1, 0, 0 }, { 0, 0, 1 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 } };

    public final float textureWidth;

    public final float textureHeight;

    public final List<Bone> roots;

    private final Map<String, Bone> byName = new HashMap<>();

    private ShoulderCasterGeo(float textureWidth, float textureHeight, List<Bone> roots) {
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.roots = roots;
        roots.forEach(this::index);
    }

    private void index(Bone bone) {
        byName.put(bone.name, bone);
        bone.children.forEach(this::index);
    }

    /**
     * Reads a bedrock geo file.
     *
     * @param json the parsed file
     * @return the model
     */
    public static ShoulderCasterGeo parse(JsonObject json) {
        var geometry = json.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var description = geometry.getAsJsonObject("description");
        var bones = new HashMap<String, Bone>();
        var parents = new HashMap<String, String>();
        var order = new ArrayList<Bone>();

        for (var element : geometry.getAsJsonArray("bones")) {
            var bone = element.getAsJsonObject();
            var pivot = vec(bone, "pivot");
            var rotation = vec(bone, "rotation");
            var parsed = new Bone(
                bone.get("name").getAsString(),
                new float[] { -pivot[0], pivot[1], pivot[2] },
                new float[] { -rotation[0], -rotation[1], rotation[2] }
            );

            if (bone.has("cubes")) {
                for (var cubeElement : bone.getAsJsonArray("cubes")) {
                    var cube = cubeElement.getAsJsonObject();
                    var origin = vec(cube, "origin");
                    var sizeVec = vec(cube, "size");
                    var size = new int[] { Math.round(sizeVec[0]), Math.round(sizeVec[1]), Math.round(sizeVec[2]) };
                    var uv = cube.getAsJsonArray("uv");
                    var cubePivot = vec(cube, "pivot");
                    var cubeRotation = vec(cube, "rotation");
                    parsed.cubes.add(
                        new Cube(
                            new float[] { -(origin[0] + size[0]), origin[1], origin[2] },
                            size,
                            new float[] { uv.get(0).getAsFloat(), uv.get(1).getAsFloat() },
                            cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0.0F,
                            new float[] { -cubePivot[0], cubePivot[1], cubePivot[2] },
                            new float[] { -cubeRotation[0], -cubeRotation[1], cubeRotation[2] }
                        )
                    );
                }
            }

            bones.put(parsed.name, parsed);
            order.add(parsed);

            if (bone.has("parent")) {
                parents.put(parsed.name, bone.get("parent").getAsString());
            }
        }

        var roots = new ArrayList<Bone>();

        for (var bone : order) {
            var parent = bones.get(parents.get(bone.name));

            if (parent != null) {
                parent.children.add(bone);
            } else {
                roots.add(bone);
            }
        }

        return new ShoulderCasterGeo(
            description.get("texture_width").getAsFloat(),
            description.get("texture_height").getAsFloat(),
            roots
        );
    }

    private static float[] vec(JsonObject object, String key) {
        if (!object.has(key)) {
            return new float[3];
        }

        JsonArray array = object.getAsJsonArray(key);
        return new float[] { array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat() };
    }

    /**
     * {@return the group with this name, or null}
     *
     * @param name the group's name
     */
    public Bone bone(String name) {
        return byName.get(name);
    }

    /**
     * Works out where every group is for one pose.
     *
     * @param pose the clip offsets and extra turns for this frame
     * @return each group's matrix, Blockbench pixels to Blockbench pixels
     */
    public Map<String, Mat> boneMatrices(ShoulderCasterPose pose) {
        var matrices = new HashMap<String, Mat>();

        for (var root : roots) {
            collect(root, Mat.identity(), pose, matrices);
        }

        return matrices;
    }

    private void collect(Bone bone, Mat parent, ShoulderCasterPose pose, Map<String, Mat> out) {
        var matrix = parent.mul(local(bone, pose));
        out.put(bone.name, matrix);

        for (var child : bone.children) {
            collect(child, matrix, pose, out);
        }
    }

    /**
     * One group's own transform: the clip's position, then about the pivot the extra turn (the aim) and the bind
     * rotation plus the clip's. Clip rotations are bedrock values, so x and y are negated - as BLib's animation reader
     * does - before they are added to the bind rotation.
     */
    private static Mat local(Bone bone, ShoulderCasterPose pose) {
        var offset = pose.offset(bone.name);
        var rx = bone.rotation[0];
        var ry = bone.rotation[1];
        var rz = bone.rotation[2];
        var matrix = Mat.identity();

        if (offset != null) {
            rx -= offset[0];
            ry -= offset[1];
            rz += offset[2];
            matrix = Mat.translation(-offset[3], offset[4], offset[5]);
        }

        matrix = matrix.mul(Mat.translation(bone.pivot[0], bone.pivot[1], bone.pivot[2]));
        var extra = pose.extra(bone.name);

        if (extra != null) {
            matrix = matrix.mul(extra);
        }

        return matrix.mul(Mat.rotationZYX(rz, ry, rx)).mul(Mat.translation(-bone.pivot[0], -bone.pivot[1], -bone.pivot[2]));
    }

    /**
     * Sends every face of the model, posed.
     *
     * @param matrices the pose, from {@link #boneMatrices}
     * @param sink     where the faces go
     */
    public void emit(Map<String, Mat> matrices, QuadSink sink) {
        for (var root : roots) {
            emit(root, matrices, sink);
        }
    }

    private void emit(Bone bone, Map<String, Mat> matrices, QuadSink sink) {
        var matrix = matrices.get(bone.name);

        for (var cube : bone.cubes) {
            var cubeMatrix = matrix;

            if (cube.rotation[0] != 0.0F || cube.rotation[1] != 0.0F || cube.rotation[2] != 0.0F) {
                cubeMatrix = matrix.mul(Mat.translation(cube.pivot[0], cube.pivot[1], cube.pivot[2]))
                    .mul(Mat.rotationZYX(cube.rotation[2], cube.rotation[1], cube.rotation[0]))
                    .mul(Mat.translation(-cube.pivot[0], -cube.pivot[1], -cube.pivot[2]));
            }

            emitCube(cube, cubeMatrix, sink);
        }

        for (var child : bone.children) {
            emit(child, matrices, sink);
        }
    }

    private void emitCube(Cube cube, Mat matrix, QuadSink sink) {
        var inflate = cube.inflate;
        double[] low = { cube.from[0] - inflate, cube.from[1] - inflate, cube.from[2] - inflate };
        double[] high = { cube.to[0] + inflate, cube.to[1] + inflate, cube.to[2] + inflate };
        var uvs = boxUv(cube);

        for (var face = 0; face < FACES.length; face++) {
            var positions = new double[12];

            for (var corner = 0; corner < 4; corner++) {
                var c = CORNERS[face][corner];
                var point = matrix.point(c[0] == 0 ? low[0] : high[0], c[1] == 0 ? low[1] : high[1], c[2] == 0 ? low[2] : high[2]);
                System.arraycopy(point, 0, positions, corner * 3, 3);
            }

            var normal = matrix.direction(NORMALS[face][0], NORMALS[face][1], NORMALS[face][2]);
            var length = Math.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);

            if (length > 0.0D) {
                normal[0] /= length;
                normal[1] /= length;
                normal[2] /= length;
            }

            var rect = uvs[face];
            var u1 = rect[0] / textureWidth;
            var v1 = rect[1] / textureHeight;
            var u2 = rect[2] / textureWidth;
            var v2 = rect[3] / textureHeight;
            sink.quad(positions, normal, new float[] { u1, v1, u1, v2, u2, v2, u2, v1 });
        }
    }

    /** Blockbench's box UV: each face's rectangle in the strip unfolded from the cube's UV corner. */
    private static float[][] boxUv(Cube cube) {
        float w = cube.size[0];
        float h = cube.size[1];
        float d = cube.size[2];
        var u = cube.uv[0];
        var v = cube.uv[1];

        return new float[][] {
            { u + d, v + d, u + d + w, v + d + h },
            { u, v + d, u + d, v + d + h },
            { u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h },
            { u + d + w, v + d, u + 2 * d + w, v + d + h },
            { u + d + w, v + d, u + d, v },
            { u + d + 2 * w, v, u + d + w, v + d }
        };
    }
}
