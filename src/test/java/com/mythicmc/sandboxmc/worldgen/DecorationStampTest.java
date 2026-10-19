package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldedit.Clipboard;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecorationStampTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    static final class RecordingSetter implements Block.Setter {
        final Map<String, Block> blocks = new HashMap<>();

        @Override
        public void setBlock(int x, int y, int z, Block block) {
            blocks.put(x + "," + y + "," + z, block);
        }

        @Override
        public void setBlock(Point point, Block block) {
            setBlock(point.blockX(), point.blockY(), point.blockZ(), block);
        }

        Block at(int x, int y, int z) {
            return blocks.get(x + "," + y + "," + z);
        }
    }

    @Test
    void stampsRotatedBlocksWithStateAndNbt() {
        Block[] cells = {
                Block.OAK_STAIRS.withProperty("facing", "north"),
                Block.OAK_SIGN.withProperty("rotation", "0")
        };
        Clipboard blocks = Clipboard.of(2, 1, 1, 0, 0, 0, cells);
        DecorationManifest manifest = new DecorationManifest();
        manifest.id = "marker";
        manifest.dx = 2;
        manifest.dy = 1;
        manifest.dz = 1;
        DecorationBundle bundle = new DecorationBundle();
        bundle.blockEntities.put("1,0,0", "{is_waxed:1b}");
        Decoration deco = new Decoration(manifest, blocks, bundle);

        DecorationPlacement placement = new DecorationPlacement(deco, 10, 64, 20, Rotation.CW90, false);
        RecordingSetter setter = new RecordingSetter();
        DecorationStamp.stamp(setter, placement);

        // CW90 with dx=2,dz=1: local (0,0,0)->(10,64,20), local (1,0,0)->(10,64,21).
        Block stair = setter.at(10, 64, 20);
        assertNotNull(stair, "stair not stamped");
        assertEquals("east", stair.getProperty("facing"), "stair facing not rotated CW90");

        Block sign = setter.at(10, 64, 21);
        assertNotNull(sign, "sign not stamped");
        assertEquals("4", sign.getProperty("rotation"), "sign rotation not turned CW90");
        assertTrue(sign.hasNbt(), "sign block-entity NBT not re-attached");
    }

    @Test
    void worldEntitiesAreRepositioned() {
        Clipboard blocks = Clipboard.of(4, 1, 2, 0, 0, 0, new Block[]{
                Block.AIR, Block.AIR, Block.AIR, Block.AIR, Block.AIR, Block.AIR, Block.AIR, Block.AIR});
        DecorationManifest manifest = new DecorationManifest();
        manifest.id = "village";
        manifest.dx = 4;
        manifest.dy = 1;
        manifest.dz = 2;
        DecorationBundle bundle = new DecorationBundle();
        bundle.entities.add(new com.mythicmc.sandboxmc.house.EntitySnapshot(
                "minecraft:cow", 1.0, 0.0, 1.0, 0f, 0f, 10f, null, null, null, null, null, null));
        Decoration deco = new Decoration(manifest, blocks, bundle);

        DecorationPlacement placement = new DecorationPlacement(deco, 100, 70, 200, Rotation.NONE, false);
        var entities = DecorationStamp.worldEntities(placement);
        assertEquals(1, entities.size());
        assertEquals(101.0, entities.get(0).x(), 1e-9);
        assertEquals(70.0, entities.get(0).y(), 1e-9);
        assertEquals(201.0, entities.get(0).z(), 1e-9);
    }
}
