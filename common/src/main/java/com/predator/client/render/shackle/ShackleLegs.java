package com.predator.client.render.shackle;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dec 4 - finds a mob's legs in its own model, whoever made the mob, so a shackle band can be put round each one.
 * <p>
 * [stated] "Why cant you fix the model issue with modded mobs to the model loads ingame cant you make a fix like we did
 * with the facehugger automatically finding the face". The first cut of the leg bands read only models filed the way
 * vanilla files them, and left every other mod's mob on the even hitbox layout. This reads the model the mob is
 * actually drawn with, from its renderer, in the game:
 * </p>
 * <ol>
 * <li><b>Vanilla's own models</b> - the mob type's model layer, at rest. (Measured on the wolf, cow, pig, fox, cat,
 * horse, camel, sniffer, axolotl, turtle, hoglin, polar bear, llama, armadillo, goat and panda on Dec 4.)</li>
 * <li><b>Any other mob drawn the vanilla way</b> (a {@code LivingEntityRenderer}) - the renderer's live model: its part
 * tree, or, for a model with no tree, its parts by their field names.</li>
 * <li><b>GeckoLib, AzureLib and BLib mobs</b> (most modded mobs, and our own aliens) - the renderer's baked bone model,
 * posed as the mob stands. The three libraries name these things alike, so one reader serves all of them, by
 * reflection: none of them has to be installed for this mod to load.</li>
 * </ol>
 * <p>
 * A leg is the outermost part or bone whose name says "leg", with everything hung from it; an arm likewise ("arm",
 * never "armor"). Worked out once for each mob type. A model this cannot read gives {@link Legs#NONE}, and the bands
 * fall back to the hitbox layout - nothing here can stop a mob being drawn.
 * </p>
 */
public final class ShackleLegs {

    /**
     * What was found.
     *
     * @param legs           each leg as its boxes {minX, minY, minZ, maxX, maxY, maxZ}: blocks, at the model's own
     *                       size, feet at 0, facing +Z
     * @param arms           each arm, the same way (a four-legged body whose front pair are named arms)
     * @param rendererScaled whether the mob's renderer scales its model on top of this (the vanilla way), which the
     *                       bands must then match
     */
    public record Legs(
        float[][][] legs,
        float[][][] arms,
        boolean rendererScaled
    ) {

        public static final Legs NONE = new Legs(new float[0][][], new float[0][][], false);
    }

    private static final Map<EntityType<?>, Legs> CACHE = new HashMap<>();

    private static final Map<String, Method> METHODS = new HashMap<>();

    private static final Method MISSING;

    static {
        try {
            MISSING = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private ShackleLegs() {}

    /** {@return this mob type's legs, read from its model the first time and remembered} */
    public static Legs of(LivingEntity entity) {
        var cached = CACHE.get(entity.getType());

        if (cached != null) {
            return cached;
        }

        Legs found;

        try {
            found = read(entity);
        } catch (RuntimeException | LinkageError unreadable) {
            found = Legs.NONE;
        }

        CACHE.put(entity.getType(), found);
        return found;
    }

    private static Legs read(LivingEntity entity) {
        var minecraft = Minecraft.getInstance();
        var models = minecraft.getEntityModels();

        // 1. Vanilla files every mob's model under its own name, layer "main".
        try {
            var legs = fromParts(models.bakeLayer(new ModelLayerLocation(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), "main")));

            if (legs != Legs.NONE) {
                return legs;
            }
        } catch (RuntimeException noSuchLayer) {
            // Not filed that way: read what it is really drawn with.
        }

        EntityRenderer<?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);

        // 2. Drawn the vanilla way: the live model.
        if (renderer instanceof LivingEntityRenderer<?, ?> living) {
            var model = living.getModel();

            if (model instanceof HierarchicalModel<?> tree) {
                var legs = fromParts(tree.root());

                if (legs != Legs.NONE) {
                    return legs;
                }
            }

            var legs = fromFields(model);

            if (legs != Legs.NONE) {
                return legs;
            }

            // A wolf of another type (the marine dog), where the wolf model's part names cannot be read.
            if (entity instanceof Wolf) {
                return fromParts(models.bakeLayer(ModelLayers.WOLF));
            }

            return Legs.NONE;
        }

        // 3. A bone model: GeckoLib, AzureLib or BLib.
        var bones = topLevelBones(renderer, entity);

        return bones == null ? Legs.NONE : fromBones(bones);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Names
    // ---------------------------------------------------------------------------------------------------------------

    private static boolean isArmour(String lower) {
        return lower.contains("armor") || lower.contains("armour") || lower.contains("legging") || lower.contains("baby");
    }

    private static boolean isLeg(String name) {
        var lower = name.toLowerCase(Locale.ROOT);

        return lower.contains("leg") && !isArmour(lower);
    }

    private static boolean isArm(String name) {
        var lower = name.toLowerCase(Locale.ROOT);

        return lower.contains("arm") && !isArmour(lower) && !lower.contains("leg");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Vanilla model parts
    // ---------------------------------------------------------------------------------------------------------------

    /** Legs and arms from a tree of vanilla model parts, by the names along each cube's path. */
    private static Legs fromParts(ModelPart root) {
        var legs = new LinkedHashMap<String, List<float[]>>();
        var arms = new LinkedHashMap<String, List<float[]>>();

        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            var end = 0;

            for (var segment : path.split("/")) {
                end += segment.length() + 1;

                var leg = isLeg(segment);

                if (leg || isArm(segment)) {
                    var limb = path.substring(0, Math.min(path.length(), end - 1));

                    (leg ? legs : arms).computeIfAbsent(limb, key -> new ArrayList<>()).add(partBox(pose.pose(), cube));
                    return;
                }
            }
        });

        return build(legs, arms, true);
    }

    /** Legs and arms from a model with no part tree: its parts by their field names (where those can be read). */
    private static Legs fromFields(Object model) {
        var legs = new LinkedHashMap<String, List<float[]>>();
        var arms = new LinkedHashMap<String, List<float[]>>();

        for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType() != ModelPart.class || java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                var leg = isLeg(field.getName());

                if (!leg && !isArm(field.getName())) {
                    continue;
                }

                try {
                    field.setAccessible(true);

                    if (field.get(model) instanceof ModelPart part) {
                        var boxes = new ArrayList<float[]>();

                        part.visit(new PoseStack(), (pose, path, index, cube) -> boxes.add(partBox(pose.pose(), cube)));

                        if (!boxes.isEmpty()) {
                            (leg ? legs : arms).put(field.getName(), boxes);
                        }
                    }
                } catch (ReflectiveOperationException | RuntimeException closed) {
                    // A field that cannot be opened is a limb not found.
                }
            }
        }

        return build(legs, arms, true);
    }

    /**
     * Dec 6 - where to cuff each SLOPING leg of a mob as it is drawn right now: a point three quarters of the way down
     * each leg, with half the leg's thickness. Tester: "spiders still seem to have an issue" - the eight cuffs hung in
     * the air under the body. A spider's legs are filed lying flat and are only swung out and down when it is drawn, so
     * the model read at rest ({@link #of}) says nothing true about where they are, and the old layout guessed from the
     * hitbox. This reads the LIVE model straight after the mob has been drawn, when its parts hold this mob's own pose.
     *
     * @return one {x, y, z, half thickness} per leg, in blocks at the model's own size, feet at 0, facing +Z; empty if
     *         the mob is not drawn with a vanilla part tree (the caller keeps its hitbox layout)
     */
    public static float[][] liveAnkles(LivingEntity entity) {
        try {
            var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);

            if (
                !(renderer instanceof LivingEntityRenderer<?, ?> living) || !(living.getModel() instanceof HierarchicalModel<?> tree)
            ) {
                return new float[0][];
            }

            var ankles = new LinkedHashMap<String, float[]>();

            tree.root().visit(new PoseStack(), (pose, path, index, cube) -> {
                var end = 0;

                for (var segment : path.split("/")) {
                    end += segment.length() + 1;

                    if (isLeg(segment)) {
                        var limb = path.substring(0, Math.min(path.length(), end - 1));
                        var ankle = ankle(pose.pose(), cube);
                        var known = ankles.get(limb);

                        // A leg in several pieces is cuffed on the piece that reaches lowest.
                        if (known == null || ankle[4] < known[4]) {
                            ankles.put(limb, ankle);
                        }

                        return;
                    }
                }
            });

            return ankles.values().toArray(new float[0][]);
        } catch (RuntimeException | LinkageError unreadable) {
            return new float[0][];
        }
    }

    /**
     * One leg piece: {x, y, z, half thickness, height of its lower end}, the point three quarters of the way down it.
     */
    private static float[] ankle(Matrix4f pose, ModelPart.Cube cube) {
        float[] min = { cube.minX, cube.minY, cube.minZ };
        float[] max = { cube.maxX, cube.maxY, cube.maxZ };
        var longest = 0;

        for (var axis = 1; axis < 3; axis++) {
            if (max[axis] - min[axis] > max[longest] - min[longest]) {
                longest = axis;
            }
        }

        var thick = 0.0F;
        var near = new Vector3f();
        var far = new Vector3f();

        for (var axis = 0; axis < 3; axis++) {
            var middle = (min[axis] + max[axis]) * 0.5F;

            near.setComponent(axis, axis == longest ? min[axis] : middle);
            far.setComponent(axis, axis == longest ? max[axis] : middle);

            if (axis != longest) {
                thick = Math.max(thick, max[axis] - min[axis]);
            }
        }

        pose.transformPosition(near.mul(1.0F / 16.0F));
        pose.transformPosition(far.mul(1.0F / 16.0F));

        // The same frame as partBox: drawn flipped (y down), lifted 1.501 blocks, turned half round.
        var nearY = 1.501F - near.y;
        var farY = 1.501F - far.y;
        var top = nearY >= farY ? near : far;
        var foot = nearY >= farY ? far : near;
        var x = Mth.lerp(0.75F, top.x, foot.x);
        var y = Mth.lerp(0.75F, 1.501F - top.y, 1.501F - foot.y);
        var z = Mth.lerp(0.75F, -top.z, -foot.z);

        return new float[] { x, y, z, thick / 32.0F, Math.min(nearY, farY) };
    }

    /** One cube of a vanilla part, in the bands' frame. */
    private static float[] partBox(Matrix4f pose, ModelPart.Cube cube) {
        var box = emptyBox();
        var corner = new Vector3f();

        for (var c = 0; c < 8; c++) {
            corner.set(
                (c & 1) == 0 ? cube.minX : cube.maxX,
                (c & 2) == 0 ? cube.minY : cube.maxY,
                (c & 4) == 0 ? cube.minZ : cube.maxZ
            ).mul(1.0F / 16.0F);
            pose.transformPosition(corner);
            // A vanilla model is drawn flipped (y down, its front to -Z), lifted 1.501 blocks, then turned half round.
            grow(box, corner.x, 1.501F - corner.y, -corner.z);
        }

        return box;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bone models (GeckoLib, AzureLib, BLib), by reflection
    // ---------------------------------------------------------------------------------------------------------------

    /** {@return the top bones of the model this renderer draws the mob with, or null if it is not a bone model} */
    private static List<?> topLevelBones(EntityRenderer<?> renderer, LivingEntity entity) {
        // GeckoLib: renderer.getGeoModel().getBakedModel(model.getModelResource(entity)).topLevelBones()
        var geoModel = call(renderer, "getGeoModel");

        if (geoModel != null) {
            Object resource = null;
            // A renderer that draws one mob as another (a "replaced" renderer) keeps its own stand-in to ask with.
            var standIn = call(renderer, "getAnimatable");

            for (var method : geoModel.getClass().getMethods()) {
                if (method.getName().equals("getModelResource") && method.getParameterCount() == 1) {
                    try {
                        resource = method.invoke(geoModel, entity);
                    } catch (ReflectiveOperationException | RuntimeException refused) {
                        try {
                            resource = standIn == null ? null : method.invoke(geoModel, standIn);
                        } catch (ReflectiveOperationException | RuntimeException refusedAgain) {
                            resource = null;
                        }
                    }

                    if (resource != null) {
                        break;
                    }
                }
            }

            if (resource != null) {
                for (var method : geoModel.getClass().getMethods()) {
                    if (method.getName().equals("getBakedModel") && method.getParameterCount() == 1) {
                        try {
                            var baked = method.invoke(geoModel, resource);

                            if (baked != null && call(baked, "topLevelBones") instanceof List<?> bones) {
                                return bones;
                            }

                            if (baked != null && call(baked, "getTopLevelBones") instanceof List<?> bones) {
                                return bones;
                            }
                        } catch (ReflectiveOperationException | RuntimeException refused) {
                            // Try the next overload.
                        }
                    }
                }
            }

            return null;
        }

        // AzureLib and BLib: the renderer's "provider" field, provideBakedModel(entity, entity).getTopLevelBones()
        for (Class<?> type = renderer.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                var field = type.getDeclaredField("provider");

                field.setAccessible(true);

                var provider = field.get(renderer);

                if (provider == null) {
                    return null;
                }

                for (var method : provider.getClass().getMethods()) {
                    if (method.getName().equals("provideBakedModel") && method.getParameterCount() == 2) {
                        var baked = method.invoke(provider, entity, entity);

                        return baked != null && call(baked, "getTopLevelBones") instanceof List<?> bones ? bones : null;
                    }
                }

                return null;
            } catch (NoSuchFieldException notHere) {
                // Look in the parent class.
            } catch (ReflectiveOperationException | RuntimeException refused) {
                return null;
            }
        }

        return null;
    }

    private static Legs fromBones(List<?> topLevelBones) {
        var legs = new LinkedHashMap<String, List<float[]>>();
        var arms = new LinkedHashMap<String, List<float[]>>();

        for (var bone : topLevelBones) {
            walkBone(bone, new Matrix4f(), null, legs, arms, 0);
        }

        return build(legs, arms, false);
    }

    /**
     * Walks a bone and everything under it, posed as it stands. {@code limb} is the leg or arm being gathered, or null
     * while still looking for one.
     */
    private static void walkBone(
        Object bone,
        Matrix4f parent,
        List<float[]> limb,
        Map<String, List<float[]>> legs,
        Map<String, List<float[]>> arms,
        int depth
    ) {
        if (bone == null || depth > 32 || Boolean.TRUE.equals(call(bone, "isHidden"))) {
            return;
        }

        // As the libraries pose a bone (their RenderUtil.prepMatrixForBone): moved, then turned Z, Y, X and scaled
        // about
        // its pivot.
        var pivotX = number(bone, "getPivotX") / 16.0F;
        var pivotY = number(bone, "getPivotY") / 16.0F;
        var pivotZ = number(bone, "getPivotZ") / 16.0F;
        var matrix = new Matrix4f(parent)
            .translate(-number(bone, "getPosX") / 16.0F, number(bone, "getPosY") / 16.0F, number(bone, "getPosZ") / 16.0F)
            .translate(pivotX, pivotY, pivotZ)
            .rotateZ(number(bone, "getRotZ"))
            .rotateY(number(bone, "getRotY"))
            .rotateX(number(bone, "getRotX"))
            .scale(scaleOf(bone, "getScaleX"), scaleOf(bone, "getScaleY"), scaleOf(bone, "getScaleZ"))
            .translate(-pivotX, -pivotY, -pivotZ);

        if (limb == null && call(bone, "getName") instanceof String name) {
            if (isLeg(name)) {
                limb = legs.computeIfAbsent(name, key -> new ArrayList<>());
            } else if (isArm(name)) {
                limb = arms.computeIfAbsent(name, key -> new ArrayList<>());
            }
        }

        if (limb != null && call(bone, "getCubes") instanceof List<?> cubes) {
            for (var cube : cubes) {
                var box = boneCubeBox(matrix, cube);

                if (box != null) {
                    limb.add(box);
                }
            }
        }

        if (call(bone, "getChildBones") instanceof List<?> children) {
            for (var child : children) {
                walkBone(child, matrix, limb, legs, arms, depth + 1);
            }
        }
    }

    /** One cube of a bone, in the bands' frame; null if it cannot be read. */
    private static float[] boneCubeBox(Matrix4f boneMatrix, Object cube) {
        var matrix = new Matrix4f(boneMatrix);

        // A cube may be turned about its own pivot (Z, Y, X).
        if (call(cube, "pivot") instanceof Vec3 pivot && call(cube, "rotation") instanceof Vec3 rotation) {
            if (rotation.x != 0.0 || rotation.y != 0.0 || rotation.z != 0.0) {
                matrix.translate((float) pivot.x / 16.0F, (float) pivot.y / 16.0F, (float) pivot.z / 16.0F)
                    .rotateZ((float) rotation.z)
                    .rotateY((float) rotation.y)
                    .rotateX((float) rotation.x)
                    .translate((float) -pivot.x / 16.0F, (float) -pivot.y / 16.0F, (float) -pivot.z / 16.0F);
            }
        }

        if (!(call(cube, "quads") instanceof Object[] quads)) {
            return null;
        }

        var box = emptyBox();
        var point = new Vector3f();
        var any = false;

        for (var quad : quads) {
            if (quad == null || !(call(quad, "vertices") instanceof Object[] vertices)) {
                continue;
            }

            for (var vertex : vertices) {
                if (vertex != null && call(vertex, "position") instanceof Vector3f position) {
                    matrix.transformPosition(position, point);
                    // A bone model stands feet at 0 with its front to -Z, and is drawn turned half round.
                    grow(box, -point.x, point.y, -point.z);
                    any = true;
                }
            }
        }

        return any ? box : null;
    }

    private static float number(Object target, String method) {
        return call(target, method) instanceof Number value ? value.floatValue() : 0.0F;
    }

    private static float scaleOf(Object target, String method) {
        return call(target, method) instanceof Number value && value.floatValue() != 0.0F ? value.floatValue() : 1.0F;
    }

    /** Calls a public no-argument method by name, or null: the method is looked up once for each class. */
    private static Object call(Object target, String name) {
        if (target == null) {
            return null;
        }

        var type = target.getClass();
        var key = type.getName() + '#' + name;
        var method = METHODS.get(key);

        if (method == null) {
            try {
                method = type.getMethod(name);
                method.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException none) {
                method = MISSING;
            }

            METHODS.put(key, method);
        }

        if (method == MISSING) {
            return null;
        }

        try {
            return method.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException refused) {
            return null;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Boxes
    // ---------------------------------------------------------------------------------------------------------------

    private static float[] emptyBox() {
        return new float[] {
            Float.MAX_VALUE,
            Float.MAX_VALUE,
            Float.MAX_VALUE,
            -Float.MAX_VALUE,
            -Float.MAX_VALUE,
            -Float.MAX_VALUE };
    }

    private static void grow(float[] box, float x, float y, float z) {
        box[0] = Math.min(box[0], x);
        box[1] = Math.min(box[1], y);
        box[2] = Math.min(box[2], z);
        box[3] = Math.max(box[3], x);
        box[4] = Math.max(box[4], y);
        box[5] = Math.max(box[5], z);
    }

    private static Legs build(Map<String, List<float[]>> legs, Map<String, List<float[]>> arms, boolean rendererScaled) {
        var legBoxes = toArray(legs);
        var armBoxes = toArray(arms);

        // Two to eight legs is a mob; anything else is a model this does not understand.
        if (legBoxes.length < 2 || legBoxes.length > 8) {
            return Legs.NONE;
        }

        return new Legs(legBoxes, armBoxes.length > 8 ? new float[0][][] : armBoxes, rendererScaled);
    }

    private static float[][][] toArray(Map<String, List<float[]>> limbs) {
        var out = new ArrayList<float[][]>();

        for (var boxes : limbs.values()) {
            if (!boxes.isEmpty()) {
                out.add(boxes.toArray(new float[0][]));
            }
        }

        return out.toArray(new float[0][][]);
    }
}
