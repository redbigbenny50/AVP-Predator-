package com.predator.client.vision;

import com.predator.Predator;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Finds heat sources near the camera and hands them to the vision shader as boxes. Each layer of same-heat surface
 * blocks is greedy-meshed into rectangles and stacked rectangles are merged, so a pool reads in its true shape.
 * <p>
 * Cheap because each chunk section's palette is checked first; only sections that hold something hot are read block by
 * block. Runs on a timer, and only while the vision is drawn. Only the nearest {@link #MAX_SOURCES} boxes are kept.
 */
public final class PredatorHeatSourceScanner {

    /** How far out sources are collected horizontally, in blocks. Cheap to raise: reach costs palette checks. */
    private static final int RADIUS_HORIZONTAL = 96;

    /** How far up and down sources are collected, in blocks. Kept modest: heat sources sit near the viewer's height. */
    private static final int RADIUS_VERTICAL = 32;

    /** How often the whole volume is re-examined. Cheap enough to be a timer rather than a per-frame slice. */
    private static final long REFRESH_INTERVAL_IN_MILLIS = 250L;

    /**
     * Boxes the shader can hold. Each takes two vec4s (min+heat, max+pad), so the shader's array is twice this. The
     * shader loops every box for every pixel, so this is not free.
     */
    public static final int MAX_SOURCES = 32;

    private static final String DEBUG_PROPERTY = "avp_predator.heatDebug";

    private static final long DEBUG_INTERVAL_IN_MILLIS = 1000L;

    private static final float[] EMPTY = new float[0];

    /**
     * Hot blocks found by the current scan, keyed by packed position, valued by heat. A primitive map, since a nether
     * lava lake is tens of thousands of entries four times a second.
     * <p>
     * Not final: {@link #reset()} replaces it, because {@code clear()} keeps the backing arrays at their largest size.
     */
    private static Long2FloatOpenHashMap WORKING = new Long2FloatOpenHashMap();

    /**
     * Safety cap on blocks collected per scan, not a tuning dial. One full layer of the 193x193 window is 37,249
     * blocks, so a much lower cap would cut off ordinary nether lava. Chunks are scanned nearest-first, so what
     * survives is closest.
     */
    private static final int MAX_HOT_BLOCKS = 250_000;

    /**
     * Grid size in blocks that large layers are snapped to before meshing. 4 turns a ragged lake into a handful of
     * boxes while staying below what the thermal blur shows; 8 starts to show steps.
     */
    private static final int GRID = 4;

    /** Blocks in a layer before it is treated as terrain and snapped to {@link #GRID}; smaller layers stay 1-block. */
    private static final int COARSEN_ABOVE = 64;

    private static List<Box> published = List.of();

    private static float[] packed = EMPTY;

    private static long lastRefreshAtMillis;

    private static int originX;

    private static int originY;

    private static int originZ;

    private static long lastDebugLogAtMillis;

    /** The level the held sources were scanned in. Weak, so a left level is not kept alive. */
    private static WeakReference<ClientLevel> scannedLevel = new WeakReference<>(null);

    /** Whether anything is held for {@link #scannedLevel}; needed because the weak reference can clear on its own. */
    private static boolean hasScannedLevel;

    private PredatorHeatSourceScanner() {
        throw new UnsupportedOperationException();
    }

    /**
     * Returns the sources packed as pairs of vec4 — {@code (minX, minY, minZ, heat)} then {@code (maxX, maxY, maxZ, 0)}
     * — with positions relative to the camera. Pure; the refresh is driven by {@link #sourceCount()}, which the
     * framework pushes earlier in the same frame.
     */
    public static float[] packedSources() {
        return packed;
    }

    /**
     * Refreshes the sources if due and returns how many boxes are packed. The work is here, not in
     * {@link #packedSources()}, because ordinary uniforms are pushed before array uniforms: the count always matches
     * the array, and the scan still runs if the array uniform fails to resolve.
     */
    public static int sourceCount() {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        var camera = minecraft.gameRenderer.getMainCamera();

        forgetIfLevelChanged(level);

        if (level == null || !camera.isInitialized()) {
            return 0;
        }

        // Only thermal reads block heat (vision.fsh skips the source loop otherwise), so night vision, EM and a wipe
        // between them don't scan at all.
        var thermal = com.predator.common.gameplay.component.PredatorVisionMode.THERMAL;
        if (
            PredatorVisionAccessor.viewedVisionMode() != thermal
                && !(PredatorVisionTransition.isActive()
                    && (PredatorVisionTransition.oldMode() == thermal || PredatorVisionTransition.newMode() == thermal))
        ) {
            return 0;
        }

        refreshIfDue(level, camera.getBlockPosition());
        repack(camera.getPosition().x, camera.getPosition().y, camera.getPosition().z);
        logForDebug();

        return Math.min(packed.length / 8, MAX_SOURCES);
    }

    /**
     * Drops everything and releases the scan map's storage. Called when the level changes (see
     * {@code forgetIfLevelChanged}), so a new level never shows the old one's heat.
     */
    public static void reset() {
        WORKING = new Long2FloatOpenHashMap();
        published = List.of();
        packed = EMPTY;
        lastRefreshAtMillis = 0L;
        passActive = false;
        passChunks = java.util.List.of();
        clearPublishState();
    }

    /**
     * Resets when the current level is not the one the held sources came from. Covers a null level (back at the title
     * screen), a new world or server, a dimension change (the client builds a new ClientLevel for each), and an old
     * level the weak reference has already let go of.
     */
    private static void forgetIfLevelChanged(ClientLevel level) {
        if (!hasScannedLevel && level == null) {
            return;
        }

        if (hasScannedLevel && level != null && scannedLevel.get() == level) {
            return;
        }

        if (hasScannedLevel) {
            reset();
        }

        hasScannedLevel = level != null;
        scannedLevel = new WeakReference<>(level);
    }

    /**
     * Re-examines the volume, a slice per frame. A pass starts when the timer is due and reads at most
     * {@link #SECTIONS_PER_FRAME} hot sections each frame until it has covered the volume (or hit
     * {@link #MAX_HOT_BLOCKS}); then the boxes are built, also a slice per frame (see {@link #publishStep()}), and only
     * then are the new sources published, so the old ones show until the new set is whole. Doing a whole pass in one
     * frame was a stutter four times a second over a lava sea. Skips whole chunk sections whose palette holds nothing
     * hot, which is nearly all of them.
     */
    private static void refreshIfDue(ClientLevel level, BlockPos cameraPos) {
        if (!passActive) {
            var now = System.currentTimeMillis();

            if (now - lastRefreshAtMillis < REFRESH_INTERVAL_IN_MILLIS) {
                return;
            }

            lastRefreshAtMillis = now;
            startPass(level, cameraPos);
        }

        continuePass(level);
    }

    private static void startPass(ClientLevel level, BlockPos cameraPos) {
        originX = cameraPos.getX();
        originY = cameraPos.getY();
        originZ = cameraPos.getZ();

        WORKING.clear();

        passMinX = originX - RADIUS_HORIZONTAL;
        passMaxX = originX + RADIUS_HORIZONTAL;
        passMinY = Math.max(level.getMinBuildHeight(), originY - RADIUS_VERTICAL);
        passMaxY = Math.min(level.getMaxBuildHeight() - 1, originY + RADIUS_VERTICAL);
        passMinZ = originZ - RADIUS_HORIZONTAL;
        passMaxZ = originZ + RADIUS_HORIZONTAL;

        // Chunks nearest-first, so if MAX_HOT_BLOCKS is reached the cap drops the far blocks, not the lake in front.
        var chunks = new ArrayList<long[]>();

        for (var chunkX = passMinX >> 4; chunkX <= passMaxX >> 4; chunkX++) {
            for (var chunkZ = passMinZ >> 4; chunkZ <= passMaxZ >> 4; chunkZ++) {
                var dx = (chunkX << 4) + 8 - originX;
                var dz = (chunkZ << 4) + 8 - originZ;

                chunks.add(new long[] { chunkX, chunkZ, (long) dx * dx + (long) dz * dz });
            }
        }

        chunks.sort(Comparator.comparingLong(entry -> entry[2]));

        // Sections nearest the camera's height first, for the same reason. The same order for every chunk.
        var sectionCount = (passMaxY >> 4) - (passMinY >> 4) + 1;
        var order = new Integer[sectionCount];

        for (var i = 0; i < sectionCount; i++) {
            order[i] = (passMinY >> 4) + i;
        }

        java.util.Arrays.sort(order, Comparator.comparingInt(sectionY -> Math.abs(((sectionY << 4) + 8) - originY)));

        passChunks = chunks;
        passSectionOrder = order;
        passChunkIndex = 0;
        passSectionIndex = 0;
        passActive = true;
    }

    /** Reused by every pass's block reads. Client thread only. */
    private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();

    private static void continuePass(ClientLevel level) {
        var cursor = CURSOR;
        var budget = SECTIONS_PER_FRAME;

        while (passChunkIndex < passChunks.size() && WORKING.size() < MAX_HOT_BLOCKS) {
            var entry = passChunks.get(passChunkIndex);
            var chunkX = (int) entry[0];
            var chunkZ = (int) entry[1];

            // getChunkNow never loads or generates - an unloaded chunk simply has no heat, which is correct.
            var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);

            if (chunk == null) {
                passChunkIndex++;
                passSectionIndex = 0;
                continue;
            }

            var sections = chunk.getSections();

            while (passSectionIndex < passSectionOrder.length) {
                var sectionY = passSectionOrder[passSectionIndex++];
                var index = chunk.getSectionIndexFromSectionY(sectionY);

                if (index < 0 || index >= sections.length) {
                    continue;
                }

                var section = sections[index];

                // A palette check instead of 4,096 block reads; skips nearly every section.
                if (section.hasOnlyAir() || !section.maybeHas(PredatorHeatSources::isHeatSource)) {
                    continue;
                }

                scanSection(level, section, chunkX, sectionY, chunkZ, passMinX, passMaxX, passMinY, passMaxY, passMinZ, passMaxZ, cursor);

                if (WORKING.size() >= MAX_HOT_BLOCKS || --budget <= 0) {
                    break;
                }
            }

            if (passSectionIndex >= passSectionOrder.length) {
                passChunkIndex++;
                passSectionIndex = 0;
            }

            if (budget <= 0) {
                return;
            }
        }

        // Reading is done. The pass stays active while the boxes are built over the next frames, so no new pass can
        // touch WORKING mid-build; the timer only starts again once they are published.
        if (publishStep()) {
            passActive = false;
        }
    }

    /** Hot sections read per frame during a pass; each is at most 4,096 block reads. */
    private static final int SECTIONS_PER_FRAME = 6;

    private static boolean passActive;

    private static java.util.List<long[]> passChunks = java.util.List.of();

    private static Integer[] passSectionOrder = new Integer[0];

    private static int passChunkIndex;

    private static int passSectionIndex;

    private static int passMinX;

    private static int passMaxX;

    private static int passMinY;

    private static int passMaxY;

    private static int passMinZ;

    private static int passMaxZ;

    /** Reads a section that the palette says is worth reading, clipped to the search box. */
    private static void scanSection(
        ClientLevel level,
        LevelChunkSection section,
        int chunkX,
        int sectionY,
        int chunkZ,
        int minX,
        int maxX,
        int minY,
        int maxY,
        int minZ,
        int maxZ,
        BlockPos.MutableBlockPos cursor
    ) {
        var baseX = chunkX << 4;
        var baseY = sectionY << 4;
        var baseZ = chunkZ << 4;

        var fromX = Math.max(minX, baseX) - baseX;
        var toX = Math.min(maxX, baseX + 15) - baseX;
        var fromY = Math.max(minY, baseY) - baseY;
        var toY = Math.min(maxY, baseY + 15) - baseY;
        var fromZ = Math.max(minZ, baseZ) - baseZ;
        var toZ = Math.min(maxZ, baseZ + 15) - baseZ;

        for (var y = fromY; y <= toY; y++) {
            for (var z = fromZ; z <= toZ; z++) {
                for (var x = fromX; x <= toX; x++) {
                    var heat = PredatorHeatSources.heatOf(section.getBlockState(x, y, z));

                    if (heat <= 0.0F) {
                        continue;
                    }

                    // Surface only: the inside of a lava lake is never visible, and an 8-deep sea has about
                    // eight times more buried blocks than exposed ones.
                    if (!isExposed(level, section, baseX, baseY, baseZ, x, y, z)) {
                        continue;
                    }

                    cursor.set(baseX + x, baseY + y, baseZ + z);
                    WORKING.put(cursor.asLong(), heat);

                    // Checked in the innermost loop because one section can add 4,096 blocks on its own.
                    if (WORKING.size() >= MAX_HOT_BLOCKS) {
                        return;
                    }
                }
            }
        }
    }

    /** Neighbour lookups across a section edge. Client thread only, like the rest of the scan. */
    private static final BlockPos.MutableBlockPos NEIGHBOUR = new BlockPos.MutableBlockPos();

    /**
     * {@return whether this hot block is on the outside of its heat volume}
     * <p>
     * Tests up and the four sides. Down is skipped on purpose (a lake's underside is rarely seen and would undo most of
     * the saving). Inside the section the neighbours are read from the section itself; only a neighbour across the
     * section edge goes through the level. Edge blocks used to count as exposed without looking, which put every
     * section seam of a buried lava lake on the list (about a third of a full section) and used up the block cap.
     */
    private static boolean isExposed(
        ClientLevel level,
        LevelChunkSection section,
        int baseX,
        int baseY,
        int baseZ,
        int x,
        int y,
        int z
    ) {
        return isCold(level, section, baseX, baseY, baseZ, x, y + 1, z)
            || isCold(level, section, baseX, baseY, baseZ, x - 1, y, z)
            || isCold(level, section, baseX, baseY, baseZ, x + 1, y, z)
            || isCold(level, section, baseX, baseY, baseZ, x, y, z - 1)
            || isCold(level, section, baseX, baseY, baseZ, x, y, z + 1);
    }

    /** {@return whether the block at these section-local coordinates gives off no heat} They may lie just outside. */
    private static boolean isCold(
        ClientLevel level,
        LevelChunkSection section,
        int baseX,
        int baseY,
        int baseZ,
        int x,
        int y,
        int z
    ) {
        if (x >= 0 && x <= 15 && y >= 0 && y <= 15 && z >= 0 && z <= 15) {
            return PredatorHeatSources.heatOf(section.getBlockState(x, y, z)) <= 0.0F;
        }

        // An unloaded neighbour reads as air, so the block counts as exposed, as before.
        NEIGHBOUR.set(baseX + x, baseY + y, baseZ + z);
        return PredatorHeatSources.heatOf(level.getBlockState(NEIGHBOUR)) <= 0.0F;
    }

    /** Hot blocks sorted into layers per frame while the boxes are built. A full 250,000-block scan takes 8 frames. */
    private static final int PUBLISH_BLOCKS_PER_FRAME = 32_768;

    /** Layered blocks meshed per frame; at least one layer goes each frame, however big. */
    private static final int MESH_BLOCKS_PER_FRAME = 32_768;

    /** Layers being built, keyed by {@link #layerKey}. Only between a pass's end and its publish. */
    private static it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<LongOpenHashSet> publishLayers =
        new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();

    /**
     * Where sorting {@link #WORKING} into layers has got to; null when not sorting. WORKING is not changed meanwhile.
     */
    private static it.unimi.dsi.fastutil.objects.ObjectIterator<it.unimi.dsi.fastutil.longs.Long2FloatMap.Entry> publishBlocks;

    /** The layers to mesh, in order; null until sorting is done. */
    private static long[] publishLayerKeys;

    private static int publishLayerIndex;

    private static List<Box> publishBoxes = new ArrayList<>();

    private static void clearPublishState() {
        publishBlocks = null;
        publishLayerKeys = null;
        publishLayerIndex = 0;
        publishLayers = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
        publishBoxes = new ArrayList<>();
    }

    /** A layer's height and heat packed in one long, so sorting blocks into layers makes no key object per block. */
    private static long layerKey(int y, float heat) {
        return ((long) y << 32) | (Float.floatToIntBits(heat) & 0xFFFFFFFFL);
    }

    /**
     * Turns the scan's hot blocks into boxes, a slice per frame: sort them into layers by height and heat, greedy-mesh
     * each layer, then merge vertically. Over {@link #MAX_SOURCES}, only the nearest are kept. Done in one frame it was
     * a spike every pass over a lava sea, the very thing slicing the read was for.
     *
     * @return true once the new boxes are published
     */
    private static boolean publishStep() {
        if (publishBlocks == null && publishLayerKeys == null) {
            publishLayers = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
            publishBlocks = WORKING.long2FloatEntrySet().fastIterator();
        }

        if (publishBlocks != null) {
            // Primitive iteration with a reused entry: no Long or Float boxing.
            var budget = PUBLISH_BLOCKS_PER_FRAME;

            while (budget-- > 0 && publishBlocks.hasNext()) {
                var entry = publishBlocks.next();
                var pos = entry.getLongKey();
                var key = layerKey(BlockPos.getY(pos), entry.getFloatValue());
                var layer = publishLayers.get(key);

                if (layer == null) {
                    layer = new LongOpenHashSet();
                    publishLayers.put(key, layer);
                }

                layer.add(pos);
            }

            if (publishBlocks.hasNext()) {
                return false;
            }

            publishBlocks = null;
            publishLayerKeys = publishLayers.keySet().toLongArray();
            publishLayerIndex = 0;
            publishBoxes = new ArrayList<>();

            return false;
        }

        var meshed = 0;

        while (publishLayerIndex < publishLayerKeys.length && meshed < MESH_BLOCKS_PER_FRAME) {
            var key = publishLayerKeys[publishLayerIndex++];
            var blocks = publishLayers.get(key);

            meshLayer((int) (key >> 32), Float.intBitsToFloat((int) key), blocks, publishBoxes);
            meshed += blocks.size();
        }

        if (publishLayerIndex < publishLayerKeys.length) {
            return false;
        }

        var boxes = publishBoxes;

        mergeVertically(boxes);

        if (boxes.size() > MAX_SOURCES) {
            // Nearest first. Anything dropped is far enough that its fade would be negligible anyway.
            boxes.sort(Comparator.comparingDouble(PredatorHeatSourceScanner::distanceToOriginSquared));
            boxes = new ArrayList<>(boxes.subList(0, MAX_SOURCES));
        }

        published = List.copyOf(boxes);

        // Let go of the layer sets: a lava sea's are large.
        clearPublishState();

        return true;
    }

    /**
     * Greedy meshing of one height layer: grow along x, then grow that row along z, then claim. Large layers are first
     * snapped to a {@value #GRID}-block grid, rounding outward, so a ragged lake fits in {@value #MAX_SOURCES} boxes.
     */
    private static void meshLayer(int layerY, float layerHeat, LongOpenHashSet blocks, List<Box> into) {
        // Small layers keep 1-block resolution so a torch is not drawn four times its size.
        var grid = blocks.size() >= COARSEN_ABOVE ? GRID : 1;
        var coarse = new LongOpenHashSet();

        // Primitive iteration and a primitive sort: no Long boxing for big lava lakes.
        for (var iterator = blocks.iterator(); iterator.hasNext();) {
            var pos = iterator.nextLong();
            var cellX = Math.floorDiv(BlockPos.getX(pos), grid);
            var cellZ = Math.floorDiv(BlockPos.getZ(pos), grid);

            coarse.add(BlockPos.asLong(cellX, layerY, cellZ));
        }

        var remaining = new LongOpenHashSet(coarse);
        var ordered = coarse.toLongArray();
        java.util.Arrays.sort(ordered);

        for (var start : ordered) {
            if (!remaining.contains(start)) {
                continue;
            }

            var x = BlockPos.getX(start);
            var z = BlockPos.getZ(start);
            var width = 1;

            while (remaining.contains(BlockPos.asLong(x + width, layerY, z))) {
                width++;
            }

            var depth = 1;

            while (rowPresent(remaining, x, layerY, z + depth, width)) {
                depth++;
            }

            for (var dx = 0; dx < width; dx++) {
                for (var dz = 0; dz < depth; dz++) {
                    remaining.remove(BlockPos.asLong(x + dx, layerY, z + dz));
                }
            }

            // Back to world coordinates: x and z are grid cells here, not blocks.
            into.add(
                new Box(
                    (double) x * grid,
                    layerY,
                    (double) z * grid,
                    (double) (x + width) * grid,
                    layerY + 1.0,
                    (double) (z + depth) * grid,
                    layerHeat
                )
            );
        }
    }

    private static boolean rowPresent(LongOpenHashSet remaining, int x, int y, int z, int width) {
        for (var dx = 0; dx < width; dx++) {
            if (!remaining.contains(BlockPos.asLong(x + dx, y, z))) {
                return false;
            }
        }

        return true;
    }

    /**
     * Collapses boxes that share a footprint and heat and sit directly on top of one another. Buckets by footprint and
     * sweeps each stack once: it runs before the {@link #MAX_SOURCES} cap, on possibly thousands of boxes, and a
     * restart-on-merge loop here once froze the game.
     */
    private static void mergeVertically(List<Box> boxes) {
        if (boxes.size() < 2) {
            return;
        }

        var stacks = new HashMap<FootprintKey, List<Box>>();

        for (var box : boxes) {
            stacks
                .computeIfAbsent(
                    new FootprintKey(box.minX(), box.maxX(), box.minZ(), box.maxZ(), box.heat()),
                    key -> new ArrayList<Box>()
                )
                .add(box);
        }

        boxes.clear();

        for (var stack : stacks.values()) {
            if (stack.size() == 1) {
                boxes.add(stack.get(0));

                continue;
            }

            // Sorted by height so one forward sweep absorbs each touching neighbour. Touching or overlapping only: a
            // gap of even one block stays a gap, or the heat would be painted through the solid layer between.
            stack.sort(Comparator.comparingDouble(Box::minY));

            var current = stack.get(0);

            for (var index = 1; index < stack.size(); index++) {
                var next = stack.get(index);

                if (next.minY() <= current.maxY()) {
                    current = new Box(
                        current.minX(),
                        Math.min(current.minY(), next.minY()),
                        current.minZ(),
                        current.maxX(),
                        Math.max(current.maxY(), next.maxY()),
                        current.maxZ(),
                        current.heat()
                    );
                } else {
                    boxes.add(current);
                    current = next;
                }
            }

            boxes.add(current);
        }
    }

    /**
     * Heat is part of the key so stacked pools at different temperatures do not merge. Doubles because {@link Box}
     * stores doubles; they hold whole coordinates, so equality is exact.
     */
    private record FootprintKey(
        double minX,
        double maxX,
        double minZ,
        double maxZ,
        float heat
    ) {}

    private static double distanceToOriginSquared(Box box) {
        var dx = Math.max(Math.max(box.minX() - originX, originX - box.maxX()), 0.0);
        var dy = Math.max(Math.max(box.minY() - originY, originY - box.maxY()), 0.0);
        var dz = Math.max(Math.max(box.minZ() - originZ, originZ - box.maxZ()), 0.0);

        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Positions are rebuilt relative to the camera every frame rather than stored that way: the camera moves between
     * refreshes, and camera-relative coordinates keep the shader's arithmetic away from large world coordinates where
     * float precision starts to bite.
     */
    private static void repack(double cameraX, double cameraY, double cameraZ) {
        var boxes = published;

        if (boxes.isEmpty()) {
            packed = EMPTY;

            return;
        }

        if (packed.length != boxes.size() * 8) {
            packed = new float[boxes.size() * 8];
        }

        for (var i = 0; i < boxes.size(); i++) {
            var box = boxes.get(i);
            var base = i * 8;

            packed[base] = (float) (box.minX() - cameraX);
            packed[base + 1] = (float) (box.minY() - cameraY);
            packed[base + 2] = (float) (box.minZ() - cameraZ);
            packed[base + 3] = box.heat();

            packed[base + 4] = (float) (box.maxX() - cameraX);
            packed[base + 5] = (float) (box.maxY() - cameraY);
            packed[base + 6] = (float) (box.maxZ() - cameraZ);
            packed[base + 7] = 0.0F;
        }
    }

    /**
     * Reports what the scan is finding, independent of whether the shader ever receives it. Enable with
     * {@code -Davp_predator.heatDebug=true}.
     */
    private static void logForDebug() {
        if (!"true".equalsIgnoreCase(System.getProperty(DEBUG_PROPERTY))) {
            return;
        }

        var now = System.currentTimeMillis();

        if (now - lastDebugLogAtMillis < DEBUG_INTERVAL_IN_MILLIS) {
            return;
        }

        lastDebugLogAtMillis = now;

        if (published.isEmpty()) {
            Predator.LOGGER.info("[avp_predator] Heat sources: none (hot blocks found: {})", WORKING.size());

            return;
        }

        var hottest = published.get(0);

        for (var box : published) {
            if (box.heat() > hottest.heat()) {
                hottest = box;
            }
        }

        Predator.LOGGER.info(
            "[avp_predator] Heat sources: {} boxes from {} blocks; hottest heat={} spans {}x{}x{}",
            published.size(),
            WORKING.size(),
            String.format("%.2f", hottest.heat()),
            String.format("%.0f", hottest.maxX() - hottest.minX()),
            String.format("%.0f", hottest.maxY() - hottest.minY()),
            String.format("%.0f", hottest.maxZ() - hottest.minZ())
        );
    }

    private record Box(
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ,
        float heat
    ) {}
}
