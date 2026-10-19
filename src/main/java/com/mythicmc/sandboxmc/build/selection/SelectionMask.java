package com.mythicmc.sandboxmc.build.selection;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import net.minestom.server.instance.block.Block;
import java.util.*;

/** Immutable XYZ occupancy. Absent cells are not air: they are outside the selection. */
public final class SelectionMask {
    public static final int MAX_CELLS = 16_777_216;
    private final Vec origin;
    private final int sx, sy, sz;
    private final BitSet cells;

    public SelectionMask(Vec origin, int sx, int sy, int sz, byte[] packed) {
        if (sx < 1 || sy < 1 || sz < 1 || sx > MAX_CELLS || sy > MAX_CELLS || sz > MAX_CELLS
                || (long)sx * sy > MAX_CELLS || (long)sx * sy * sz > MAX_CELLS)
            throw new IllegalArgumentException("Invalid selection mask dimensions");
        this.origin = new Vec(origin.blockX(), origin.blockY(), origin.blockZ());
        this.sx = sx; this.sy = sy; this.sz = sz;
        cells = BitSet.valueOf(packed);
        if (cells.isEmpty() || cells.length() > sx * sy * sz)
            throw new IllegalArgumentException("Invalid selection mask cells");
    }
    public Vec origin() { return origin; }
    public int sizeX() { return sx; }
    public int sizeY() { return sy; }
    public int sizeZ() { return sz; }
    public int count() { return cells.cardinality(); }
    public byte[] packed() { return cells.toByteArray(); }
    public boolean contains(Point p) { return local(p.blockX()-origin.blockX(), p.blockY()-origin.blockY(), p.blockZ()-origin.blockZ()); }
    public boolean local(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz && cells.get((x * sy + y) * sz + z);
    }
    public SelectionMask translated(Vec delta) { return new SelectionMask(origin.add(delta), sx, sy, sz, packed()); }
    public Vec min() { return bounds(false); }
    public Vec max() { return bounds(true); }
    private Vec bounds(boolean maximum) {
        int x = maximum ? 0 : sx, y = maximum ? 0 : sy, z = maximum ? 0 : sz;
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
            int xx = i / (sy * sz), yy = i / sz % sy, zz = i % sz;
            x = maximum ? Math.max(x, xx) : Math.min(x, xx);
            y = maximum ? Math.max(y, yy) : Math.min(y, yy);
            z = maximum ? Math.max(z, zz) : Math.min(z, zz);
        }
        return origin.add(x, y, z);
    }
    public MaskLookup intersect(MaskLookup other) {
        SelectionMask self = this;
        return new MaskLookup(List.of(), MaskWorkCache.empty()) {
            @Override public boolean isPassthrough() { return false; }
            @Override public boolean isIgnored(Block.Getter world, Point pos, Block block) {
                return !self.contains(pos) || (other != null && other.isIgnored(world, pos, block));
            }
        };
    }
    @Override public boolean equals(Object o) {
        return o instanceof SelectionMask m && origin.equals(m.origin) && sx == m.sx && sy == m.sy && sz == m.sz && cells.equals(m.cells);
    }
    @Override public int hashCode() { return Objects.hash(origin, sx, sy, sz, cells); }
}
