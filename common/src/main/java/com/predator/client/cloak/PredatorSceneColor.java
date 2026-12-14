package com.predator.client.cloak;

import com.blib.internal.client.posteffect.BLibIrisCompat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.predator.PredatorResources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A copy of the scene taken just before entities are drawn, exposed as a texture so the cloak's refraction can sample
 * what is behind the body; a framebuffer cannot be sampled while drawing into it.
 * <p>
 * Captured before entities so the cloak never refracts its own last frame; the cost is that mobs behind a cloaked
 * hunter don't bend. Under a shader pack {@link #isAvailable()} is false and the cloak uses its pack-ghost path.
 */
public final class PredatorSceneColor extends AbstractTexture {

    public static final ResourceLocation LOCATION = PredatorResources.location("scene_color_snapshot");

    private static PredatorSceneColor instance;

    private static boolean capturedThisFrame;

    /** Weak, so a left world is not kept in memory at the title screen. */
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> lastLevel =
        new java.lang.ref.WeakReference<>(null);

    private static boolean renderingLevel;

    private int width;

    private int height;

    private PredatorSceneColor() {}

    private static PredatorSceneColor instance() {
        if (instance == null) {
            instance = new PredatorSceneColor();
            Minecraft.getInstance().getTextureManager().register(LOCATION, instance);
        }

        return instance;
    }

    /**
     * Field kill switch: {@code -Dpredator.cloak.refraction=false}. This capture was cleared as a cause of the Fabric
     * 0xC0000409 world-join crash; flip this flag on an affected machine before suspecting it again.
     */
    private static final boolean REFRACTION_ENABLED = !"false".equals(System.getProperty("predator.cloak.refraction"));

    private static boolean disabledAfterFailure;

    /** {@return whether the snapshot holds usable scene colour for this frame} */
    public static boolean isAvailable() {
        // Pack active, not mod active: Iris merely being installed must not turn refraction off.
        return REFRACTION_ENABLED
            && !disabledAfterFailure
            && capturedThisFrame
            && !BLibIrisCompat.isShaderPackActive();
    }

    /**
     * A new world (join, dimension change) or none (disconnect). Entity ids are reassigned, so the id-keyed caches are
     * cleared (stale cloak or net state would land on strangers), and the scene texture is released since the reload on
     * join closes it. Called before the new world's packets, so their cloak and mud states are not wiped afterwards.
     */
    public static void onWorldChange(@org.jetbrains.annotations.Nullable net.minecraft.client.multiplayer.ClientLevel newLevel) {
        lastLevel = new java.lang.ref.WeakReference<>(newLevel);
        capturedThisFrame = false;
        renderingLevel = false;
        if (instance != null) {
            instance.releaseId();
            instance = null;
        }
        PredatorCloakClientState.clear();
        PredatorCloakSounds.clear();
        com.predator.client.effect.PredatorMudClientState.clear();
        com.predator.client.handcaster.CasterChargeClientState.clear();
        // Each hold loop pins its shooter's world; ids are reused too.
        com.predator.client.sound.CasterChargeLoopSounds.clear();

        // Entity ids are reused across worlds, so a stale netted set would net an unrelated mob.
        com.predator.client.net.ClientNetState.clear();
        com.predator.common.gameplay.shackle.Shackles.clearClient();
        com.predator.common.gameplay.whip.WhipGrapple.clearClient();

        // A resource pack may change texture resolutions between worlds.
        com.predator.client.render.net.NetTextureScale.clear();
        com.predator.client.render.net.VillagerHatMeta.clear();
        // Read from the mobs' models, which a resource pack can change between worlds.
        com.predator.client.render.shackle.ShackleLegs.clear();
    }

    /** Copies the whole screen; for callers without the camera. */
    public static void capture() {
        capture(null, null, null);
    }

    /**
     * Copies the current colour attachment into the scratch texture. Called once per frame from
     * {@code MixinLevelRenderer_SceneColorCapture}, immediately before the entity pass.
     */
    public static void capture(
        net.minecraft.client.@org.jetbrains.annotations.Nullable Camera camera,
        org.joml.@org.jetbrains.annotations.Nullable Matrix4f viewMatrix,
        org.joml.@org.jetbrains.annotations.Nullable Matrix4f projectionMatrix
    ) {
        // Veil probe; free when the probe flag is off. See PredatorVeilProbe.
        PredatorVeilProbe.tick();

        capturedThisFrame = false;

        var minecraft = Minecraft.getInstance();

        // Normally already done by MixinMinecraft_PredatorWorldChange before the new world's packets arrive; this is
        // the fallback.
        if (minecraft.level != lastLevel.get()) {
            onWorldChange(minecraft.level);
        }

        if (BLibIrisCompat.isShaderPackActive()) {
            return;
        }

        var mainTarget = minecraft.getMainRenderTarget();
        var targetWidth = mainTarget.width;
        var targetHeight = mainTarget.height;

        if (targetWidth <= 0 || targetHeight <= 0) {
            return;
        }

        renderingLevel = true;

        if (!REFRACTION_ENABLED || disabledAfterFailure) {
            return;
        }

        // Copy only what a visible cloak needs: region() is null when no cloaked entity is on screen (no copy), the
        // padded rectangle around the visible ones, or the whole screen when the projection can't be trusted.
        var region = region(minecraft, camera, viewMatrix, projectionMatrix, targetWidth, targetHeight);

        if (region == null) {
            return;
        }

        try {
            var texture = instance();

            if (texture.width != targetWidth || texture.height != targetHeight) {
                com.mojang.blaze3d.platform.TextureUtil.prepareImage(texture.getId(), targetWidth, targetHeight);
                texture.width = targetWidth;
                texture.height = targetHeight;
            }

            // glCopyTexSubImage2D reads the READ framebuffer, which under Sodium may not be the main target, so pin
            // it and restore afterwards (36008 = GL_READ_FRAMEBUFFER, 36010 = its binding). The binding is only
            // queried when Veil may have swapped it, since glGetInteger can stall the pipeline.
            var previousReadFramebuffer = READ_BINDING_MAY_DIFFER
                ? org.lwjgl.opengl.GL11.glGetInteger(36010)
                : mainTarget.frameBufferId;
            com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(36008, mainTarget.frameBufferId);

            var activeTexture = com.mojang.blaze3d.platform.GlStateManager._getActiveTexture();
            var previousBinding = RenderSystem.getShaderTexture(0);
            RenderSystem.bindTexture(texture.getId());

            // Same offset in the texture as on screen, so the ripple samples it exactly as it would a full copy.
            org.lwjgl.opengl.GL11.glCopyTexSubImage2D(3553, 0, region[0], region[1], region[0], region[1], region[2], region[3]);

            RenderSystem.bindTexture(previousBinding);
            com.mojang.blaze3d.platform.GlStateManager._activeTexture(activeTexture);
            com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(36008, previousReadFramebuffer);

            capturedThisFrame = true;
        } catch (Throwable throwable) {
            // One failure disables refraction for the session; the silhouette and ripple carry on.
            disabledAfterFailure = true;
            com.predator.Predator.LOGGER.warn("[PredatorSceneColor] scene capture failed; refraction disabled for this session", throwable);
        }
    }

    /** A cloaked entity further than this (blocks) is never copied for. */
    private static final double CLOAK_COPY_RANGE = 96.0;

    /** Grow each cloaked entity's box by this much (blocks) for poses, weapons and dreadlocks past the box. */
    private static final double BOX_GROWTH = 0.6;

    /** Extra screen padding (pixels) past the furthest point the refraction samples. */
    private static final int MIN_PADDING_PIXELS = 48;

    /** Above this share of the screen, the whole screen is copied. */
    private static final double FULL_COPY_SHARE = 0.6;

    /** Whether something other than vanilla may have changed the read framebuffer (Veil's own buffers). */
    private static final boolean READ_BINDING_MAY_DIFFER = classExists("foundry.veil.Veil");

    /**
     * {@return the screen rectangle to copy as {x, y, width, height} in framebuffer pixels (origin bottom-left), or
     * null when no cloaked entity is visible} <p> Falls back to the whole screen when the projection can't be trusted
     * (no matrices, camera inside a box, a box straddling the camera plane) or the area covers most of the screen. Too
     * large only costs time.
     */
    private static int @org.jetbrains.annotations.Nullable [] region(
        Minecraft minecraft,
        net.minecraft.client.@org.jetbrains.annotations.Nullable Camera camera,
        org.joml.@org.jetbrains.annotations.Nullable Matrix4f viewMatrix,
        org.joml.@org.jetbrains.annotations.Nullable Matrix4f projectionMatrix,
        int width,
        int height
    ) {
        var ids = PredatorCloakClientState.cloakedIds();

        if (ids.isEmpty() || minecraft.level == null) {
            return null;
        }

        var full = new int[] { 0, 0, width, height };

        if (camera == null || viewMatrix == null || projectionMatrix == null) {
            return anyCloakedNear(minecraft, minecraft.gameRenderer.getMainCamera().getPosition()) ? full : null;
        }

        var cameraPos = camera.getPosition();
        var viewProjection = new org.joml.Matrix4f(projectionMatrix).mul(viewMatrix);
        var corner = new org.joml.Vector4f();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        var anyVisible = false;

        for (var id : ids) {
            var entity = minecraft.level.getEntity(id);

            // Only an entity that really is cloaked; a reused id may now belong to someone else.
            if (
                !(entity instanceof net.minecraft.world.entity.LivingEntity living)
                    || !PredatorCloakClientState.isCloaked(living)
                    || entity.distanceToSqr(cameraPos) > CLOAK_COPY_RANGE * CLOAK_COPY_RANGE
            ) {
                continue;
            }

            // Grow for overhanging parts, and by its speed so a fast mover is covered wherever it is drawn this frame.
            var growth = BOX_GROWTH + entity.getDeltaMovement().length() * 2.0;
            var box = entity.getBoundingBox().inflate(growth);

            if (box.contains(cameraPos)) {
                return full;
            }

            double eMinX = Double.MAX_VALUE, eMinY = Double.MAX_VALUE, eMaxX = -Double.MAX_VALUE, eMaxY = -Double.MAX_VALUE;
            var behind = 0;

            for (var i = 0; i < 8; i++) {
                corner.set(
                    (float) (((i & 1) == 0 ? box.minX : box.maxX) - cameraPos.x),
                    (float) (((i & 2) == 0 ? box.minY : box.maxY) - cameraPos.y),
                    (float) (((i & 4) == 0 ? box.minZ : box.maxZ) - cameraPos.z),
                    1.0F
                );
                viewProjection.transform(corner);

                if (corner.w <= 0.05F) {
                    behind++;
                    continue;
                }

                var ndcX = corner.x / corner.w;
                var ndcY = corner.y / corner.w;
                eMinX = Math.min(eMinX, ndcX);
                eMaxX = Math.max(eMaxX, ndcX);
                eMinY = Math.min(eMinY, ndcY);
                eMaxY = Math.max(eMaxY, ndcY);
            }

            if (behind == 8) {
                continue; // wholly behind the camera
            }

            if (behind > 0) {
                return full; // straddles the camera plane - its screen extent is unbounded
            }

            if (eMaxX < -1.0 || eMinX > 1.0 || eMaxY < -1.0 || eMinY > 1.0) {
                continue; // wholly off screen
            }

            // The lens pushes each sample out from the wearer's centre (up to 1 + strength times as far), plus the
            // normal nudge and ripple, so the copy must reach where the samples land, not just the body's own box.
            corner.set(
                (float) (entity.getX() - cameraPos.x),
                (float) (entity.getY() + entity.getBbHeight() * 0.5 - cameraPos.y),
                (float) (entity.getZ() - cameraPos.z),
                1.0F
            );
            viewProjection.transform(corner);

            if (corner.w <= 0.05F) {
                return full;
            }

            var centreX = corner.x / corner.w;
            var centreY = corner.y / corner.w;
            var reach = 1.0 + PredatorCloakRendering.REFRACTION_LENS_STRENGTH;
            var nudge = 2.0 * PredatorCloakRendering.REFRACTION_MAX_NUDGE; // UV to NDC
            var sMinX = Math.min(eMinX, centreX - reach * (centreX - eMinX)) - nudge;
            var sMaxX = Math.max(eMaxX, centreX + reach * (eMaxX - centreX)) + nudge;
            var sMinY = Math.min(eMinY, centreY - reach * (centreY - eMinY)) - nudge;
            var sMaxY = Math.max(eMaxY, centreY + reach * (eMaxY - centreY)) + nudge;
            eMinX = sMinX;
            eMaxX = sMaxX;
            eMinY = sMinY;
            eMaxY = sMaxY;

            anyVisible = true;
            minX = Math.min(minX, eMinX);
            maxX = Math.max(maxX, eMaxX);
            minY = Math.min(minY, eMinY);
            maxY = Math.max(maxY, eMaxY);
        }

        if (!anyVisible) {
            return null;
        }

        // NDC (-1..1) to framebuffer pixels, bottom-left origin - the same origin glCopyTexSubImage2D uses.
        var px0 = (minX * 0.5 + 0.5) * width;
        var px1 = (maxX * 0.5 + 0.5) * width;
        var py0 = (minY * 0.5 + 0.5) * height;
        var py1 = (maxY * 0.5 + 0.5) * height;
        var padX = MIN_PADDING_PIXELS;
        var padY = MIN_PADDING_PIXELS;
        var x0 = Math.max(0, (int) Math.floor(px0 - padX));
        var y0 = Math.max(0, (int) Math.floor(py0 - padY));
        var x1 = Math.min(width, (int) Math.ceil(px1 + padX));
        var y1 = Math.min(height, (int) Math.ceil(py1 + padY));

        if (x1 <= x0 || y1 <= y0) {
            return null;
        }

        if ((double) (x1 - x0) * (y1 - y0) > FULL_COPY_SHARE * width * height) {
            return full;
        }

        return new int[] { x0, y0, x1 - x0, y1 - y0 };
    }

    /** {@return whether any cloaked entity the client knows of is within copy range of a point} */
    private static boolean anyCloakedNear(Minecraft minecraft, net.minecraft.world.phys.Vec3 point) {
        for (var id : PredatorCloakClientState.cloakedIds()) {
            var entity = minecraft.level.getEntity(id);

            if (entity != null && entity.distanceToSqr(point) <= CLOAK_COPY_RANGE * CLOAK_COPY_RANGE) {
                return true;
            }
        }

        return false;
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, PredatorSceneColor.class.getClassLoader());
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    /**
     * {@return whether the world is currently being drawn}
     * <p>
     * Inventory and creative previews also render entities, with GUI matrices where screen-space sampling is
     * meaningless, so the cloak uses the plain silhouette there.
     */
    public static boolean isRenderingLevel() {
        return renderingLevel;
    }

    public static void beginLevelRender() {
        renderingLevel = true;
    }

    public static void endLevelRender() {
        renderingLevel = false;
    }

    /** Marks the copy stale; it is only meaningful within one frame anyway. */
    public static void invalidate() {
        capturedThisFrame = false;
    }

    @Override
    public void load(ResourceManager resourceManager) {
        // Nothing to load: the contents come from the framebuffer.
    }
}
