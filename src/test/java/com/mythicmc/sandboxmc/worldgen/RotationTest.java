package com.mythicmc.sandboxmc.worldgen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RotationTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void cellMapIsABijectionIntoTheRotatedFootprint() {
        int dx = 3, dz = 2;
        for (Rotation rotation : Rotation.values()) {
            int rdx = rotation.rotatedDx(dx, dz);
            int rdz = rotation.rotatedDz(dx, dz);
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < dx; i++) {
                for (int k = 0; k < dz; k++) {
                    int[] off = rotation.map(i, k, dx, dz, false);
                    assertTrue(off[0] >= 0 && off[0] < rdx && off[1] >= 0 && off[1] < rdz,
                            rotation + " out of bounds: " + off[0] + "," + off[1]);
                    assertTrue(seen.add(off[0] + "," + off[1]), rotation + " collided at " + off[0] + "," + off[1]);
                }
            }
            assertEquals(dx * dz, seen.size(), rotation + " did not cover the footprint");
        }
    }

    @Test
    void invMapInvertsMap() {
        int dx = 3, dz = 2;
        for (Rotation rotation : Rotation.values()) {
            for (boolean mirror : new boolean[]{false, true}) {
                for (int i = 0; i < dx; i++) {
                    for (int k = 0; k < dz; k++) {
                        int[] off = rotation.map(i, k, dx, dz, mirror);
                        int[] back = rotation.invMap(off[0], off[1], dx, dz, mirror);
                        assertEquals(i, back[0], rotation + " mirror=" + mirror + " i");
                        assertEquals(k, back[1], rotation + " mirror=" + mirror + " k");
                    }
                }
            }
        }
    }

    @Test
    void noneIsIdentity() {
        int[] off = Rotation.NONE.map(2, 1, 3, 2, false);
        assertEquals(2, off[0]);
        assertEquals(1, off[1]);
    }

    @Test
    void facingRotatesClockwise() {
        Block north = Block.OAK_STAIRS.withProperty("facing", "north");
        assertEquals("east", Rotation.CW90.rotate(north, false).getProperty("facing"));
        assertEquals("south", Rotation.CW180.rotate(north, false).getProperty("facing"));
        assertEquals("west", Rotation.CW270.rotate(north, false).getProperty("facing"));
        assertEquals("north", Rotation.NONE.rotate(north, false).getProperty("facing"));
    }

    @Test
    void axisSwapsOnQuarterTurns() {
        Block logX = Block.OAK_LOG.withProperty("axis", "x");
        assertEquals("z", Rotation.CW90.rotate(logX, false).getProperty("axis"));
        assertEquals("x", Rotation.CW180.rotate(logX, false).getProperty("axis"));
    }
}
