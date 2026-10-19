package com.mythicmc.sandboxmc.house.storage;

import com.mythicmc.sandboxmc.bounds.FencedLightingChunk;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.light.InitialSkyLightState;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Reuses actual computed lighting only for identical, never-admitted flat starter views. */
public final class InitialLightTemplates {
    static final InitialLightTemplates SHARED = new InitialLightTemplates(2, 64L << 20, 32L << 20);

    public record FlatTerrain(int plotSize, int groundY) {
        public FlatTerrain {
            if (plotSize <= 0) throw new IllegalArgumentException("Invalid flat plot size");
        }
    }
    private record Key(Object dimension, int minSection, int maxSection, boolean skylight,
                       FlatTerrain terrain, int centerX, int centerZ, int radius) { }
    private record SectionLight(byte[] block, byte[] sky, boolean fullyLit) { }
    private record ChunkLight(int x, int z, List<SectionLight> sections) { }
    private record Template(List<ChunkLight> chunks, long bytes) { }
    private final int maxEntries;
    private final long maxBytes, maxTemplateBytes;
    private final Map<Key, Template> cache = new LinkedHashMap<>(4, .75f, true);
    private final Map<Key, CompletableFuture<Template>> building = new HashMap<>();
    private long cacheBytes;

    InitialLightTemplates(int maxEntries, long maxBytes, long maxTemplateBytes) {
        if (maxEntries < 1 || maxBytes < 1 || maxTemplateBytes < 1 || maxTemplateBytes > maxBytes)
            throw new IllegalArgumentException("Invalid lighting cache limits");
        this.maxEntries = maxEntries; this.maxBytes = maxBytes; this.maxTemplateBytes = maxTemplateBytes;
    }

    /** Returns whether stored light was reused. Computation failures remain visible to the loader. */
    boolean prepare(CreativeInstance instance, Point center, int radius, FlatTerrain terrain,
                    List<Chunk> chunks, Runnable materialize) {
        Key key = eligible(instance, center, radius, terrain, chunks);
        if (key == null) { materialize.run(); return false; }
        Template template;
        CompletableFuture<Template> pending;
        boolean producer = false;
        synchronized (this) {
            template = cache.get(key);
            pending = template == null ? building.get(key) : null;
            if (template == null && pending == null && building.size() < maxEntries) {
                pending = new CompletableFuture<>(); building.put(key, pending); producer = true;
            }
        }
        if (template != null) {
            if (!key.equals(eligible(instance, center, radius, terrain, chunks))) { materialize.run(); return false; }
            restore(instance, template); materialize.run(); return true;
        }
        if (!producer) {
            if (pending != null) {
                template = pending.join();
                if (template != null) {
                    if (!key.equals(eligible(instance, center, radius, terrain, chunks))) { materialize.run(); return false; }
                    restore(instance, template); materialize.run(); return true;
                }
            }
            materialize.run(); return false;
        }
        try {
            materialize.run();
            // No modified geometry or incomplete lighting may become the source for another world.
            template = key.equals(eligible(instance, center, radius, terrain, chunks)) ? capture(chunks) : null;
            synchronized (this) {
                if (template != null) {
                    while (!cache.isEmpty() && (cache.size() >= maxEntries || cacheBytes + template.bytes > maxBytes)) {
                        var oldest = cache.entrySet().iterator();
                        cacheBytes -= oldest.next().getValue().bytes; oldest.remove();
                    }
                    cache.put(key, template); cacheBytes += template.bytes;
                }
                building.remove(key);
            }
            pending.complete(template);
            return false;
        } catch (RuntimeException | Error failure) {
            synchronized (this) { building.remove(key); }
            pending.completeExceptionally(failure);
            throw failure;
        }
    }

    private static Key eligible(CreativeInstance instance, Point center, int radius,
                                FlatTerrain terrain, List<Chunk> chunks) {
        if (terrain == null || !instance.isInitiallyPreparing() || !instance.isWritable()
                || !instance.getPlayers().isEmpty() || radius < 0 || radius > 33
                || chunks.size() != (radius * 2 + 1) * (radius * 2 + 1)
                || instance.getChunks().size() != chunks.size()) return null;
        var dimension = instance.getCachedDimensionType();
        if (terrain.groundY < dimension.minY() || terrain.groundY >= dimension.maxY()) return null;
        Set<Long> coordinates = new HashSet<>();
        for (Chunk chunk : chunks) {
            if (!(chunk instanceof FencedLightingChunk fenced) || !fenced.isFreshlyGenerated()
                    || chunk.getInstance() != instance
                    || instance.getChunk(chunk.getChunkX(), chunk.getChunkZ()) != chunk
                    || Math.abs((long) chunk.getChunkX() - center.chunkX()) > radius
                    || Math.abs((long) chunk.getChunkZ() - center.chunkZ()) > radius
                    || !coordinates.add(IndexedWorldFile.key(chunk.getChunkX(), chunk.getChunkZ()))) return null;
            chunk.lockReadLock();
            try {
                int minX = Math.max(0, chunk.getChunkX() * 16), minZ = Math.max(0, chunk.getChunkZ() * 16);
                int maxX = Math.min(terrain.plotSize, chunk.getChunkX() * 16 + 16);
                int maxZ = Math.min(terrain.plotSize, chunk.getChunkZ() * 16 + 16);
                int expected = Math.max(0, maxX - minX) * Math.max(0, maxZ - minZ);
                for (int y = chunk.getMinSection(); y < chunk.getMaxSection(); y++) {
                    var palette = chunk.getSection(y).blockPalette();
                    if (palette.count() != (y == Math.floorDiv(terrain.groundY, 16) ? expected : 0)) return null;
                }
                var ground = chunk.getSection(Math.floorDiv(terrain.groundY, 16)).blockPalette();
                for (int x = minX; x < maxX; x++) for (int z = minZ; z < maxZ; z++)
                    if (ground.get(x & 15, terrain.groundY & 15, z & 15) != Block.GRASS_BLOCK.stateId()) return null;
            } finally { chunk.unlockReadLock(); }
        }
        return new Key(instance.getDimensionType(), dimension.minY() / 16, dimension.maxY() / 16,
                dimension.hasSkylight(), terrain, center.chunkX(), center.chunkZ(), radius);
    }

    private Template capture(List<Chunk> chunks) {
        List<ChunkLight> captured = new ArrayList<>();
        long bytes = 0;
        for (Chunk chunk : chunks) {
            List<SectionLight> sections = new ArrayList<>();
            chunk.lockReadLock();
            try {
                for (var section : chunk.getSections()) {
                    if (section.blockLight().requiresUpdate() || section.skyLight().requiresUpdate()) return null;
                    byte[] block = section.blockLight().array(), sky = section.skyLight().array();
                    bytes += block.length + sky.length + 64L;
                    if (bytes > maxTemplateBytes) return null;
                    sections.add(new SectionLight(block.clone(), sky.clone(),
                            InitialSkyLightState.captureFullyLit(section.skyLight())));
                }
            } finally { chunk.unlockReadLock(); }
            captured.add(new ChunkLight(chunk.getChunkX(), chunk.getChunkZ(), List.copyOf(sections)));
        }
        return new Template(List.copyOf(captured), bytes);
    }

    private static void restore(CreativeInstance instance, Template template) {
        if (!instance.isInitiallyPreparing() || !instance.isWritable())
            throw new IllegalStateException("Initial light restoration lost its preparation authority");
        for (ChunkLight saved : template.chunks) {
            Chunk chunk = Objects.requireNonNull(instance.getChunk(saved.x, saved.z));
            chunk.lockWriteLock();
            try {
                if (!instance.isInitiallyPreparing() || !instance.isWritable()
                        || !(chunk instanceof FencedLightingChunk fenced) || !fenced.isFreshlyGenerated())
                    throw new IllegalStateException("Initial light restoration lost its preparation authority");
                for (int i = 0; i < saved.sections.size(); i++) {
                    var section = chunk.getSections().get(i);
                    var light = saved.sections.get(i);
                    section.blockLight().set(light.block.clone());
                    InitialSkyLightState.restore(section.skyLight(), light.sky, light.fullyLit);
                }
                chunk.invalidate();
            } finally { chunk.unlockWriteLock(); }
        }
    }
}
