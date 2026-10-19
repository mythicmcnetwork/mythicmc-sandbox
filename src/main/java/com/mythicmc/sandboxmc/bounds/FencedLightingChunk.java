package com.mythicmc.sandboxmc.bounds;

import net.minestom.server.instance.Instance;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;

/** Covers direct chunk writes used by bulk build jobs as well as ordinary instance writes. */
public final class FencedLightingChunk extends LightingChunk {
    private volatile boolean freshlyGenerated;
    public FencedLightingChunk(Instance instance, int x, int z) { super(instance, x, z); }
    @Override public void onGenerate() {
        super.onGenerate();
        freshlyGenerated = true;
    }
    public boolean isFreshlyGenerated() { return freshlyGenerated; }

    /** CACHED block reads can only find handlers in entries, including handlers attached to AIR. */
    public boolean hasCachedBlocks() {
        lockReadLock();
        try { return !entries.isEmpty(); }
        finally { unlockReadLock(); }
    }

    private boolean writable() {
        return !(getInstance() instanceof BoundedInstanceContainer bounded) || bounded.isWritable();
    }
    @Override public void setBlock(int x, int y, int z, Block block,
                                   BlockHandler.Placement placement, BlockHandler.Destroy destroy) {
        if (writable()) {
            freshlyGenerated = false;
            super.setBlock(x, y, z, block, placement, destroy);
        }
    }
    @Override public void setBiome(int x, int y, int z,
            net.minestom.server.registry.RegistryKey<net.minestom.server.world.biome.Biome> biome) {
        if (writable()) {
            freshlyGenerated = false;
            super.setBiome(x, y, z, biome);
        }
    }
    @Override public void tick(long time) {
        if (getInstance() instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative
                && creative.isInitiallyPreparing()) return;
        if (writable()) super.tick(time);
    }
}
