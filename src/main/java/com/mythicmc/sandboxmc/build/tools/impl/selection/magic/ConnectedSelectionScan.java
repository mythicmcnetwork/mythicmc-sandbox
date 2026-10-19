package com.mythicmc.sandboxmc.build.tools.impl.selection.magic;

import com.mythicmc.sandboxmc.build.selection.SelectionMask;
import it.unimi.dsi.fastutil.bytes.ByteArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import java.util.BitSet;
import java.util.Set;

/** Resumable 26-neighbor traversal. Chunk edges never break a connected object.
 * Trees (logs and leaves) join other blocks only through a shared face, so a canopy brushing a wall
 * diagonally stays separate, and never join natural rock (cliffs, rock pillars) at all. Paving laid on the ground below the click is a boundary, like terrain. */
public final class ConnectedSelectionScan {
    @FunctionalInterface public interface Source { Block get(int x, int y, int z); }
    private static final Set<String> GROUND = Set.of("grass_block", "dirt", "coarse_dirt", "rooted_dirt",
            "podzol", "mycelium", "sand", "red_sand", "gravel", "mud", "bedrock", "dirt_path");
    private static final Set<String> GROUND_COVER = Set.of("short_grass", "tall_grass", "fern", "large_fern",
            "dead_bush", "bush", "short_dry_grass", "tall_dry_grass", "leaf_litter", "pink_petals", "wildflowers");
    private static final Set<String> FLOWERS = Set.of("dandelion", "poppy", "blue_orchid", "allium", "azure_bluet",
            "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower",
            "lily_of_the_valley", "wither_rose", "torchflower", "sunflower", "lilac", "rose_bush", "peony", "pitcher_plant");
    private static final int MAX_SELECTED = 500_000, MAX_VISITED = 4_000_000;
    /** Horizontal reach from the click. Anything wider has almost always leaked into neighbouring builds,
     * so the scan fails as soon as it gets there instead of crawling the whole area first. */
    public static final int MAX_REACH = 128;
    /** An edge kind is the source block's class times two, plus one for a diagonal step. */
    private static final int OTHER = 0, TREE = 1, ROCK = 2;
    private static byte edge(int sourceClass, boolean diagonal) { return (byte) (sourceClass * 2 + (diagonal ? 1 : 0)); }
    private static final byte SEED = edge(OTHER, false);
    private final Source source;
    private final Vec seed;
    private final int minY;
    /** One visited set per edge kind: a block rejected through a diagonal tree edge stays reachable through a face. */
    private final LongOpenHashSet[] visited = java.util.stream.Stream.generate(LongOpenHashSet::new).limit(6)
            .toArray(LongOpenHashSet[]::new);
    /** Cells whose outcome no longer depends on how they were reached. */
    private final LongOpenHashSet decided = new LongOpenHashSet();
    private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private final ByteArrayFIFOQueue edges = new ByteArrayFIFOQueue();
    private final LongArrayList selected = new LongArrayList();
    private boolean complete;
    private int floorY = Integer.MIN_VALUE;
    private final java.util.Set<Integer> checkedFloorLevels = new java.util.HashSet<>();

    /** Recognize a broad supporting plane by geometry, regardless of its block palette.
     * Probes stop at the first gap, so narrow branches and floating details stay cheap.
     * Only levels below the click qualify; exposed outer samples distinguish a floor
     * from a solid interior. Missing chunks leave the level unchecked for retry.
     */
    private boolean supportingFloor(int x, int y, int z) {
        if (y >= seed.blockY() || checkedFloorLevels.contains(y)) return false;
        int exposed = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            for (int distance = 1; distance <= 24; distance++) {
                Block sample = source.get(x + dx * distance, y, z + dz * distance);
                if (!sample.isSolid() || sample.isAir()) {
                    checkedFloorLevels.add(y);
                    return false;
                }
                // A display yard can have other assets at the ends of the rays.
                // Sample a band, rather than requiring six empty endpoints.
                if (distance >= 16 && source.get(x + dx * distance, y + 1, z + dz * distance).isAir())
                    exposed++;
            }
        }
        checkedFloorLevels.add(y);
        return exposed >= 18; // At least a quarter of the 72 outer samples are exposed.
    }

    private void restartAboveFloor(int y) {
        floorY = y;
        for (LongOpenHashSet set : visited) set.clear();
        decided.clear(); queue.clear(); edges.clear(); selected.clear();
        lowX = lowY = lowZ = Integer.MAX_VALUE;
        highX = highY = highZ = Integer.MIN_VALUE;
        enqueue(pack(seed.blockX(), seed.blockY(), seed.blockZ()), SEED);
    }

    private void enqueue(long key, byte edge) {
        if (!decided.contains(key) && visited[edge].add(key)) { queue.enqueue(key); edges.enqueue(edge); }
    }

    private int visitedCount() { int count = 0; for (LongOpenHashSet set : visited) count += set.size(); return count; }

    private int lowX=Integer.MAX_VALUE, lowY=Integer.MAX_VALUE, lowZ=Integer.MAX_VALUE;
    private int highX=Integer.MIN_VALUE, highY=Integer.MIN_VALUE, highZ=Integer.MIN_VALUE;

    public ConnectedSelectionScan(Source source, Vec seed, int minY) {
        this.source=source; this.seed=seed; this.minY=minY;
        enqueue(pack(seed.blockX(),seed.blockY(),seed.blockZ()), SEED);
    }
    public boolean complete() { return complete; }
    public int count() { return selected.size(); }
    public static boolean terrain(Block block) { return GROUND.contains(block.name().replace("minecraft:", "")); }

    static boolean tree(Block block) {
        String name = block.name();
        return name.endsWith("_log") || name.endsWith("_wood") || name.endsWith("_leaves")
                || name.endsWith("_stem") && !name.endsWith("mushroom_stem") || name.endsWith("_hyphae")
                || name.equals("minecraft:mangrove_roots");
    }

    private static final Set<String> ROCK_NAMES = Set.of("stone", "cobblestone", "mossy_cobblestone", "andesite",
            "diorite", "granite", "tuff", "calcite", "deepslate", "cobbled_deepslate", "basalt", "blackstone");

    /** Natural rock: trees never grow out of it, so a canopy or trunk touching a cliff or a rock
     * pillar stays separate from it. Includes its slabs, stairs and walls, and all plain terracotta. */
    static boolean rock(Block block) {
        String name = block.name().replace("minecraft:", "");
        for (String suffix : new String[]{"_slab", "_stairs", "_wall"})
            if (name.endsWith(suffix)) { name = name.substring(0, name.length() - suffix.length()); break; }
        return ROCK_NAMES.contains(name) || name.endsWith("terracotta") && !name.endsWith("glazed_terracotta");
    }

    private static int blockClass(Block block) { return tree(block) ? TREE : rock(block) ? ROCK : OTHER; }

    /** Thin blocks a path is capped with. */
    private static boolean low(Block block) {
        String name = block.name();
        return name.endsWith("_slab") || name.endsWith("_stairs") || name.endsWith("_carpet")
                || name.endsWith("_pressure_plate") || name.endsWith("_trapdoor");
    }

    private static final int PAVING_RUN = 7;

    /** Paving laid into or onto the ground below the click. A path runs on; a lamp plinth or planter
     * rim of the same blocks is short, so it stays part of the object. Reads happen before dequeue. */
    private boolean paving(Block block, int x, int y, int z) {
        if (y >= seed.blockY() || tree(block) || !pavingColumn(block, x, y, z)) return false;
        int[][] axes = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        for (int[] axis : axes) {
            int run = 1;
            for (int sign = -1; sign <= 1; sign += 2)
                for (int step = 1; step < PAVING_RUN && run < PAVING_RUN; step++) {
                    int px = x + axis[0] * step * sign, pz = z + axis[1] * step * sign;
                    if (!pavingAround(px, y, pz)) break;
                    run++;
                }
            if (run >= PAVING_RUN) return true;
        }
        return false;
    }

    /** The path surface may step up or down a block, such as a slab cap beside the paving it sits on. */
    private boolean pavingAround(int x, int y, int z) {
        for (int dy : new int[]{0, 1, -1})
            if (pavingColumn(source.get(x, y + dy, z), x, y + dy, z)) return true;
        return false;
    }

    private boolean pavingColumn(Block block, int x, int y, int z) {
        if (block.isAir() || tree(block) || terrain(block)) return false;
        Block below = source.get(x, y - 1, z);
        if (terrain(below)) {
            Block above = source.get(x, y + 1, z);
            return !above.isSolid() || low(above) && !tree(above) && !source.get(x, y + 2, z).isSolid();
        }
        return low(block) && below.isSolid() && !tree(below) && terrain(source.get(x, y - 2, z))
                && !source.get(x, y + 1, z).isSolid();
    }

    private boolean groundVegetation(Block block, int x, int y, int z) {
        String name=block.name().replace("minecraft:", "");
        boolean cover=GROUND_COVER.contains(name);
        if (!cover && !FLOWERS.contains(name)) return false;
        // Ground plants cannot bridge objects. Plants placed on leaves (often a lone top half) stay part of the tree.
        Block support=source.get(x,y-1,z);
        if (support.name().equals(block.name())) support=source.get(x,y-2,z);
        return cover ? !tree(support) : terrain(support);
    }

    /** A missing chunk may throw from Source; the current cell remains pending for retry. */
    public void advance(int budget, long deadlineNanos) {
        while (budget-- > 0 && System.nanoTime() < deadlineNanos && !complete) {
            if (queue.isEmpty()) { complete=true; continue; }
            long key=queue.firstLong();
            byte edge=edges.firstByte();
            if (decided.contains(key)) { queue.dequeueLong(); edges.dequeueByte(); continue; }
            int x=x(key), y=y(key), z=z(key);
            Block block=source.get(x,y,z); // do not dequeue until the chunk is available
            if (selected.isEmpty() && x==seed.blockX() && y==seed.blockY() && z==seed.blockZ()
                    && terrain(block))
                throw new IllegalStateException("Click a structure block, such as its trunk, branch, leaves, or wall; terrain is excluded.");
            boolean vegetation=groundVegetation(block,x,y,z); // resolve support before dequeue for chunk retries
            if (y > floorY && !block.isAir() && !terrain(block) && !vegetation
                    && block.isSolid() && supportingFloor(x, y, z)) {
                restartAboveFloor(y);
                continue;
            }
            boolean paved=!block.isAir() && paving(block,x,y,z); // may need a neighbouring chunk
            queue.dequeueLong(); edges.dequeueByte();
            // Stop at terrain wherever it occurs, including hills and raised planting beds.
            // A global floor both leaked uphill and clipped branches below the clicked surface.
            if (y<minY || y<=floorY || block.isAir() || block.name().equals("minecraft:water")
                    || block.name().equals("minecraft:lava") || terrain(block) || vegetation || paved) {
                decided.add(key);
                continue;
            }
            int kind=blockClass(block), from=edge/2;
            boolean diagonalStep=(edge&1)==1, tree=kind==TREE;
            // Rejections depend on how the cell was reached, so it stays reachable another way.
            if (from==TREE && kind==ROCK || from==ROCK && tree) continue; // trees never join rock
            if (diagonalStep && (from==TREE)!=tree) continue; // trees join other blocks only through a face
            if (Math.abs(x-seed.blockX())>MAX_REACH || Math.abs(z-seed.blockZ())>MAX_REACH)
                throw new IllegalStateException("The object reaches more than "+MAX_REACH
                        +" blocks from where you clicked, so it is probably joined to nearby builds. No partial selection was applied.");
            decided.add(key);
            selected.add(key);
            lowX=Math.min(lowX,x); lowY=Math.min(lowY,y); lowZ=Math.min(lowZ,z);
            highX=Math.max(highX,x); highY=Math.max(highY,y); highZ=Math.max(highZ,z);
            if (selected.size()>MAX_SELECTED || (long)(highX-lowX+1)*(highY-lowY+1)*(highZ-lowZ+1)>SelectionMask.MAX_CELLS)
                throw new IllegalStateException("Connected structure exceeds the selection limit; no partial selection was applied.");
            byte face=edge(kind,false), diagonal=edge(kind,true);
            for(int dx=-1;dx<=1;dx++) for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) {
                if(dx==0 && dy==0 && dz==0 || y+dy<minY || y+dy<=floorY) continue;
                enqueue(pack(x+dx,y+dy,z+dz), Math.abs(dx)+Math.abs(dy)+Math.abs(dz)==1?face:diagonal);
            }
            if(visitedCount()>MAX_VISITED) throw new IllegalStateException("Search exceeds the safety limit; no partial selection was applied.");
        }
    }
    public SelectionMask result() {
        if(!complete || selected.isEmpty()) throw new IllegalStateException("No complete structure found above the ground.");
        int sx=highX-lowX+1, sy=highY-lowY+1, sz=highZ-lowZ+1;
        BitSet bits=new BitSet(sx*sy*sz);
        for(int i=0;i<selected.size();i++) {
            long key=selected.getLong(i);
            bits.set(((x(key)-lowX)*sy+y(key)-lowY)*sz+z(key)-lowZ);
        }
        return new SelectionMask(new Vec(lowX,lowY,lowZ),sx,sy,sz,bits.toByteArray());
    }
    private static long pack(int x,int y,int z) { return ((long)x & 0x3ffffffL)<<38 | ((long)z & 0x3ffffffL)<<12 | ((long)y & 0xfffL); }
    private static int x(long p) { return (int)(p>>38); }
    private static int y(long p) { return (int)(p<<52>>52); }
    private static int z(long p) { return (int)(p<<26>>38); }
}
