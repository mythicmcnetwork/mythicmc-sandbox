package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockArray;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockUniform;
import com.mythicmc.sandboxmc.build.blockvolume.iterator.VolumeIterator;
import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import com.mythicmc.sandboxmc.build.blockvolume.util.RelativePos;
import com.mythicmc.sandboxmc.build.blockvolume.util.VolumeBlockEntity;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockUniformTest {
    private static final int OX = 10;
    private static final int OY = 64;
    private static final int OZ = 20;
    private static final int SX = 4;
    private static final int SY = 3;
    private static final int SZ = 5;

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static BlockVolume buildSolid(Block block) {
        BlockVolumeBuilder builder = new BlockVolumeBuilder();
        for (int y = 0; y < SY; ++y) {
            for (int z = 0; z < SZ; ++z) {
                for (int x = 0; x < SX; ++x) {
                    builder.set(OX + x, OY + y, OZ + z, block);
                }
            }
        }
        return builder.build();
    }

    // An independent BlockArray for the same solid region, matching what build() produced before BlockUniform.
    private static BlockArray expectedArray(Block block) {
        BlockVec position = new BlockVec(OX, OY, OZ);
        BlockVec dimensions = new BlockVec(SX, SY, SZ);
        int volume = SX * SY * SZ;
        Block[] dataYZX = new Block[volume];
        for (int y = 0; y < SY; ++y) {
            for (int z = 0; z < SZ; ++z) {
                for (int x = 0; x < SX; ++x) {
                    int index = BlockArray.computeIndexYZX(dimensions, x, y, z);
                    dataYZX[index] = block;
                }
            }
        }
        DumbPalette palette = new DumbPalette(Set.of(block));
        return new BlockArray(position, dimensions, palette, dataYZX, volume, Map.<RelativePos, VolumeBlockEntity>of());
    }

    @Test
    void solidSingleTypeReturnsUniform() {
        BlockVolume volume = buildSolid(Block.STONE);
        assertInstanceOf(BlockUniform.class, volume);
    }

    @Test
    void matchesBlockArrayEverywhere() {
        BlockUniform uniform = assertInstanceOf(BlockUniform.class, buildSolid(Block.STONE));
        BlockArray array = expectedArray(Block.STONE);

        assertEquals(array.count(), uniform.count());
        assertEquals(array.toCuboid(), uniform.toCuboid());

        for (int y = -2; y < SY + 2; ++y) {
            for (int z = -2; z < SZ + 2; ++z) {
                for (int x = -2; x < SX + 2; ++x) {
                    Block a = array.getBlock(OX + x, OY + y, OZ + z);
                    Block u = uniform.getBlock(OX + x, OY + y, OZ + z);
                    assertEquals(a, u, "mismatch at " + x + "," + y + "," + z);
                }
            }
        }

        List<String> arrayOrder = collect(array.iterator());
        List<String> uniformOrder = collect(uniform.iterator());
        assertEquals(arrayOrder, uniformOrder);
    }

    private static List<String> collect(VolumeIterator it) {
        List<String> out = new ArrayList<>();
        while (it.hasNext()) {
            it.next((x, y, z, block) -> out.add(x + "," + y + "," + z + "=" + block.name()));
        }
        return out;
    }

    @Test
    void twoTypesDoesNotReturnUniform() {
        BlockVolumeBuilder builder = new BlockVolumeBuilder();
        for (int y = 0; y < SY; ++y) {
            for (int z = 0; z < SZ; ++z) {
                for (int x = 0; x < SX; ++x) {
                    Block block = (x == 0 && y == 0 && z == 0) ? Block.DIRT : Block.STONE;
                    builder.set(OX + x, OY + y, OZ + z, block);
                }
            }
        }
        BlockVolume volume = builder.build();
        assertFalse(volume instanceof BlockUniform);
    }

    @Test
    void holeDoesNotReturnUniform() {
        BlockVolumeBuilder builder = new BlockVolumeBuilder();
        for (int y = 0; y < SY; ++y) {
            for (int z = 0; z < SZ; ++z) {
                for (int x = 0; x < SX; ++x) {
                    if (x == 1 && y == 1 && z == 1) continue;
                    builder.set(OX + x, OY + y, OZ + z, Block.STONE);
                }
            }
        }
        BlockVolume volume = builder.build();
        assertFalse(volume instanceof BlockUniform);
    }

    @Test
    void codecRoundTripPreservesEveryBlock() throws Exception {
        BlockVolume original = buildSolid(Block.STONE);
        assertInstanceOf(BlockUniform.class, original);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        BlockVolumeCodec.INSTANCE.encode(original, new MinecraftOutputStream(bytes));
        BlockVolume decoded = BlockVolumeCodec.INSTANCE.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(original.count(), decoded.count());
        assertEquals(original.toCuboid(), decoded.toCuboid());
        for (int y = 0; y < SY; ++y) {
            for (int z = 0; z < SZ; ++z) {
                for (int x = 0; x < SX; ++x) {
                    Block o = original.getBlock(OX + x, OY + y, OZ + z);
                    Block d = decoded.getBlock(OX + x, OY + y, OZ + z);
                    assertEquals(o, d, "mismatch at " + x + "," + y + "," + z);
                }
            }
        }
        assertNull(decoded.getBlock(OX - 1, OY, OZ));
    }
}
