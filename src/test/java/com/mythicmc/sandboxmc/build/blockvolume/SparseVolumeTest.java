package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockArray;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockMap;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SparseVolumeTest {

    private static BlockVolume sphere(int r) {
        BlockVolumeBuilder b = new BlockVolumeBuilder();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + y * y + z * z <= r * r) {
                        b.set(1000 + x, 100 + y, 1000 + z, Block.STONE);
                    }
                }
            }
        }
        return b.build();
    }

    private static BlockVolume scattered(int span, int step) {
        BlockVolumeBuilder b = new BlockVolumeBuilder();
        for (int x = 0; x < span; x += step) {
            for (int y = 0; y < span; y += step) {
                for (int z = 0; z < span; z += step) {
                    b.set(1000 + x, 100 + y, 1000 + z, Block.STONE);
                }
            }
        }
        return b.build();
    }

    @Test
    void sphereUsesTheDenseArrayBecauseItIsCheaper() {
        BlockVolume volume = sphere(20);
        assertInstanceOf(BlockArray.class, volume, "a sphere is ~52% dense, an array is far smaller than a map");
    }

    @Test
    void trulySparseSelectionsStillUseTheMap() {
        BlockVolume volume = scattered(60, 6);
        assertInstanceOf(BlockMap.class, volume, "well under the ~4% break-even, the map is cheaper");
    }

    @Test
    void denseIsSmallerThanSparseForASphere() {
        BlockVolume dense = sphere(20);
        assertTrue(dense.sizeInBytes() < 3_000_000L,
                "dense sphere should be well under the ~3.2MB the map representation cost");
    }

    @Test
    void aSparseVolumeReportsItsRealBoundingBox() {
        // Regression: the builder passed max.min(min) as dimensions (which is just min), and the
        // decoder derived every axis from dx(). Both made toCuboid() nonsense for sparse volumes.
        BlockVolume volume = scattered(60, 6);
        BoundingBox box = volume.toCuboid();

        assertEquals(55.0, box.width(), 0.001);
        assertEquals(55.0, box.height(), 0.001);
        assertEquals(55.0, box.depth(), 0.001);
        assertEquals(1000.0, box.relativeStart().x(), 0.001);
        assertEquals(100.0, box.relativeStart().y(), 0.001);
        assertEquals(1000.0, box.relativeStart().z(), 0.001);
    }

    @Test
    void aSingleBlockSparseVolumeIsOneWideNotZero() {
        BlockVolumeBuilder b = new BlockVolumeBuilder();
        b.set(5, 6, 7, Block.STONE);
        BoundingBox box = b.build().toCuboid();
        assertEquals(1.0, box.width(), 0.001);
        assertEquals(1.0, box.height(), 0.001);
        assertEquals(1.0, box.depth(), 0.001);
    }
}
