package com.mythicmc.sandboxmc.bounds;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A plot's {@code maxXZ} is the border plane, so the block cell at {@code x == maxXZ} is outside the wall
 * even though the position is inside the box. Build jobs apply through {@code SectionChange}, which bypasses
 * {@code BoundedInstanceContainer.setBlock}, so this cell check is the last line of defence.
 */
class BlockCellBoundsTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException alreadyInitialised) {
            // another test class booted the server in this JVM
        }
    }

    @Test
    void theMaxFaceCellIsOutsideEvenThoughThePositionIsInside() {
        WorldBounds bounds = WorldBounds.box(0, 32, 0, 64);

        assertTrue(bounds.contains(32, 10, 10), "position x=32 sits on the border plane");
        // Cells: the block at x=32 occupies [32,33), entirely past the wall.
        assertFalse(bounds.containsBlock(32, 10, 10), "the block cell at x=32 is outside the wall");
        assertFalse(bounds.containsBlock(10, 10, 32), "the block cell at z=32 is outside the wall");

        assertTrue(bounds.containsBlock(31, 10, 31), "x=31,z=31 is the last cell inside");
        assertTrue(bounds.containsBlock(0, 10, 0), "the min faces are inclusive");
        // Y is inclusive block levels, unlike X and Z.
        assertTrue(bounds.containsBlock(10, 64, 10), "maxY is an inclusive block level");
        assertFalse(bounds.containsBlock(10, 65, 10), "one above maxY is outside");
    }

    @Test
    void creativeInstanceSeparatesPositionBoundsFromBlockCellBounds() {
        CreativeInstance instance = new CreativeInstance(DimensionType.OVERWORLD, null);
        instance.setChunkSupplier(LightingChunk::new);
        WorldBoundsService.set(instance, WorldBounds.box(0, 32, 0, 64));
        try {
            BlockVec onTheWall = new BlockVec(32, 10, 10);
            assertFalse(instance.isOutOfBounds(onTheWall),
                    "the position test still accepts the border plane, which is why jobs leaked");
            assertTrue(instance.isOutOfBoundsBlock(onTheWall),
                    "a block write at x=maxXZ must be rejected: it lands outside the plot wall");

            BlockVec inside = new BlockVec(31, 10, 31);
            assertFalse(instance.isOutOfBoundsBlock(inside), "the last cell inside must still be writable");
        } finally {
            WorldBoundsService.clear(instance);
            instance.close();
        }
    }
}
