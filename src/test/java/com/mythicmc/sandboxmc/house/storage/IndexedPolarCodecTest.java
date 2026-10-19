package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import net.hollowcube.polar.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class IndexedPolarCodecTest {
    @TempDir Path dir;
    static PolarChunk noise(int x, int z, int sections, Random random) {
        PolarSection[] data = new PolarSection[sections];
        String[] palette = {"minecraft:stone", "minecraft:dirt", "minecraft:grass_block", "minecraft:gold_block",
                "minecraft:iron_block", "minecraft:diamond_block", "minecraft:emerald_block", "minecraft:coal_block",
                "minecraft:oak_planks", "minecraft:birch_planks", "minecraft:glass", "minecraft:sand",
                "minecraft:gravel", "minecraft:bedrock", "minecraft:obsidian", "minecraft:cobblestone"};
        for (int i = 0; i < sections; i++) {
            int[] blocks = new int[4096];
            for (int j = 0; j < blocks.length; j++) blocks[j] = random.nextInt(palette.length);
            data[i] = new PolarSection(palette, blocks, new String[]{"minecraft:plains"}, new int[0],
                    PolarSection.LightContent.EMPTY, null, PolarSection.LightContent.EMPTY, null);
        }
        return new PolarChunk(x, z, data, List.of(), new int[32][], new byte[]{4, 5, 6});
    }
    @Test void independentlyCompressedChunkPreservesAllSections() throws Exception {
        var metadata = new PolarWorld();
        var original = noise(624, 624, 24, new Random(123));
        byte[] encoded = IndexedHouseLoader.encode(metadata, original);
        var decoded = PolarReader.read(encoded).chunkAt(624, 624);
        assertNotNull(decoded);
        assertArrayEquals(original.userData(), decoded.userData());
        for (int i = 0; i < 24; i++) {
            assertArrayEquals(original.sections()[i].blockPalette(), decoded.sections()[i].blockPalette());
            assertArrayEquals(original.sections()[i].blockData(), decoded.sections()[i].blockData());
        }
        assertTrue(encoded.length < 80_000);
    }
    @Test void legacyMigrationRetainsOriginalAndDistantChunk() throws Exception {
        var source = new PolarWorld();
        var chunk = noise(624, 624, 24, new Random(9));
        source.updateChunkAt(624, 624, chunk);
        source.userData(new byte[]{7, 8});
        byte[] original = PolarWriter.write(source);
        Files.write(dir.resolve("world.polar"), original);
        var target = IndexedWorldFile.create(dir.resolve("world.myworld"), IndexedHouseLoader.metadataBytes(source));
        target.save(Map.of(IndexedWorldFile.key(624, 624), IndexedHouseLoader.encode(source, chunk)));
        var opened = new IndexedWorldFile(dir.resolve("world.myworld"));
        assertArrayEquals(new byte[]{7, 8}, PolarReader.read(opened.metadata()).userData());
        assertArrayEquals(chunk.sections()[0].blockData(),
                PolarReader.read(opened.readChunk(624, 624)).chunkAt(624, 624).sections()[0].blockData());
        assertArrayEquals(original, Files.readAllBytes(dir.resolve("world.polar")));
    }
}
