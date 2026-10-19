package com.mythicmc.sandboxmc.worldgen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
import com.mythicmc.sandboxmc.worldgen.gen.BuiltinGenerators;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScatterEngineTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static Decoration decoration(String id, int dx, int dy, int dz, Placement placement) {
        Block[] cells = new Block[dx * dy * dz];
        java.util.Arrays.fill(cells, Block.STONE);
        Clipboard blocks = Clipboard.of(dx, dy, dz, 0, 0, 0, cells);
        DecorationManifest manifest = new DecorationManifest();
        manifest.id = id;
        manifest.dx = dx;
        manifest.dy = dy;
        manifest.dz = dz;
        manifest.placement = placement;
        return new Decoration(manifest, blocks, new DecorationBundle());
    }

    private static GenContext ctx(long seed) {
        return new GenContext(BuiltinGenerators.classic(), seed);
    }

    private static String key(DecorationPlacement p) {
        return p.decoration().manifest.id + "@" + p.x() + "," + p.y() + "," + p.z()
                + ":" + p.rotation() + (p.mirror() ? "m" : "");
    }

    @Test
    void sameSeedSamePlacements() {
        Placement placement = new Placement();
        placement.rotations.addAll(List.of(0, 90, 180, 270));
        DecorationSet set = new DecorationSet(List.of(decoration("rock", 3, 3, 3, placement)));

        ScatterEngine a = new ScatterEngine(777L, set, ctx(777L));
        ScatterEngine b = new ScatterEngine(777L, set, ctx(777L));

        int total = 0;
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                List<String> ka = new ArrayList<>();
                List<String> kb = new ArrayList<>();
                for (DecorationPlacement p : a.placementsForChunk(cx, cz)) {
                    ka.add(key(p));
                    assertTrue(p.x() >= cx * 16 && p.x() <= cx * 16 + 15, "x out of chunk");
                    assertTrue(p.z() >= cz * 16 && p.z() <= cz * 16 + 15, "z out of chunk");
                    total++;
                }
                for (DecorationPlacement p : b.placementsForChunk(cx, cz)) {
                    kb.add(key(p));
                }
                assertEquals(ka, kb, "placements differ for chunk " + cx + "," + cz);
            }
        }
        assertTrue(total > 0, "chance 1.0 produced no placements");
    }

    @Test
    void biomeAffinityIsHonoured() {
        Placement placement = new Placement();
        placement.biomeAffinity.put("plains", 1);
        DecorationSet set = new DecorationSet(List.of(decoration("flower", 1, 1, 1, placement)));
        GenContext ctx = ctx(2024L);
        ScatterEngine engine = new ScatterEngine(2024L, set, ctx);

        int checked = 0;
        for (int cx = -30; cx <= 30; cx++) {
            for (int cz = -30; cz <= 30; cz++) {
                for (DecorationPlacement p : engine.placementsForChunk(cx, cz)) {
                    assertEquals("plains", ctx.biomeAt(p.x(), p.z()).id,
                            "placed outside plains at " + p.x() + "," + p.z());
                    checked++;
                }
            }
        }
        assertTrue(checked > 0, "affinity test never placed the decoration anywhere");
    }

    @Test
    void differentSeedsDiffer() {
        Placement placement = new Placement();
        DecorationSet set = new DecorationSet(List.of(decoration("rock", 2, 2, 2, placement)));
        List<String> one = new ArrayList<>();
        List<String> two = new ArrayList<>();
        for (int cx = 0; cx < 8; cx++) {
            for (int cz = 0; cz < 8; cz++) {
                new ScatterEngine(1L, set, ctx(1L)).placementsForChunk(cx, cz).forEach(p -> one.add(key(p)));
                new ScatterEngine(2L, set, ctx(2L)).placementsForChunk(cx, cz).forEach(p -> two.add(key(p)));
            }
        }
        assertTrue(!one.equals(two), "two seeds produced identical placements");
    }
}
