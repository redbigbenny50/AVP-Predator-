package com.predator.common.gameplay.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A completed arena: its altar and the border the boundary totems trace, in selection order and closing back to the
 * first. The border is a column - every height inside it belongs to the arena. {@link #fighting} says whether a fight
 * is running.
 */
public final class Arena {

    private final UUID id;

    private final BlockPos altar;

    private final List<BlockPos> totems;

    private final int minX;

    private final int maxX;

    private final int minZ;

    private final int maxZ;

    private boolean fighting;

    /**
     * Game time until which the arena stays locked after its fight ends, so acid, fire and fuses left over from the
     * fight cannot eat the floor or walls. Not saved: a restart clears it.
     */
    private long settleUntil;

    public Arena(UUID id, BlockPos altar, List<BlockPos> totems) {
        this.id = id;
        this.altar = altar.immutable();
        this.totems = List.copyOf(totems);
        var x0 = Integer.MAX_VALUE;
        var x1 = Integer.MIN_VALUE;
        var z0 = Integer.MAX_VALUE;
        var z1 = Integer.MIN_VALUE;

        for (var totem : totems) {
            x0 = Math.min(x0, totem.getX());
            x1 = Math.max(x1, totem.getX());
            z0 = Math.min(z0, totem.getZ());
            z1 = Math.max(z1, totem.getZ());
        }

        this.minX = x0;
        this.maxX = x1;
        this.minZ = z0;
        this.maxZ = z1;
    }

    public UUID id() {
        return id;
    }

    public BlockPos altar() {
        return altar;
    }

    public List<BlockPos> totems() {
        return totems;
    }

    public int minX() {
        return minX;
    }

    public int maxX() {
        return maxX;
    }

    public int minZ() {
        return minZ;
    }

    public int maxZ() {
        return maxZ;
    }

    /** The narrower of the border's two extents, in blocks. */
    public int minExtent() {
        return Math.min(maxX - minX, maxZ - minZ) + 1;
    }

    /** The middle of the border (the totems' average), for sampling the arena's open height. */
    public net.minecraft.core.BlockPos centre() {
        long x = 0;
        long z = 0;

        for (var totem : totems) {
            x += totem.getX();
            z += totem.getZ();
        }

        return new net.minecraft.core.BlockPos((int) (x / totems.size()), altar.getY(), (int) (z / totems.size()));
    }

    public boolean fighting() {
        return fighting;
    }

    public void setFighting(boolean fighting) {
        this.fighting = fighting;
    }

    /** Whether the arena is still locked at {@code gameTime}: fighting, or within the settle window after a fight. */
    public boolean lockedAt(long gameTime) {
        return fighting || gameTime < settleUntil;
    }

    public boolean settling(long gameTime) {
        return gameTime < settleUntil;
    }

    public void settleUntil(long gameTime) {
        this.settleUntil = gameTime;
    }

    /** Whether the column at {@code x, z} (block centre) is inside the border. Even-odd rule over the totem polygon. */
    public boolean contains(double x, double z) {
        if (x < minX || x > maxX + 1 || z < minZ || z > maxZ + 1) {
            return false;
        }

        var inside = false;
        var n = totems.size();

        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = totems.get(i).getX() + 0.5D;
            double zi = totems.get(i).getZ() + 0.5D;
            double xj = totems.get(j).getX() + 0.5D;
            double zj = totems.get(j).getZ() + 0.5D;

            if ((zi > z) != (zj > z) && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
                inside = !inside;
            }
        }

        return inside;
    }

    public boolean contains(BlockPos pos) {
        return contains(pos.getX() + 0.5D, pos.getZ() + 0.5D);
    }

    /**
     * Whether {@code pos} is inside the border or within one block of it. The block-change lock uses this, so the walls
     * and floor along every border line (the east and south lines read as outside to {@link #contains}) and a wall
     * built just outside the totems are protected during a fight too.
     */
    public boolean containsOrBorders(BlockPos pos) {
        if (pos.getX() < minX - 1 || pos.getX() > maxX + 1 || pos.getZ() < minZ - 1 || pos.getZ() > maxZ + 1) {
            return false;
        }

        for (var dx = -1; dx <= 1; dx++) {
            for (var dz = -1; dz <= 1; dz++) {
                var x = pos.getX() + dx + 0.5D;
                var z = pos.getZ() + dz + 0.5D;

                if (contains(x, z) || onBorder(x, z)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Whether the point lies on the border line itself (which {@link #contains} counts as outside on two sides). */
    private boolean onBorder(double x, double z) {
        var n = totems.size();

        for (int i = 0, j = n - 1; i < n; j = i++) {
            double ax = totems.get(j).getX() + 0.5D;
            double az = totems.get(j).getZ() + 0.5D;
            double bx = totems.get(i).getX() + 0.5D;
            double bz = totems.get(i).getZ() + 0.5D;
            double ex = bx - ax;
            double ez = bz - az;
            double lengthSqr = ex * ex + ez * ez;
            double t = lengthSqr == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * ex + (z - az) * ez) / lengthSqr));
            double dx = ax + t * ex - x;
            double dz = az + t * ez - z;

            if (dx * dx + dz * dz < 0.25D) {
                return true;
            }
        }

        return false;
    }

    /** {@return whether {@code pos} is this arena's altar or one of its totems (either half)} */
    public boolean isPart(BlockPos pos) {
        if (ArenaAltarBlock.isPartOf(altar, pos)) {
            return true;
        }

        for (var totem : totems) {
            if (pos.equals(totem) || pos.equals(totem.above())) {
                return true;
            }
        }

        return false;
    }

    /** The widest the border spans, east-west or north-south, in blocks. */
    public static int span(List<BlockPos> points) {
        int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;

        for (var p : points) {
            x0 = Math.min(x0, p.getX());
            x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ());
            z1 = Math.max(z1, p.getZ());
        }

        return points.isEmpty() ? 0 : Math.max(x1 - x0, z1 - z0) + 1;
    }

    /** Twice the signed area of the border; 0 when the totems all stand in one line. */
    public static long area2(List<BlockPos> points) {
        long sum = 0;

        for (int i = 0, n = points.size(); i < n; i++) {
            var a = points.get(i);
            var b = points.get((i + 1) % n);
            sum += (long) a.getX() * b.getZ() - (long) b.getX() * a.getZ();
        }

        return Math.abs(sum);
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.put("altar", NbtUtils.writeBlockPos(altar));
        var list = new ListTag();

        for (var totem : totems) {
            list.add(NbtUtils.writeBlockPos(totem));
        }

        tag.put("totems", list);
        tag.putBoolean("fighting", fighting);
        return tag;
    }

    public static Arena load(CompoundTag tag) {
        var totems = new ArrayList<BlockPos>();

        for (var entry : tag.getList("totems", Tag.TAG_INT_ARRAY)) {
            NbtUtils.readBlockPos(wrap(entry), "p").ifPresent(totems::add);
        }

        var arena = new Arena(tag.getUUID("id"), NbtUtils.readBlockPos(tag, "altar").orElse(BlockPos.ZERO), totems);
        arena.fighting = tag.getBoolean("fighting");
        return arena;
    }

    private static CompoundTag wrap(Tag entry) {
        var tag = new CompoundTag();
        tag.put("p", entry);
        return tag;
    }
}
