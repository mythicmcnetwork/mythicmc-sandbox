package com.mythicmc.sandboxmc.build.tools.impl.shape;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.jobs.JobOwner;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.work.DiamondGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.work.DiamondWork;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work.DiscGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work.DiscWork;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.work.DomeGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.work.DomeWork;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work.HelixGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work.HelixWork;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work.TorusGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work.TorusWork;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shape works driven through the real job queue on a CreativeInstance. All use centered=false so the maths is clean integers. */
class ShapeToolsWorkTest {

    private static final CreativePattern STONE = new SingleBlockPattern(Block.STONE);

    private static final Vec UP = new Vec(0, 1, 0);

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static MaskLookup emptyMask() {
        return new MaskLookup(List.of(), MaskWorkCache.empty());
    }

    private static CreativeInstance freshInstance() throws Exception {
        CreativeInstance instance = new CreativeInstance(DimensionType.OVERWORLD, null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        return instance;
    }

    private static void run(CreativeInstance instance, BlocksWork work) throws Exception {
        BlocksJobQueue queue = new BlocksJobQueue(instance, 8);
        BlocksJob job = queue.trySubmit("shape", CreativeToolType.UNKNOWN,
                new JobOwner(UUID.randomUUID(), "builder"), work);
        assertNotNull(job, "job should submit");
        for (int i = 0; i < 40 && !job.future().isDone(); i++) {
            queue.tick();
        }
        assertTrue(job.future().isDone(), "job should finish after ticks");
        job.future().get(5, TimeUnit.SECONDS);
    }

    @Test
    void discFillsACircleOnOneLayer() throws Exception {
        CreativeInstance instance = freshInstance();
        run(instance, new DiscWork(instance, new DiscGenSettings(new BlockVec(8, 8, 8), 3, STONE, false, emptyMask())));

        assertEquals(Block.STONE, instance.getBlock(8, 8, 8), "centre");
        assertEquals(Block.STONE, instance.getBlock(11, 8, 8), "edge at radius");
        assertNotEquals(Block.STONE, instance.getBlock(12, 8, 8), "outside radius");
        assertNotEquals(Block.STONE, instance.getBlock(8, 9, 8), "disc is one layer only");
    }

    @Test
    void discRingLeavesTheCentreOpen() throws Exception {
        CreativeInstance instance = freshInstance();
        run(instance, new DiscWork(instance, new DiscGenSettings(new BlockVec(8, 8, 8), 3, STONE, true, emptyMask())));

        assertNotEquals(Block.STONE, instance.getBlock(8, 8, 8), "ring centre is open");
        assertEquals(Block.STONE, instance.getBlock(11, 8, 8), "ring edge fills");
    }

    @Test
    void domeIsUpperHemisphereSittingOnTheTarget() throws Exception {
        CreativeInstance instance = freshInstance();
        run(instance, new DomeWork(instance, new DomeGenSettings(new BlockVec(8, 8, 8), 3, STONE, false, false, emptyMask())));

        assertEquals(Block.STONE, instance.getBlock(8, 8, 8), "base centre");
        assertEquals(Block.STONE, instance.getBlock(8, 10, 8), "inside the dome above base");
        assertNotEquals(Block.STONE, instance.getBlock(8, 12, 8), "above the dome");
        assertNotEquals(Block.STONE, instance.getBlock(8, 7, 8), "below the base is untouched");
    }

    @Test
    void diamondFillsAnOctahedron() throws Exception {
        CreativeInstance instance = freshInstance();
        run(instance, new DiamondWork(instance, new DiamondGenSettings(new BlockVec(8, 8, 8), 3, STONE, false, false, emptyMask())));

        assertEquals(Block.STONE, instance.getBlock(8, 8, 8), "centre");
        assertEquals(Block.STONE, instance.getBlock(9, 8, 8), "inside at manhattan 1");
        assertEquals(Block.STONE, instance.getBlock(8, 9, 8), "inside at manhattan 1");
        assertNotEquals(Block.STONE, instance.getBlock(10, 10, 8), "corner outside the octahedron");
        assertNotEquals(Block.STONE, instance.getBlock(8, 8, 12), "manhattan 4 is outside");
    }

    @Test
    void torusFillsARingWithAHole() throws Exception {
        CreativeInstance instance = freshInstance();
        // Spine ring sits 5 blocks out in the plane; outer extent 7 around x/z 8 stays inside the single loaded chunk (1..15).
        run(instance, new TorusWork(instance, new TorusGenSettings(new BlockVec(8, 8, 8), 5, 2, STONE, false, emptyMask())));

        assertEquals(Block.STONE, instance.getBlock(13, 8, 8), "on the spine ring (+x)");
        assertEquals(Block.STONE, instance.getBlock(8, 8, 13), "on the spine ring (+z)");
        assertNotEquals(Block.STONE, instance.getBlock(8, 8, 8), "the donut hole in the middle");
        assertNotEquals(Block.STONE, instance.getBlock(10, 8, 8), "inside the hole, short of the tube");
    }

    @Test
    void helixWindsUpwardAroundAnEmptyCore() throws Exception {
        CreativeInstance instance = freshInstance();
        // Radius 4, one turn per 8 blocks, 1 thick: the strand starts at +x on the base and climbs 2 blocks per quarter turn.
        run(instance, new HelixWork(instance, new HelixGenSettings(new BlockVec(8, 8, 8), 4, 8, 16, 1, UP, STONE, emptyMask())));

        assertEquals(Block.STONE, instance.getBlock(12, 8, 8), "start of the strand (+x, base)");
        assertEquals(Block.STONE, instance.getBlock(8, 10, 12), "quarter turn (+z, 2 up)");
        assertEquals(Block.STONE, instance.getBlock(4, 12, 8), "half turn (-x, 4 up)");
        assertEquals(Block.STONE, instance.getBlock(12, 16, 8), "second turn back at +x, 8 up");
        assertNotEquals(Block.STONE, instance.getBlock(8, 8, 12), "+z at the base is a quarter turn short");
        assertNotEquals(Block.STONE, instance.getBlock(8, 12, 8), "the core stays empty");
        assertNotEquals(Block.STONE, instance.getBlock(12, 7, 8), "nothing below the base");
    }

    @Test
    void helixTiltedOnItsSideIsTheUprightHelixTurned() throws Exception {
        // A 90 degree tilt maps the block grid onto itself, so lying along +x must fill exactly as many blocks as standing up.
        CreativeInstance upright = freshInstance();
        run(upright, new HelixWork(upright, new HelixGenSettings(new BlockVec(8, 2, 8), 3, 6, 12, 1, UP, STONE, emptyMask())));
        CreativeInstance sideways = freshInstance();
        run(sideways, new HelixWork(sideways, new HelixGenSettings(new BlockVec(2, 8, 8), 3, 6, 12, 1, new Vec(1, 0, 0), STONE, emptyMask())));

        assertEquals(countStone(upright), countStone(sideways));
        assertNotEquals(Block.STONE, sideways.getBlock(8, 8, 8), "the core along the axis stays empty");
        assertNotEquals(Block.STONE, sideways.getBlock(1, 11, 8), "nothing behind the base");
        assertNotEquals(Block.STONE, sideways.getBlock(14, 11, 8), "nothing past the far end");
    }

    private static int countStone(CreativeInstance instance) {
        int count = 0;
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 32; y++) {
                for (int z = 0; z < 16; z++) {
                    if (instance.getBlock(x, y, z) == Block.STONE) count++;
                }
            }
        }
        return count;
    }
}
