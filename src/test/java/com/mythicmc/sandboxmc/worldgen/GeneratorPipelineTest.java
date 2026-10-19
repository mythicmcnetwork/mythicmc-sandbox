package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldedit.Clipboard;
import com.mythicmc.sandboxmc.worldgen.gen.BuiltinGenerators;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorPipelineTest {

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
    void stampsDecorationsThenEditsWin(@TempDir Path dir) {
        Placement placement = new Placement();
        Block[] one = {Block.STONE};
        Clipboard clip = Clipboard.of(1, 1, 1, 0, 0, 0, one);
        DecorationManifest dm = new DecorationManifest();
        dm.id = "pillar";
        dm.dx = 1;
        dm.dy = 1;
        dm.dz = 1;
        dm.placement = placement;
        Decoration deco = new Decoration(dm, clip, new DecorationBundle());
        DecorationSet set = new DecorationSet(List.of(deco));

        long seed = 555L;
        GenContext ctx = new GenContext(BuiltinGenerators.classic(), seed);
        ScatterEngine scatter = new ScatterEngine(seed, set, ctx);

        DecorationPlacement found = null;
        int foundCx = 0, foundCz = 0;
        outer:
        for (int cx = 0; cx < 8; cx++) {
            for (int cz = 0; cz < 8; cz++) {
                List<DecorationPlacement> here = scatter.placementsForChunk(cx, cz);
                if (!here.isEmpty()) {
                    found = here.get(0);
                    foundCx = cx;
                    foundCz = cz;
                    break outer;
                }
            }
        }
        assertNotNull(found, "no placement found to test");

        WorldDiffStore noDiff = new WorldDiffStore(dir.resolve("empty.json"));
        SandboxWorldGenerator plain = new SandboxWorldGenerator(ctx, scatter, noDiff);
        RecordingSetter a = new RecordingSetter();
        plain.decorateInto(a, foundCx, foundCz);
        assertEquals(Block.STONE.state(), a.at(found.x(), found.y(), found.z()).state(),
                "decoration block not stamped");

        WorldDiffStore diffs = new WorldDiffStore(dir.resolve("edited.json"));
        diffs.record(found.x(), found.y(), found.z(), Block.GLASS, UUID.randomUUID());
        SandboxWorldGenerator edited = new SandboxWorldGenerator(ctx, scatter, diffs);
        RecordingSetter b = new RecordingSetter();
        edited.decorateInto(b, foundCx, foundCz);
        assertEquals(Block.GLASS.state(), b.at(found.x(), found.y(), found.z()).state(),
                "player edit did not override the decoration");
        assertTrue(diffs.size() >= 1);
    }
}
