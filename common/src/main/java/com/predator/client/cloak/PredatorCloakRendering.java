package com.predator.client.cloak;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.predator.PredatorResources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector4f;

/**
 * The single seam every cloaked draw passes through: the render mixin swaps the entity's {@link MultiBufferSource}, so
 * body, armour, held items and any layer a sibling mod adds all route through here.
 * <p>
 * Concealed: the body draws as a faint refracting silhouette with a pulsing shimmer. Shorting out (water or rain): the
 * body draws normally with vanilla's charged-creeper swirl chained on top.
 */
public final class PredatorCloakRendering {

    /**
     * Vanilla's shadow pass; {@code RenderType.entityShadow} is memoized, so it can be compared by identity. It must be
     * matched explicitly because it uses the same {@code NEW_ENTITY} format as model geometry.
     */
    private static final RenderType SHADOW_RENDER_TYPE =
        RenderType.entityShadow(ResourceLocation.withDefaultNamespace("textures/misc/shadow.png"));

    /** Vanilla's charged-creeper shell, reused for the shorting-out arcing. */
    private static final ResourceLocation ENERGY_SWIRL_TEXTURE =
        ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

    /**
     * Alpha the silhouette is driven down to; 8/255 is about 3%. Stacks with the refraction pass. Raise this if the
     * outline is too hard to pick out, or {@code RIPPLE_AMPLITUDE} if the motion does not catch the eye.
     */
    private static final int SILHOUETTE_ALPHA = 8;

    /**
     * Body opacity (0-255) under an active shader pack. Packs run the custom shimmer types through their solid entity
     * program (a black statue), so under a pack the body draws once through vanilla {@code entityTranslucent} instead.
     */
    // Iris discards entity pixels at 10% alpha or less, and some packs cut higher, so 11% vanished on Complementary
    // (Dec 12 tester video). Owner ruling Dec 12: about 25% under packs, plus denser sparks. 64 is about 25%.
    private static final int PACK_GHOST_ALPHA = 64;

    /** Lowest ghost alpha under a pack. The mob dial never goes below it, so mobs get the same 25% as players. */
    private static final int PACK_GHOST_MIN_ALPHA = 64;

    /**
     * Scrolling pattern for the ripple shimmer. Pure white with varying alpha: this pass blends translucently, so any
     * colour in the sheet would tint the wearer.
     */
    private static final ResourceLocation RIPPLE_TEXTURE =
        PredatorResources.location("textures/effect/cloak_ripple.png");

    /**
     * Alpha for the ripple pass, independent of {@link #SILHOUETTE_ALPHA}. Keep it low: higher values make the wearer
     * read as a solid glowing figure.
     */
    private static final int RIPPLE_ALPHA = 8;

    /** Brightness of the shimmer, 0-255, applied as the vertex colour rather than the alpha. */
    private static final int RIPPLE_TINT = 255;

    /** Packed light for full brightness: block 240, sky 240 (same as {@code setUv2(240, 240)}). */
    private static final int FULL_BRIGHT = 240 << 16 | 240;

    /** How far the refraction lens pushes a sample out from the wearer's centre; the scene copy must reach that far. */
    static final float REFRACTION_LENS_STRENGTH = RefractionVertexConsumer.LENS_STRENGTH;

    /** The most the normal nudge and the ripple together move a sample, in screen UV; the copy must cover that too. */
    static final float REFRACTION_MAX_NUDGE = RefractionVertexConsumer.REFRACTION_STRENGTH + RefractionVertexConsumer.RIPPLE_AMPLITUDE;

    private PredatorCloakRendering() {
        throw new UnsupportedOperationException();
    }

    /**
     * Whether the current entity records its cloak passes into replay lanes; {@link #wrap} sets it for every entity.
     * The lanes avoid the "Not building!" crash from opening several non-fixed render types on one buffer source.
     */
    private static boolean replayLanesForCurrentEntity;

    /** 1.0 for players, lower for mobs; see {@link #wrap}. */
    private static float effectIntensityForCurrentEntity = 1.0F;

    private static long lastWrapDiagMillis;

    private static long lastPlayerWrapDiagMillis;

    private static void wrapDiag(Entity entity, String decision) {
        if (!CLOAK_DIAG) {
            return;
        }
        // Players get their own throttle so mob logging can't starve it.
        if (entity instanceof net.minecraft.world.entity.player.Player) {
            if (System.currentTimeMillis() - lastPlayerWrapDiagMillis < 1000L) {
                return;
            }
            lastPlayerWrapDiagMillis = System.currentTimeMillis();
        } else {
            if (System.currentTimeMillis() - lastWrapDiagMillis < 1000L) {
                return;
            }
            lastWrapDiagMillis = System.currentTimeMillis();
        }
        com.predator.Predator.LOGGER.info(
            "[CloakDiag] wrap entity={} id={} clientCloaked={} decision={}",
            entity.getType().toString(),
            entity.getId(),
            entity instanceof LivingEntity l && PredatorCloakClientState.isCloaked(l),
            decision
        );
    }

    /**
     * {@return the buffer source the entity should actually be drawn through, or {@code original} when the cloak is not
     * a factor for this entity or this viewer}
     */
    public static MultiBufferSource wrap(MultiBufferSource original, Entity entity, float partialTicks) {
        // Every entity replays through the recorded lanes (see recordFor). An entity drawn from inside a held-item
        // draw is not part of the body: hand back the untouched source.
        if (renderingHeldItem) {
            return original;
        }

        replayLanesForCurrentEntity = true;

        // Mobs are harder to spot than the player's own F5 view. Applied to the silhouette, ripple and pack-ghost
        // alphas; the refraction stays at full strength.
        effectIntensityForCurrentEntity = entity instanceof net.minecraft.world.entity.player.Player ? 1.0F : 0.45F;
        // Sensors bypass the optical cloak: while the local viewer looks through a vision mode (thermal or EM, seen
        // through their own mask: first person, not a spectator, the same gate the overlay uses), the body renders
        // normally and PredatorVisionClassification decides how it reads. The stored mode alone is not enough: the
        // mask remembers its mode in F5 too.
        if (com.predator.client.vision.PredatorVisionAccessor.isAnyVisionActive()) {
            return original;
        }

        if (!(entity instanceof LivingEntity living) || !PredatorCloakClientState.isCloaked(living)) {
            wrapDiag(entity, "NOT_CLOAKED_ON_CLIENT");
            return original;
        }

        if (PredatorCloakClientState.seesThrough(living)) {
            wrapDiag(entity, "OBSERVER_SEES_THROUGH");
            return original;
        }

        // Under an Iris shader pack the custom shimmer types render as a solid black statue, so the body instead
        // ghosts through the pack's own translucent program and armour is hidden.
        if (com.blib.internal.client.posteffect.BLibIrisCompat.isShaderPackActive()) {
            wrapDiag(entity, "PACK_GHOST");

            // Cloaked yautja shed faint sparks under a pack, since some packs crush low alpha and hide the ghost
            // entirely. Particles go through the pack's own pipeline. Mobs only. This runs per render call (every
            // frame, and again for a shadow pass), so the roll happens at most once per game tick per yautja and the
            // spark rate does not follow the frame rate.
            if (
                entity instanceof com.predator.common.gameplay.entity.living.yautja.Yautja sparkling && sparkling.level() != null
                    && firstSparkRollThisTick(sparkling)
            ) {
                var sparkRandom = sparkling.level().random;

                // About 7 sparks a second (owner ruling Dec 12: easier to track under packs). One in four is a larger
                // glowing end-rod glint so the tell reads at a distance.
                if (sparkRandom.nextFloat() < 0.35F) {
                    sparkling.level()
                        .addParticle(
                            sparkRandom.nextInt(4) == 0
                                ? net.minecraft.core.particles.ParticleTypes.END_ROD
                                : net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                            sparkling.getRandomX(0.6),
                            sparkling.getY() + sparkRandom.nextDouble() * sparkling.getBbHeight(),
                            sparkling.getRandomZ(0.6),
                            0.0,
                            0.0,
                            0.0
                        );
                }
            }
            var packTexture = textureFor(entity);

            if (packTexture == null) {
                return renderType -> new NoOpVertexConsumer();
            }

            return new PackGhostBufferSource(original, packTexture);
        }

        if (living.isInWaterOrRain()) {
            wrapDiag(entity, "SHORTING_OUT");
            return new ShortingOutBufferSource(original);
        }

        // Refraction when a usable scene copy exists; plain silhouette otherwise.
        if (PredatorSceneColor.isAvailable() && PredatorSceneColor.isRenderingLevel()) {
            var bodyTexture = textureFor(entity);
            var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

            if (bodyTexture != null) {
                wrapDiag(entity, "REFRACTING");
                return new RefractingBufferSource(
                    original,
                    PredatorCloakRenderTypes.noOutline(PredatorSceneColor.LOCATION),
                    PredatorCloakRenderTypes.noOutline(bodyTexture),
                    bodyTexture,
                    // The interpolated position the dispatcher draws the body at, so the lens stays centred on a
                    // moving wearer between ticks.
                    (float) (Mth.lerp(partialTicks, entity.xOld, entity.getX()) - camera.x),
                    (float) (Mth.lerp(partialTicks, entity.yOld, entity.getY()) + entity.getBbHeight() * 0.5 - camera.y),
                    (float) (Mth.lerp(partialTicks, entity.zOld, entity.getZ()) - camera.z)
                );
            }
        }

        var texture = textureFor(entity);
        // A colour-only translucent type: one that writes depth makes the near-transparent body reject the water
        // drawn behind it, so the wearer becomes a window through the lake.
        wrapDiag(entity, texture == null ? "NO_BODY_TEXTURE" : "CONCEALED");
        return texture == null ? original : new ConcealedBufferSource(original, PredatorCloakRenderTypes.noOutline(texture), texture);
    }

    /** Game tick of each cloaked yautja's last spark roll, by entity id. */
    private static final it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap LAST_SPARK_TICK =
        new it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap();

    /** {@return true the first time this is asked for this yautja in the current game tick} Render thread only. */
    private static boolean firstSparkRollThisTick(Entity entity) {
        var now = entity.level().getGameTime();

        if (LAST_SPARK_TICK.containsKey(entity.getId()) && LAST_SPARK_TICK.get(entity.getId()) == now) {
            return false;
        }

        // Ids are reused and a world change empties the cloaked set, so ids no longer cloaked are dropped.
        if (LAST_SPARK_TICK.size() > 32) {
            var cloaked = PredatorCloakClientState.cloakedIds();
            LAST_SPARK_TICK.keySet().removeIf((it.unimi.dsi.fastutil.ints.IntPredicate) id -> !cloaked.contains(id));
        }

        LAST_SPARK_TICK.put(entity.getId(), now);
        return true;
    }

    /**
     * The entity's own texture, from the renderer the dispatcher would use. Raw types because {@code getRenderer}
     * returns {@code EntityRenderer<? super E>}.
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static ResourceLocation textureFor(Entity entity) {
        // Yautja variants draw with a suffixed texture, not the renderer config's base one; ask the renderer for it,
        // or isOwnBodyPass rejects every pass and two of three variants vanish.
        if (entity instanceof com.predator.common.gameplay.entity.living.yautja.Yautja yautja) {
            return com.predator.client.render.entity.YautjaRenderer.variantTexture(yautja.getVariant());
        }

        try {
            EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            return renderer == null ? null : renderer.getTextureLocation(entity);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static long armourDiagWindowStart;

    private static int armourDiagCalls;

    /** Armour-model calls that go through the real consumers per wearer before concealing: a full set, one frame. */
    private static final int ARMOUR_WARMUP_CALLS = 4;

    /** Above this many tracked wearers the map is simply restarted; it only costs those wearers one more frame. */
    private static final int ARMOUR_WARMUP_MAX_TRACKED = 4096;

    /** Armour-model calls seen per wearer id, for the level they were counted in. Render thread only. */
    private static final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap ARMOUR_WARMUP = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();

    private static java.lang.ref.WeakReference<net.minecraft.world.level.Level> armourWarmupLevel = new java.lang.ref.WeakReference<>(null);

    /**
     * Counts this armour call for the wearer; true once its first armour renders have gone through the real consumers.
     */
    private static boolean armourWarmedUp(Entity entity) {
        var level = entity.level();

        // A new level (login, dimension change) starts every wearer over, as the old 100-tick session grace did.
        if (armourWarmupLevel.get() != level || ARMOUR_WARMUP.size() > ARMOUR_WARMUP_MAX_TRACKED) {
            ARMOUR_WARMUP.clear();
            armourWarmupLevel = new java.lang.ref.WeakReference<>(level);
        }

        var seen = ARMOUR_WARMUP.get(entity.getId());

        if (seen >= ARMOUR_WARMUP_CALLS) {
            return true;
        }

        ARMOUR_WARMUP.put(entity.getId(), seen + 1);
        return false;
    }

    /**
     * Armour variant of {@link #wrap}. Keeps the armour's own render type and only drives its alpha down: armour UVs
     * are mapped to its own texture, so substituting the wearer's skin comes out as magenta blocks.
     */
    public static MultiBufferSource wrapArmour(MultiBufferSource original, Entity entity) {
        // Diagnostic: armour-model calls per second. Four worn pieces should mean four calls per frame.
        if (CLOAK_DIAG) {
            armourDiagCalls++;
            var now = System.currentTimeMillis();
            if (now - armourDiagWindowStart >= 1000L) {
                var visionGateOpen = com.predator.client.vision.PredatorVisionAccessor.isAnyVisionActive();
                var branch = "ORIGINAL";
                if (visionGateOpen) {
                    branch = "VISION_GATE";
                } else if (entity instanceof LivingEntity armourWearer && PredatorCloakClientState.isCloaked(armourWearer)) {
                    branch = PredatorCloakClientState.seesThrough(armourWearer)
                        ? "SEES_THROUGH"
                        : armourWearer.isInWaterOrRain() ? "SHORTING(original)" : "CONCEALED(hidden)";
                }
                com.predator.Predator.LOGGER.info(
                    "[CloakDiag] armour-model calls in last second: {} (wearer={} branch={})",
                    armourDiagCalls,
                    entity.getType().toString(),
                    branch
                );
                armourDiagWindowStart = now;
                armourDiagCalls = 0;
            }
        }

        // Each wearer's first armour renders in this level go through the real consumers: concealing armour on its
        // very first renders after a cloaked login left it invisible for the whole session. Counted per wearer, not
        // by entity age, so a cloaked wearer walking into view is hidden from its second frame instead of showing
        // its armour for 5 seconds.
        if (!armourWarmedUp(entity)) {
            return original;
        }

        // Same sensor bypass as wrap(): thermal or EM vision seen through the mask shows armour normally.
        if (com.predator.client.vision.PredatorVisionAccessor.isAnyVisionActive()) {
            return original;
        }

        if (!(entity instanceof LivingEntity living) || !PredatorCloakClientState.isCloaked(living)) {
            return original;
        }

        // Same shader-pack rule as the body, but armour draws nothing.
        if (com.blib.internal.client.posteffect.BLibIrisCompat.isShaderPackActive()) {
            return renderType -> new NoOpVertexConsumer();
        }

        if (PredatorCloakClientState.seesThrough(living)) {
            return original;
        }

        // No arcing on armour while shorting out: the swirl texture under armour UVs comes out magenta. The body
        // still arcs; armour renders normally.
        if (living.isInWaterOrRain()) {
            return original;
        }

        // Match the body so the mask never reads as a solid head over a cloaked torso. Armour stays on the
        // silhouette path with an armorEntityGlint shimmer: the glint scales and repeats its UVs, so it tolerates
        // armour UVs where energySwirl would sample garbage, and its EQUAL depth test works because armour writes
        // depth.
        return renderType -> {
            // Same immediate-source hazard as the body path — see ConcealedBufferSource#getBuffer.
            if (!PredatorSceneColor.isRenderingLevel()) {
                return new SilhouetteVertexConsumer(original.getBuffer(renderType));
            }

            return com.mojang.blaze3d.vertex.VertexMultiConsumer.create(
                new SilhouetteVertexConsumer(original.getBuffer(renderType)),
                new RippleVertexConsumer(original.getBuffer(RenderType.armorEntityGlint()))
            );
        };
    }

    /**
     * {@return {@code true} when this pass draws the entity's own body texture and may have its texture substituted}
     * <p>
     * The format check alone is not enough: head-slot items, capes and elytra also use {@code NEW_ENTITY} but map into
     * other textures. Render types are memoized, so comparing by identity answers "is this that texture?".
     */
    private static boolean isOwnBodyPass(RenderType renderType, ResourceLocation texture) {
        return renderType == RenderType.entityCutoutNoCull(texture)
            || renderType == RenderType.entityCutout(texture)
            || renderType == RenderType.entityTranslucent(texture)
            || renderType == RenderType.entityTranslucentCull(texture)
            || renderType == RenderType.entitySolid(texture)
            || renderType == RenderType.entityNoOutline(texture)
            || renderType == RenderType.entitySmoothCutout(texture)
            || renderType == RenderType.entityCutoutNoCullZOffset(texture);
    }

    /**
     * The entity currently being drawn by the dispatcher, for code deeper in the render that is not handed one. A plain
     * static rather than a shadowed BLib field, which went stale when a jar was hot-swapped. Render thread only.
     */
    private static Entity currentEntity;

    public static void beginEntity(Entity entity) {
        PENDING_REPLAYS.clear();

        // Recorders holding deferred lanes stay reserved until the level flush; otherwise the pool is free again.
        if (DEFERRED_REPLAYS.isEmpty()) {
            recordersInUse = 0;
        }

        currentEntity = entity;
        cloakTime = computeCloakTime();
    }

    /**
     * {@code (gameTime % 24000) + partialTick}, captured once per entity in {@link #beginEntity} rather than per
     * vertex: reading the game time per vertex was 13% of the render thread with several cloaked yautja on screen.
     */
    private static float cloakTime;

    private static float computeCloakTime() {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        return level == null
            ? 0.0F
            : (float) (level.getGameTime() % 24000L) + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /**
     * {@return whether {@code consumer} is the cloak's discard sink}, i.e. everything written to it is dropped. Lets a
     * layer skip a re-render the cloak would throw away (see {@code YautjaArmorLayer}).
     */
    public static boolean isDiscarded(VertexConsumer consumer) {
        return consumer instanceof NoOpVertexConsumer;
    }

    /**
     * Recorded cloak passes awaiting replay. Each cloak consumer writes into an in-memory recorder, and the recordings
     * replay through the original buffer source one render type at a time, back to front (scene, silhouette, ripple).
     * Opening several non-fixed cloak types at once on one source shares a single builder and throws "Not building!".
     */
    private static final java.util.List<PendingReplay> PENDING_REPLAYS = new java.util.ArrayList<>();

    /**
     * {@code -Dpredator.cloak.diag=true} logs, once per second, the routing decision, the lanes replayed with their
     * vertex counts and GL errors, and whether the scene-copy texture resolves. Free when the flag is absent.
     */
    private static final boolean CLOAK_DIAG = Boolean.getBoolean("predator.cloak.diag");

    private static long lastDiagMillis;

    /** Replay order for deferred lanes: back to front, the same order the wrap sites register them in. */
    private static final int LANE_SCENE = 0;

    private static final int LANE_SILHOUETTE = 1;

    private static final int LANE_OVERLAY = 2;

    private static final int LANE_COUNT = 3;

    private record PendingReplay(
        RecordingVertexConsumer recorder,
        MultiBufferSource delegate,
        RenderType renderType,
        int lane
    ) {}

    /**
     * Registers a recorder whose contents replay through {@code delegate} later, or hands back the delegate's buffer
     * directly when replay lanes are off for the current entity.
     */
    private static VertexConsumer recordFor(MultiBufferSource delegate, RenderType renderType, int lane) {
        if (!replayLanesForCurrentEntity) {
            return delegate.getBuffer(renderType);
        }

        var recorder = acquireRecorder();
        PENDING_REPLAYS.add(new PendingReplay(recorder, delegate, renderType, lane));
        return recorder;
    }

    /**
     * Recorders are pooled so their arrays keep the capacity they grew to; regrowing them per entity was ~11% of the
     * render thread. Render thread only; released in {@link #endEntity()} / {@link #beginEntity}.
     */
    private static final java.util.List<RecordingVertexConsumer> RECORDER_POOL = new java.util.ArrayList<>();

    private static int recordersInUse;

    private static RecordingVertexConsumer acquireRecorder() {
        RecordingVertexConsumer recorder;

        if (recordersInUse < RECORDER_POOL.size()) {
            recorder = RECORDER_POOL.get(recordersInUse);
            recorder.reset();
        } else {
            recorder = new RecordingVertexConsumer();
            RECORDER_POOL.add(recorder);
        }

        recordersInUse++;
        return recorder;
    }

    /**
     * Collects finished vertices in memory. Implements the six primitive methods of {@link VertexConsumer} by keeping
     * one open vertex and committing it when the next one begins.
     */
    private static final class RecordingVertexConsumer implements VertexConsumer {

        private static final int FLOATS_PER_VERTEX = 11;

        private float[] data = new float[FLOATS_PER_VERTEX * 1024];

        private int vertexCount;

        private boolean open;

        private float x, y, z, u, v, nx, ny, nz;

        private int color = 0xFFFFFFFF;

        private int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

        private int light;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            commit();
            this.open = true;
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = 0xFFFFFFFF;
            this.u = 0.0F;
            this.v = 0.0F;
            this.overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
            this.light = 0;
            this.nx = 0.0F;
            this.ny = 1.0F;
            this.nz = 0.0F;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.color = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | (blue & 0xFF);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.overlay = (v & 0xFFFF) << 16 | (u & 0xFFFF);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.light = (v & 0xFFFF) << 16 | (u & 0xFFFF);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float nx, float ny, float nz) {
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            return this;
        }

        private void commit() {
            if (!open) {
                return;
            }
            if (data.length < (vertexCount + 1) * FLOATS_PER_VERTEX) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            var base = vertexCount * FLOATS_PER_VERTEX;
            data[base] = x;
            data[base + 1] = y;
            data[base + 2] = z;
            data[base + 3] = Float.intBitsToFloat(color);
            data[base + 4] = u;
            data[base + 5] = v;
            data[base + 6] = Float.intBitsToFloat(overlay);
            data[base + 7] = Float.intBitsToFloat(light);
            data[base + 8] = nx;
            data[base + 9] = ny;
            data[base + 10] = nz;
            vertexCount++;
            open = false;
        }

        void reset() {
            vertexCount = 0;
            open = false;
        }

        /** Whole-vertex fast path: writes straight into the array. The cloak consumers always use this overload. */
        @Override
        public void addVertex(
            float x,
            float y,
            float z,
            int color,
            float u,
            float v,
            int packedOverlay,
            int packedLight,
            float normalX,
            float normalY,
            float normalZ
        ) {
            commit();

            var base = vertexCount * FLOATS_PER_VERTEX;

            if (data.length < base + FLOATS_PER_VERTEX) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }

            var data = this.data;
            data[base] = x;
            data[base + 1] = y;
            data[base + 2] = z;
            data[base + 3] = Float.intBitsToFloat(color);
            data[base + 4] = u;
            data[base + 5] = v;
            data[base + 6] = Float.intBitsToFloat(packedOverlay);
            data[base + 7] = Float.intBitsToFloat(packedLight);
            data[base + 8] = normalX;
            data[base + 9] = normalY;
            data[base + 10] = normalZ;
            vertexCount++;
        }

        /* package-private */ int recordedVertexCount() {
            commit();
            return vertexCount;
        }

        /* package-private */ void replayTo(VertexConsumer target) {
            commit();
            for (var i = 0; i < vertexCount; i++) {
                var base = i * FLOATS_PER_VERTEX;
                // Single-call overload: BufferBuilder's fast path writes the whole vertex at once.
                target.addVertex(
                    data[base],
                    data[base + 1],
                    data[base + 2],
                    Float.floatToRawIntBits(data[base + 3]),
                    data[base + 4],
                    data[base + 5],
                    Float.floatToRawIntBits(data[base + 6]),
                    Float.floatToRawIntBits(data[base + 7]),
                    data[base + 8],
                    data[base + 9],
                    data[base + 10]
                );
            }
        }
    }

    public static void endEntity() {
        var diagThisEntity = CLOAK_DIAG
            && !PENDING_REPLAYS.isEmpty()
            && System.currentTimeMillis() - lastDiagMillis > 1000L;

        if (diagThisEntity) {
            lastDiagMillis = System.currentTimeMillis();
            var sceneTexture = -1;
            try {
                sceneTexture = Minecraft.getInstance()
                    .getTextureManager()
                    .getTexture(PredatorSceneColor.LOCATION)
                    .getId();
            } catch (Exception exception) {
                // Reported as -1 below.
            }
            com.predator.Predator.LOGGER.info(
                "[CloakDiag] entity={} lanes={} sceneColorAvailable={} sceneTextureId={}",
                currentEntity == null ? "null" : currentEntity.getType().toString(),
                PENDING_REPLAYS.size(),
                PredatorSceneColor.isAvailable(),
                sceneTexture
            );
        }

        // Inside the level's entity pass, hold the lanes and replay every cloaked entity's lanes together at the
        // flush point (see flushDeferredReplays). Anywhere else - previews, entities drawn after the flush point,
        // or if the LevelRenderer hooks never ran - replay right away, exactly as before.
        if (canDefer()) {
            DEFERRED_REPLAYS.addAll(PENDING_REPLAYS);
            PENDING_REPLAYS.clear();
            currentEntity = null;
            return;
        }

        // Replay in registration order (back to front) through the original source, one type at a time.
        for (var pending : PENDING_REPLAYS) {
            pending.recorder().replayTo(pending.delegate().getBuffer(pending.renderType()));

            if (diagThisEntity) {
                var glError = com.mojang.blaze3d.platform.GlStateManager._getError();
                com.predator.Predator.LOGGER.info(
                    "[CloakDiag]   lane type={} vertices={} glErrorAfterReplay={}",
                    pending.renderType().toString(),
                    pending.recorder().recordedVertexCount(),
                    glError
                );
            }
        }
        PENDING_REPLAYS.clear();

        if (DEFERRED_REPLAYS.isEmpty()) {
            recordersInUse = 0;
        }

        currentEntity = null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Cross-entity batching
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Lanes held across entities until the entity pass ends, then replayed lane by lane with one {@code getBuffer} per
     * render type. Each type switch ends and sorts a batch, and per-entity replay cost ~26% of the render thread.
     * <p>
     * {@code MixinLevelRenderer_CloakBatch} calls {@link #beginLevelFrame}, {@link #flushDeferredReplays} and
     * {@link #endLevelFrame}; if those hooks don't run, {@link #canDefer} stays false and replay is immediate.
     */
    private static final java.util.List<PendingReplay> DEFERRED_REPLAYS = new java.util.ArrayList<>();

    /** Between the head of renderLevel and the flush point: entities finishing now can be deferred. */
    private static boolean deferWindowOpen;

    /** Set if a level frame ended with lanes still held - the flush hook isn't firing, so stop deferring. */
    private static boolean deferralDisabled;

    private static boolean canDefer() {
        return deferWindowOpen && !deferralDisabled && !PENDING_REPLAYS.isEmpty();
    }

    /** Head of {@code LevelRenderer#renderLevel}. */
    public static void beginLevelFrame() {
        if (!DEFERRED_REPLAYS.isEmpty()) {
            // Left over from a frame whose flush/return hooks did not run. Never replay last frame's geometry into
            // this frame; drop it and fall back to immediate replay.
            disableDeferral("held cloak lanes survived into the next frame");
        }

        deferWindowOpen = !deferralDisabled;
    }

    /** Where {@code LevelRenderer#renderLevel} moves from entities to block entities. */
    public static void flushDeferredReplays() {
        deferWindowOpen = false;

        if (DEFERRED_REPLAYS.isEmpty()) {
            return;
        }

        var diagThisFlush = CLOAK_DIAG && System.currentTimeMillis() - lastFlushDiagMillis > 1000L;
        var batches = 0;

        // Lane by lane (back to front), and within a lane one getBuffer per (source, render type): every recording
        // for that type is written into the one open batch before the next type is requested.
        for (var lane = 0; lane < LANE_COUNT; lane++) {
            for (var i = 0; i < DEFERRED_REPLAYS.size(); i++) {
                var first = DEFERRED_REPLAYS.get(i);

                if (first == null || first.lane() != lane) {
                    continue;
                }

                var delegate = first.delegate();
                var renderType = first.renderType();
                var buffer = delegate.getBuffer(renderType);
                batches++;

                for (var j = i; j < DEFERRED_REPLAYS.size(); j++) {
                    var pending = DEFERRED_REPLAYS.get(j);

                    if (
                        pending != null && pending.lane() == lane && pending.renderType() == renderType
                            && pending.delegate() == delegate
                    ) {
                        pending.recorder().replayTo(buffer);
                        DEFERRED_REPLAYS.set(j, null);
                    }
                }
            }
        }

        if (diagThisFlush) {
            lastFlushDiagMillis = System.currentTimeMillis();
            com.predator.Predator.LOGGER.info(
                "[CloakDiag] flushed {} held lanes in {} batches, glError={}",
                DEFERRED_REPLAYS.size(),
                batches,
                com.mojang.blaze3d.platform.GlStateManager._getError()
            );
        }

        DEFERRED_REPLAYS.clear();
        recordersInUse = 0;
    }

    /** Return of {@code LevelRenderer#renderLevel}. */
    public static void endLevelFrame() {
        deferWindowOpen = false;

        if (!DEFERRED_REPLAYS.isEmpty()) {
            // The batches have already been drawn for this frame; replaying now would land in the next frame's draw.
            disableDeferral("the flush hook did not run before renderLevel returned");
        }
    }

    private static void disableDeferral(String reason) {
        DEFERRED_REPLAYS.clear();
        recordersInUse = 0;

        if (!deferralDisabled) {
            deferralDisabled = true;
            com.predator.Predator.LOGGER.warn(
                "[Cloak] Cross-entity cloak batching disabled ({}); falling back to per-entity replay.",
                reason
            );
        }
    }

    private static long lastFlushDiagMillis;

    /**
     * Set while YautjaItemLayer draws a held item. The cloak buffers do NOT exempt held items: by the owner's ruling a
     * cloaked wearer's weapon is cloaked with the body (no floating sword). Only an entity drawn from inside a
     * held-item draw (see wrap) skips the cloak. Render thread only.
     */
    private static boolean renderingHeldItem;

    public static void beginHeldItem() {
        renderingHeldItem = true;
    }

    public static void endHeldItem() {
        renderingHeldItem = false;
    }

    public static Entity currentEntity() {
        return currentEntity;
    }

    private static boolean isEntityModelPass(RenderType renderType) {
        return renderType.format() == DefaultVertexFormat.NEW_ENTITY;
    }

    /**
     * The shimmer pass: a translucent, colour-only type over {@link #RIPPLE_TEXTURE}. Translucent rather than additive
     * so alpha really controls transparency, and no depth write so it cannot punch a hole in water. Motion comes from
     * the per-vertex alpha pulse.
     */
    private static RenderType rippleOverlay() {
        return PredatorCloakRenderTypes.noOutline(RIPPLE_TEXTURE);
    }

    private static RenderType energySwirl() {
        // Scroll the shell so the arcing crawls over the body instead of sitting still.
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        // Wrapped to the 100-tick scroll period first: a float of the raw game time loses the partial tick on old
        // worlds.
        var time = level == null ? 0.0F : (float) (level.getGameTime() % 100L) + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        var scroll = time * 0.01F % 1.0F;
        return RenderType.energySwirl(ENERGY_SWIRL_TEXTURE, scroll, scroll);
    }

    private record ConcealedBufferSource(
        MultiBufferSource delegate,
        RenderType cloakType,
        ResourceLocation bodyTexture
    ) implements MultiBufferSource {

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            // A concealed hunter casts no shadow.
            if (renderType == SHADOW_RENDER_TYPE) {
                return new NoOpVertexConsumer();
            }

            if (!isEntityModelPass(renderType)) {
                return delegate.getBuffer(renderType);
            }

            // Non-body passes (capes, head items) are dropped, not faded: entitySolid ignores alpha, and their atlas
            // UVs can't take the body texture.
            if (!isOwnBodyPass(renderType, bodyTexture)) {
                return new NoOpVertexConsumer();
            }

            // One buffer at a time outside the world render: previews use an immediate source, where requesting a
            // second render type closes the first and throws "Not building!".
            if (!PredatorSceneColor.isRenderingLevel()) {
                return new SilhouetteVertexConsumer(delegate.getBuffer(cloakType));
            }

            // Both types are outside vanilla's fixed map, so each records into its own lane.
            return com.mojang.blaze3d.vertex.VertexMultiConsumer.create(
                new SilhouetteVertexConsumer(recordFor(delegate, cloakType, LANE_SILHOUETTE)),
                new RippleVertexConsumer(recordFor(delegate, rippleOverlay(), LANE_OVERLAY))
            );
        }
    }

    private record ShortingOutBufferSource(
        MultiBufferSource delegate
    ) implements MultiBufferSource {

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            var normal = delegate.getBuffer(renderType);

            // The shadow draws normally while shorting out and never gets the swirl chained on. The held weapon is part
            // of the wearer (owner's ruling): it shorts out with the body.
            if (
                renderType == SHADOW_RENDER_TYPE || !isEntityModelPass(renderType)
                    || !PredatorSceneColor.isRenderingLevel()
            ) {
                return normal;
            }

            // The body keeps the game's source; only the added swirl goes to a lane so it can't end the body's builder.
            var swirl = recordFor(delegate, energySwirl(), LANE_OVERLAY);
            return com.mojang.blaze3d.vertex.VertexMultiConsumer.create(normal, swirl);
        }
    }

    /**
     * Draws the body by sampling the scene copy at each vertex's screen position, nudged along the surface normal, so a
     * limb shows the terrain slightly beside it. Screen UVs are computed per vertex on the CPU, so no custom shader is
     * needed.
     */
    private record RefractingBufferSource(
        MultiBufferSource delegate,
        RenderType sceneType,
        RenderType outlineType,
        ResourceLocation bodyTexture,
        float originX,
        float originY,
        float originZ
    ) implements MultiBufferSource {

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            if (renderType == SHADOW_RENDER_TYPE) {
                return new NoOpVertexConsumer();
            }

            if (!isEntityModelPass(renderType)) {
                return delegate.getBuffer(renderType);
            }

            // Refraction alone can reproduce a uniform background exactly and delete the wearer, so a faint
            // silhouette pass rides on top. Capes and head items are dropped outright.
            if (!isOwnBodyPass(renderType, bodyTexture)) {
                return new NoOpVertexConsumer();
            }

            // One buffer at a time outside the world render (see ConcealedBufferSource).
            if (!PredatorSceneColor.isRenderingLevel()) {
                return new SilhouetteVertexConsumer(delegate.getBuffer(outlineType));
            }

            // Three non-fixed types, each recorded into its own lane and replayed scene, silhouette, ripple.
            return com.mojang.blaze3d.vertex.VertexMultiConsumer.create(
                com.mojang.blaze3d.vertex.VertexMultiConsumer.create(
                    new RefractionVertexConsumer(recordFor(delegate, sceneType, LANE_SCENE), originX, originY, originZ),
                    new SilhouetteVertexConsumer(recordFor(delegate, outlineType, LANE_SILHOUETTE))
                ),
                new RippleVertexConsumer(recordFor(delegate, rippleOverlay(), LANE_OVERLAY))
            );
        }
    }

    /**
     * Rewrites each vertex's UV to its own screen position plus a normal-driven offset. Only the whole-vertex
     * {@code addVertex} does this, since it is the only one with position and normal together; the primitive chain
     * passes through.
     */
    private static final class RefractionVertexConsumer implements VertexConsumer {

        /** How far a fully side-on surface drags its sample, in screen widths. A nudge, not a lens. */
        private static final float REFRACTION_STRENGTH = 0.012F;

        /** How far the travelling ripple pushes a sample. This is the wobble, and it is the whole tell. */
        private static final float RIPPLE_AMPLITUDE = 0.010F;

        /** How tightly the ripple bands sit across the body. Higher means more, finer waves. */
        private static final float RIPPLE_FREQUENCY = 2.6F;

        /** How fast the bands travel. */
        private static final float RIPPLE_SPEED = 0.11F;

        /**
         * Alpha of the scene-sample pass. It shows the background behind the wearer, so it reads as clear glass except
         * where the lens bends it. {@code entityNoOutline} does not cull back faces, so it blends twice and behaves
         * like roughly double this value.
         */
        private static final int REFRACTION_ALPHA = 34;

        private static final int TINT = 255;

        private static final int REFRACTION_COLOR = REFRACTION_ALPHA << 24 | TINT << 16 | TINT << 8 | TINT;

        private final VertexConsumer delegate;

        private final float time;

        /** {@code projection * modelView}, combined once here instead of two matrix products per vertex. */
        private final float m00, m10, m20, m30, m01, m11, m21, m31, m03, m13, m23, m33;

        private final float centreU;

        private final float centreV;

        /** Fish-eye strength: how far the outermost part of the body drags its sample outward, as a fraction. */
        // Higher values sample sky over the model.
        private static final float LENS_STRENGTH = 1.20F;

        /** Screen radius over which the lens reaches full strength. Keeps the bow on the body, not the scene. */
        private static final float LENS_RADIUS = 0.06F;

        private RefractionVertexConsumer(VertexConsumer delegate, float originX, float originY, float originZ) {
            this.delegate = delegate;

            // Project the wearer's centre once; everything lenses radially away from it.
            // v.mul(modelView).mul(projection) == (projection * modelView) * v
            var combined = new org.joml.Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
            this.m00 = combined.m00();
            this.m10 = combined.m10();
            this.m20 = combined.m20();
            this.m30 = combined.m30();
            this.m01 = combined.m01();
            this.m11 = combined.m11();
            this.m21 = combined.m21();
            this.m31 = combined.m31();
            this.m03 = combined.m03();
            this.m13 = combined.m13();
            this.m23 = combined.m23();
            this.m33 = combined.m33();

            var projectedCentre = combined.transform(new Vector4f(originX, originY, originZ, 1.0F));
            var centreW = projectedCentre.w <= 0.0F ? 0.0001F : projectedCentre.w;
            this.centreU = projectedCentre.x / centreW * 0.5F + 0.5F;
            this.centreV = projectedCentre.y / centreW * 0.5F + 0.5F;

            this.time = cloakTime * RIPPLE_SPEED;
        }

        @Override
        public void addVertex(
            float x,
            float y,
            float z,
            int color,
            float u,
            float v,
            int packedOverlay,
            int packedLight,
            float normalX,
            float normalY,
            float normalZ
        ) {
            // Entity vertices have no camera rotation in them (that lives in the modelview matrix), so both matrices
            // are needed; without modelview every UV clamps to one screen corner. Only x, y and w are used.
            var projectedX = m00 * x + m10 * y + m20 * z + m30;
            var projectedY = m01 * x + m11 * y + m21 * z + m31;
            var projectedW = m03 * x + m13 * y + m23 * z + m33;

            // Never skip a vertex: the paired consumer in the VertexMultiConsumer would desync and throw "Not
            // building!".
            var safeW = projectedW <= 0.0F ? 0.0001F : projectedW;
            var screenU = projectedX / safeW * 0.5F + 0.5F;
            // V is not flipped: the scene copy comes from glCopyTexSubImage2D, already bottom-left like the
            // framebuffer.
            var screenV = projectedY / safeW * 0.5F + 0.5F;

            // Phase follows the vertex's position so parts of the body wobble out of step, reading as a surface.
            var phase = (x + y * 1.7F + z) * RIPPLE_FREQUENCY + time;
            var rippleU = Mth.sin(phase) * RIPPLE_AMPLITUDE;
            var rippleV = Mth.cos(phase * 0.77F) * RIPPLE_AMPLITUDE;

            // Fish-eye: push the sample outward from the centre, linearly in radius, so only the edges bow.
            var lensU = screenU - centreU;
            var lensV = screenV - centreV;
            var radius = (float) Math.sqrt(lensU * lensU + lensV * lensV);
            var lens = LENS_STRENGTH * Math.min(1.0F, radius / LENS_RADIUS);

            // Full-bright: the scene copy is already lit.
            delegate.addVertex(
                x,
                y,
                z,
                REFRACTION_COLOR,
                clamp(screenU + normalX * REFRACTION_STRENGTH + rippleU + lensU * lens),
                clamp(screenV + normalY * REFRACTION_STRENGTH + rippleV + lensV * lens),
                packedOverlay,
                FULL_BRIGHT,
                normalX,
                normalY,
                normalZ
            );
        }

        private static float clamp(float value) {
            return Math.max(0.001F, Math.min(0.999F, value));
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            delegate.setColor(TINT, TINT, TINT, Math.min(alpha, REFRACTION_ALPHA));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(240, 240);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }

    /** Draws the ripple at its own alpha, independent of the silhouette's. */
    private record RippleVertexConsumer(
        VertexConsumer delegate
    ) implements VertexConsumer {

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            delegate.setColor(
                RIPPLE_TINT,
                RIPPLE_TINT,
                RIPPLE_TINT,
                Math.max(1, Math.round(RIPPLE_ALPHA * effectIntensityForCurrentEntity))
            );
            return this;
        }

        /**
         * Travelling pulse on the ripple pass, not the silhouette: the silhouette draws the wearer's dark texture, so
         * pulsing it reads as darkness, while this white sheet reads as a crest of shimmer.
         */
        @Override
        public void addVertex(
            float x,
            float y,
            float z,
            int color,
            float u,
            float v,
            int packedOverlay,
            int packedLight,
            float normalX,
            float normalY,
            float normalZ
        ) {
            var time = cloakTime * 1.90F;

            // Frequency 2.6 against speed 1.90: tighter crests keep each one on screen long enough to track at speed.
            // The trough stays at 35% so the body never vanishes for part of the cycle.
            var wave = Mth.sin(y * 2.6F + time) * 0.5F + 0.5F;
            var alpha = Math.max(1, Math.round(RIPPLE_ALPHA * effectIntensityForCurrentEntity * (0.35F + 0.65F * wave)));

            delegate.addVertex(
                x,
                y,
                z,
                alpha << 24 | RIPPLE_TINT << 16 | RIPPLE_TINT << 8 | RIPPLE_TINT,
                u,
                v,
                packedOverlay,
                FULL_BRIGHT,
                normalX,
                normalY,
                normalZ
            );
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            // Full-bright, or the shimmer only shows where the model happens to be lit.
            delegate.setUv2(240, 240);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }

    /**
     * The shader-pack ghost: one draw of the body through vanilla entityTranslucent; the held weapon and everything
     * else is dropped.
     */
    private record PackGhostBufferSource(
        MultiBufferSource delegate,
        ResourceLocation bodyTexture
    ) implements MultiBufferSource {

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            if (renderType == SHADOW_RENDER_TYPE) {
                return new NoOpVertexConsumer();
            }

            if (!isEntityModelPass(renderType)) {
                return delegate.getBuffer(renderType);
            }

            if (!isOwnBodyPass(renderType, bodyTexture)) {
                return new NoOpVertexConsumer();
            }

            // A fixed vanilla type, safe in the level pass and in immediate-source previews alike.
            return new PackGhostVertexConsumer(delegate, RenderType.entityTranslucent(bodyTexture));
        }
    }

    /**
     * Forces every vertex to the pack-ghost alpha. Re-asks the source for its buffer at every vertex: an immediate
     * source (Iris classification, a minimap, an inventory preview) closes the held builder as soon as another type is
     * requested, and a held one would throw "Not building!".
     */
    private static final class PackGhostVertexConsumer implements VertexConsumer {

        private final MultiBufferSource source;

        private final RenderType renderType;

        private VertexConsumer current;

        private PackGhostVertexConsumer(MultiBufferSource source, RenderType renderType) {
            this.source = source;
            this.renderType = renderType;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = source.getBuffer(renderType);
            current.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (current != null) {
                current.setColor(
                    red,
                    green,
                    blue,
                    Math.max(PACK_GHOST_MIN_ALPHA, Math.round(PACK_GHOST_ALPHA * effectIntensityForCurrentEntity))
                );
            }
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (current != null) {
                current.setUv(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (current != null) {
                current.setUv1(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (current != null) {
                current.setUv2(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (current != null) {
                current.setNormal(x, y, z);
            }
            return this;
        }
    }

    /**
     * The cloak's discard sink: everything written to it is dropped. Never share one instance: glint rendering joins
     * two buffers in a {@code VertexMultiConsumer}, which throws on duplicate delegates. Use {@link #isDiscarded} to
     * recognise one, not identity.
     */
    private static final class NoOpVertexConsumer implements VertexConsumer {

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            return this;
        }
    }

    private record SilhouetteVertexConsumer(
        VertexConsumer delegate
    ) implements VertexConsumer {

        /** How tightly the pulse bands sit vertically. Lower means a broader band. */
        private static final float PULSE_FREQUENCY = 2.2F;

        /** How fast the band travels down the body. */
        private static final float PULSE_SPEED = 0.22F;

        /** Peak of the pulse as a multiple of {@link #SILHOUETTE_ALPHA}. Currently unused; the pulse peaks at 1.0. */
        private static final float PULSE_PEAK = 1.0F;

        /** Floor of the pulse: how visible the silhouette stays at the trough. 1.0 would mean no pulse at all. */
        private static final float PULSE_FLOOR = 0.75F;

        /**
         * Travelling pulse on alpha only; UVs are untouched, so it is safe on armour of any texture size. Phase follows
         * the vertex Y, so the band travels down the body.
         */
        @Override
        public void addVertex(
            float x,
            float y,
            float z,
            int color,
            float u,
            float v,
            int packedOverlay,
            int packedLight,
            float normalX,
            float normalY,
            float normalZ
        ) {
            var time = cloakTime * PULSE_SPEED;

            // Only a slight breath here: pulsing this dark-textured pass hard just darkens the body.
            var wave = Mth.sin(y * PULSE_FREQUENCY + time) * 0.5F + 0.5F;
            var scale = PULSE_FLOOR + (1.0F - PULSE_FLOOR) * wave;
            var alpha = Math.max(1, Math.round(SILHOUETTE_ALPHA * effectIntensityForCurrentEntity * scale));

            delegate.addVertex(x, y, z, alpha << 24 | 0xFFFFFF, u, v, packedOverlay, packedLight, normalX, normalY, normalZ);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            delegate.setColor(
                red,
                green,
                blue,
                Math.min(alpha, Math.max(1, Math.round(SILHOUETTE_ALPHA * effectIntensityForCurrentEntity)))
            );
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }
}
