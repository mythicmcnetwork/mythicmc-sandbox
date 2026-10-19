package com.mythicmc.sandboxmc.house;

import net.hollowcube.polar.PolarLoader;
import com.mythicmc.sandboxmc.house.storage.IndexedHouseLoader;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.anvil.AnvilLoader;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Indexed world container with independently compressed chunk records; reads load only the requested index page and
 * chunk. Polar is the per-chunk codec and legacy import format. Existing Polar/Anvil files are kept as migration
 * backups.
 */
public final class HouseWorld {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseWorld.class);

    static final String POLAR_FILE = "world.polar";
    private static final String ANVIL_REGION_DIR = "region";

    private HouseWorld() {
    }

    /**
     * Open indexed storage, importing legacy data once when needed. Only absent index entries fall through to the
     * generator; corrupt or missing referenced data must fail closed.
     */
    static ChunkLoader loader(Path dir, int plotSize) {
        Path polar = dir.resolve(POLAR_FILE);
        try {
            if (!Files.exists(dir.resolve(IndexedHouseLoader.FILE_NAME))
                    && !Files.exists(polar) && hasAnvilData(dir.resolve(ANVIL_REGION_DIR))) {
                migrateAnvilToPolar(dir, polar, plotSize);
                if (!Files.isRegularFile(polar)) throw new IOException("Anvil migration did not produce a Polar file");
            }
            return IndexedHouseLoader.open(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open house world at " + dir, e);
        }
    }

    private static boolean hasAnvilData(Path region) throws IOException {
        if (!Files.isDirectory(region)) {
            return false;
        }
        try (Stream<Path> files = Files.list(region)) {
            return files.anyMatch(p -> p.getFileName().toString().endsWith(".mca"));
        }
    }

    /** Imports once; the region/ directory is left as a backup, never deleted. */
    private static void migrateAnvilToPolar(Path dir, Path polar, int plotSize) throws IOException {
        LOGGER.info("Migrating house world {} from Anvil to Polar...", dir);
        InstanceContainer temp = new InstanceContainer(
                UUID.randomUUID(), DimensionType.OVERWORLD, new AnvilLoader(dir));
        temp.setChunkSupplier(LightingChunk::new);
        // Missing Anvil chunks fall through to the live house generator. Install it on the migration instance too, or
        // Polar records those chunks as empty and the generator can never repair them.
        temp.setGenerator(unit -> {
            Point start = unit.absoluteStart();
            Point end = start.add(unit.size());
            Point min = new Vec(Math.max(0, start.x()), 0, Math.max(0, start.z()));
            Point max = new Vec(Math.min(plotSize, end.x()), 1, Math.min(plotSize, end.z()));
            if (min.x() < max.x() && min.z() < max.z()) {
                unit.modifier().fill(min, max, Block.GRASS_BLOCK);
            }
        });
        MinecraftServer.getInstanceManager().registerInstance(temp);
        try {
            // plotSize is an exclusive block bound, so the last plot chunk contains plotSize - 1.
            int maxChunk = (Math.max(1, plotSize) - 1) >> 4;
            List<CompletableFuture<Chunk>> loads = new ArrayList<>();
            for (int cx = 0; cx <= maxChunk; cx++) {
                for (int cz = 0; cz <= maxChunk; cz++) {
                    loads.add(temp.loadChunk(cx, cz));
                }
            }
            CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new)).join();
            temp.setChunkLoader(new PolarLoader(polar));
            temp.saveChunksToStorage().join();
            LOGGER.info("Migrated house world {} to Polar ({} chunks, region/ kept as backup)",
                    dir, loads.size());
        } finally {
            MinecraftServer.getInstanceManager().unregisterInstance(temp);
        }
    }
}
