package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import net.hollowcube.polar.*;

public final class IndexedWorldBenchmark {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        Files.createDirectories(dir);
        Path legacy = dir.resolve("noise.polar"), indexed = dir.resolve("noise.myworld");
        PolarWorld world = new PolarWorld();
        var file = IndexedWorldFile.create(indexed, IndexedHouseLoader.metadataBytes(world));
        var random = new Random(832761);
        var batch = new HashMap<Long, byte[]>();
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                PolarChunk chunk = IndexedPolarCodecTest.noise(x, z, 24, random);
                world.updateChunkAt(x, z, chunk);
                batch.put(IndexedWorldFile.key(x, z), IndexedHouseLoader.encode(world, chunk));
            }
            file.save(batch);
            batch.clear();
        }
        Files.write(legacy, PolarWriter.write(world));
        world = null;
        System.gc();
        long[] fullTimes = new long[5], nearTimes = new long[5];
        int bytes = 0;
        for (int run = 0; run < 5; run++) {
            long start = System.nanoTime();
            var full = PolarReader.read(Files.readAllBytes(legacy));
            fullTimes[run] = System.nanoTime() - start;
            if (full.chunks().size() != 1024) throw new AssertionError();
            full = null;
            var counted = new IndexedWorldFileTest.CountingSource(IndexedWorldFile.local(indexed));
            start = System.nanoTime();
            var reader = new IndexedWorldFile(counted);
            for (int x = 12; x <= 20; x++) for (int z = 12; z <= 20; z++)
                if (PolarReader.read(reader.readChunk(x, z)).chunkAt(x, z) == null) throw new AssertionError();
            nearTimes[run] = System.nanoTime() - start;
            bytes = counted.bytes;
            System.gc();
        }
        Arrays.sort(fullTimes); Arrays.sort(nearTimes);
        System.out.printf(Locale.ROOT, "512x512x384 random 16-state blocks; 1024 chunks%n");
        System.out.printf(Locale.ROOT, "Legacy bytes=%d Indexed bytes=%d Spawn(81 chunks) bytes read=%d%n",
                Files.size(legacy), Files.size(indexed), bytes);
        System.out.printf(Locale.ROOT, "Local filesystem read+decode, 5 runs: full median=%.2fms; indexed spawn median=%.2fms, max=%.2fms%n",
                fullTimes[2]/1e6, nearTimes[2]/1e6, nearTimes[4]/1e6);
        System.out.println("Not an AWS, cold-cache, Minestom initialization or real-client join benchmark.");
    }
}
