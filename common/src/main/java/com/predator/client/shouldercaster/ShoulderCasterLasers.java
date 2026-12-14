package com.predator.client.shouldercaster;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.predator.client.vision.PredatorVisionPostEffects;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The shoulder caster's three laser sights, barrel to target, whose red dots form a triangle that closes with the lock.
 * The shooter in first person sees {@link ShoulderCasterReticle} instead. Normally drawn in the world pass with
 * vanilla's lightning type ({@link #renderInWorld}); while a vision mode runs, drawn after it
 * ({@link #renderOverVision}) so they stay red. The depth is gone by then, so walls are found by block traces from the
 * camera along the middle line of the three beams, shared by all three and kept for one game tick.
 */
public final class ShoulderCasterLasers {

    /** Red. */
    private static final int RED = 255;

    private static final int GREEN = 30;

    private static final int BLUE = 20;

    /** The beam's half width, blocks. */
    private static final double BEAM = 0.006D;

    /** The dot's half size, blocks, and its glow's. */
    private static final double DOT = 0.022D;

    private static final double GLOW = 0.055D;

    /** The triangle's radius once locked, and how much wider it starts, blocks. */
    private static final double LOCKED_RADIUS = 0.07D;

    private static final double OPEN_RADIUS = 0.45D;

    /** How far the three beams start apart at the barrel. */
    private static final double MUZZLE_SPREAD = 0.012D;

    /** Over the vision: how far apart the beam is tested for walls, blocks, and the most tests one beam gets. */
    private static final double OCCLUSION_STEP = 1.0D;

    private static final int MAX_OCCLUSION_SAMPLES = 40;

    /**
     * Over the vision: each shooter's wall tests (the last entry is the dots), traced once per game tick along the
     * middle line and shared by the three beams, which run a hair apart. Per frame and per beam it was hundreds of
     * block traces.
     */
    private static final java.util.Map<Integer, boolean[]> OCCLUSION = new java.util.HashMap<>();

    private static long occlusionTick = Long.MIN_VALUE;

    /** The level the cached tests belong to, by identity (no reference kept, so an old world is never held). */
    private static int occlusionLevel;

    private ShoulderCasterLasers() {
        throw new UnsupportedOperationException();
    }

    /** Where the quads go: the world pass's buffer, or the one drawn over the vision. */
    private interface Sink {

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int alpha);
    }

    /**
     * The world pass: draws every shoulder caster's lasers - unless a vision mode is running, when
     * {@link #renderOverVision} draws them instead.
     *
     * @param partialTick the frame's partial tick
     */
    public static void renderInWorld(float partialTick) {
        var minecraft = Minecraft.getInstance();

        if (minecraft.level == null || PredatorVisionPostEffects.isRunning() || !anyShowing(minecraft)) {
            return;
        }

        var buffers = minecraft.renderBuffers().bufferSource();
        var consumer = buffers.getBuffer(RenderType.lightning());
        var camera = CasterCameraMatrices.cameraPosition();

        drawAll(minecraft, minecraft.level, partialTick, false, (a, b, c, d, alpha) -> {
            // Both windings: the type culls.
            vertex(consumer, camera, a, alpha);
            vertex(consumer, camera, b, alpha);
            vertex(consumer, camera, c, alpha);
            vertex(consumer, camera, d, alpha);
            vertex(consumer, camera, d, alpha);
            vertex(consumer, camera, c, alpha);
            vertex(consumer, camera, b, alpha);
            vertex(consumer, camera, a, alpha);
        });

        buffers.endBatch(RenderType.lightning());
    }

    /**
     * After the vision has coloured the frame: draws the lasers in their own red, when a vision mode is running.
     *
     * @param partialTick the frame's partial tick
     */
    public static void renderOverVision(float partialTick) {
        var minecraft = Minecraft.getInstance();

        if (
            minecraft.level == null || !CasterCameraMatrices.isValid() || !ShoulderCasterState.levelDrawnThisFrame()
                || !PredatorVisionPostEffects.isRunning() || !anyShowing(minecraft)
        ) {
            return;
        }

        var camera = CasterCameraMatrices.cameraPosition();
        var builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // One winding: culling is off here, and two would add the same light twice.
        drawAll(minecraft, minecraft.level, partialTick, true, (a, b, c, d, alpha) -> {
            vertex(builder, camera, a, alpha);
            vertex(builder, camera, b, alpha);
            vertex(builder, camera, c, alpha);
            vertex(builder, camera, d, alpha);
        });

        var mesh = builder.build();

        if (mesh == null) {
            return;
        }

        // The world's camera again - by now the projection is the hand's and the camera turn has been popped.
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(CasterCameraMatrices.projection(), VertexSorting.DISTANCE_TO_ORIGIN);
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(CasterCameraMatrices.frustum());
        RenderSystem.applyModelViewMatrix();

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        BufferUploader.drawWithShader(mesh);

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    private static boolean anyShowing(Minecraft minecraft) {
        for (var player : minecraft.level.players()) {
            if (shows(minecraft, player) && ShoulderCasterState.targetOf(player) >= 0) {
                return true;
            }
        }

        return false;
    }

    private static void drawAll(Minecraft minecraft, ClientLevel level, float partialTick, boolean traceWalls, Sink sink) {
        if (traceWalls && (level.getGameTime() != occlusionTick || System.identityHashCode(level) != occlusionLevel)) {
            OCCLUSION.clear();
            occlusionTick = level.getGameTime();
            occlusionLevel = System.identityHashCode(level);
        }

        for (var player : level.players()) {
            if (!shows(minecraft, player)) {
                continue;
            }

            var target = level.getEntity(ShoulderCasterState.targetOf(player));

            if (target == null || target == player) {
                continue;
            }

            draw(
                level,
                sink,
                traceWalls,
                player.getId(),
                ShoulderCasterState.muzzle(player, partialTick),
                target.getPosition(partialTick),
                target.getBbWidth(),
                target.getBbHeight(),
                ShoulderCasterState.lockProgress(player, partialTick)
            );
        }
    }

    private static boolean shows(Minecraft minecraft, AbstractClientPlayer player) {
        // The shooter's own view in first person is the reticle's.
        if (player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) {
            return false;
        }

        return player.isAlive() && !player.isSpectator() && ShoulderCaster.activeSlot(GauntletItem.equipped(player)) >= 0;
    }

    private static void draw(
        ClientLevel level,
        Sink sink,
        boolean traceWalls,
        int shooter,
        Vec3 muzzle,
        Vec3 feet,
        float width,
        float height,
        float progress
    ) {
        var center = feet.add(0.0D, height * 0.5D, 0.0D);
        var direction = center.subtract(muzzle);

        if (direction.lengthSqr() < 1.0E-4D) {
            return;
        }

        direction = direction.normalize();

        // The triangle's plane faces the shooter; one corner up.
        var up = new Vec3(0.0D, 1.0D, 0.0D);
        var side = direction.cross(up);

        if (side.lengthSqr() < 1.0E-6D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }

        side = side.normalize();
        up = side.cross(direction).normalize();

        // On the target's near side, a touch out from it so the dots are not inside its skin.
        var surface = center.subtract(direction.scale(width * 0.5D + 0.02D));
        var closing = 1.0F - progress;
        var radius = LOCKED_RADIUS + OPEN_RADIUS * closing * closing;
        var camera = CasterCameraMatrices.cameraPosition();
        var left = new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getLeftVector());
        var cameraUp = new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getUpVector());
        var mask = traceWalls ? occlusion(level, camera, shooter, muzzle, surface) : null;

        for (var corner = 0; corner < 3; corner++) {
            var angle = Math.toRadians(90.0D + corner * 120.0D);
            var offset = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            var end = surface.add(offset.scale(radius));
            var start = muzzle.add(offset.scale(MUZZLE_SPREAD));

            if (traceWalls) {
                beamTraced(sink, camera, start, end, mask, 150);

                if (mask[mask.length - 1]) {
                    billboard(sink, left, cameraUp, end, GLOW, 70);
                    billboard(sink, left, cameraUp, end, DOT, 255);
                }
            } else {
                beam(sink, camera, start, end, 150);
                billboard(sink, left, cameraUp, end, GLOW, 70);
                billboard(sink, left, cameraUp, end, DOT, 255);
            }
        }
    }

    /**
     * {@return the shooter's wall tests along the middle line, muzzle to target: one per step, then one for the dots}
     * Traced the first time in a game tick, then reused for the rest of that tick's frames.
     */
    private static boolean[] occlusion(ClientLevel level, Vec3 camera, int shooter, Vec3 start, Vec3 end) {
        var cached = OCCLUSION.get(shooter);

        if (cached != null) {
            return cached;
        }

        var length = start.distanceTo(end);
        var samples = (int) Math.min(MAX_OCCLUSION_SAMPLES, Math.max(2, Math.ceil(length / OCCLUSION_STEP) + 1));
        var mask = new boolean[samples + 1];

        for (var i = 0; i < samples; i++) {
            mask[i] = inView(level, camera, start.lerp(end, (double) i / (samples - 1)));
        }

        mask[samples] = inView(level, camera, end);
        OCCLUSION.put(shooter, mask);
        return mask;
    }

    /**
     * A beam drawn only where the camera can see it: the shared wall tests along it, each clear run drawn as one
     * ribbon.
     */
    private static void beamTraced(Sink sink, Vec3 camera, Vec3 start, Vec3 end, boolean[] mask, int alpha) {
        var samples = mask.length - 1;
        var runStart = -1.0D;
        var previous = 0.0D;

        for (var i = 0; i < samples; i++) {
            var t = (double) i / (samples - 1);
            var visible = mask[i];

            if (visible && runStart < 0.0D) {
                // A run begins halfway back to the last hidden test, so it meets the wall rather than stopping short.
                runStart = i == 0 ? 0.0D : (previous + t) * 0.5D;
            } else if (!visible && runStart >= 0.0D) {
                beam(sink, camera, start.lerp(end, runStart), start.lerp(end, (previous + t) * 0.5D), alpha);
                runStart = -1.0D;
            }

            previous = t;
        }

        if (runStart >= 0.0D) {
            beam(sink, camera, start.lerp(end, runStart), end, alpha);
        }
    }

    /** {@return whether nothing solid stands between the camera and a point} */
    private static boolean inView(ClientLevel level, Vec3 camera, Vec3 point) {
        // Stopped just short of the point, so the block a dot sits against does not count as in the way.
        var to = point.subtract(camera);
        var distance = to.length();

        if (distance < 0.05D) {
            return true;
        }

        var stop = camera.add(to.scale((distance - 0.05D) / distance));
        var hit = level.clip(new ClipContext(camera, stop, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** A ribbon from start to end, turned to face the camera. */
    private static void beam(Sink sink, Vec3 camera, Vec3 start, Vec3 end, int alpha) {
        var along = end.subtract(start);
        var toCamera = start.add(end).scale(0.5D).subtract(camera);
        var side = along.cross(toCamera);

        if (side.lengthSqr() < 1.0E-12D) {
            return;
        }

        side = side.normalize().scale(BEAM);
        sink.quad(start.add(side), start.subtract(side), end.subtract(side), end.add(side), alpha);
    }

    /** A square at a point, facing the camera. */
    private static void billboard(Sink sink, Vec3 left, Vec3 up, Vec3 at, double size, int alpha) {
        var l = left.scale(size);
        var u = up.scale(size);
        sink.quad(at.add(l).add(u), at.add(l).subtract(u), at.subtract(l).subtract(u), at.subtract(l).add(u), alpha);
    }

    private static void vertex(VertexConsumer consumer, Vec3 camera, Vec3 point, int alpha) {
        consumer.addVertex((float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z))
            .setColor(RED, GREEN, BLUE, alpha);
    }
}
