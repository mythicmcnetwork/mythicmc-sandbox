package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldedit.Clipboard;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FootprintTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static Decoration wall() {
        Clipboard blocks = Clipboard.of(2, 1, 1, 0, 0, 0, new Block[]{Block.STONE, Block.AIR});
        DecorationManifest manifest = new DecorationManifest();
        manifest.id = "wall";
        manifest.dx = 2;
        manifest.dy = 1;
        manifest.dz = 1;
        return new Decoration(manifest, blocks, new DecorationBundle());
    }

    @Test
    void occupiesOnlyTheSolidCell() {
        Decoration deco = wall();
        DecorationPlacement none = new DecorationPlacement(deco, 0, 64, 0, Rotation.NONE, false);
        assertTrue(none.occupies(0, 64, 0), "stone cell should be protected");
        assertFalse(none.occupies(1, 64, 0), "air cell should not be protected");
        assertFalse(none.occupies(0, 65, 0), "block above should not be protected");
        assertFalse(none.occupies(2, 64, 0), "block outside footprint should not be protected");
    }

    @Test
    void occupancyFollowsRotation() {
        Decoration deco = wall();
        // CW90 with dx=2,dz=1: local (0,0,0)->(10,64,20) [stone], (1,0,0)->(10,64,21) [air].
        DecorationPlacement turned = new DecorationPlacement(deco, 10, 64, 20, Rotation.CW90, false);
        assertTrue(turned.occupies(10, 64, 20), "rotated stone cell should be protected");
        assertFalse(turned.occupies(10, 64, 21), "rotated air cell should not be protected");
        assertFalse(turned.occupies(11, 64, 20), "outside the rotated footprint should not be protected");
    }
}
