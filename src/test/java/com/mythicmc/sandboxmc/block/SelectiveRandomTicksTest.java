package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.bounds.FencedLightingChunk;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceTickEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.world.DimensionType;
import org.everbuild.blocksandstuff.blocks.randomticking.RandomTickHandler;
import org.everbuild.blocksandstuff.common.InstanceOptionsProvider;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SelectiveRandomTicksTest {
    private final List<BoundedInstanceContainer> instances = new ArrayList<>();
    private int oldSpeed;
    private final AtomicInteger draws = new AtomicInteger();
    private final EventNode<InstanceEvent> node = SelectiveRandomTicks.node(() -> {
        draws.incrementAndGet();
        return 2 | (3 << 4) | (4 << 8);
    });

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }
    @BeforeEach void rememberSpeed() {
        var world = world(true, 1);
        oldSpeed = InstanceOptionsProvider.getForInstance(world).getRandomTickSpeed();
        InstanceOptionsProvider.getForInstance(world).setRandomTickSpeed(3);
    }
    @AfterEach void cleanup() {
        InstanceOptionsProvider.getForInstance(instances.getFirst()).setRandomTickSpeed(oldSpeed);
        instances.forEach(world -> MinecraftServer.getInstanceManager().unregisterInstance(world));
    }
    private BoundedInstanceContainer world(boolean fenced, int maxX) {
        var instance = new BoundedInstanceContainer(DimensionType.OVERWORLD, null);
        instance.setChunkSupplier(fenced ? FencedLightingChunk::new : DynamicChunk::new);
        MinecraftServer.getInstanceManager().registerInstance(instance);
        instances.add(instance);
        for (int x = -1; x <= maxX; x++) for (int z = -1; z <= 1; z++) instance.loadChunk(x, z).join();
        return instance;
    }
    private BoundedInstanceContainer world() { return instances.getFirst(); }
    private void tick(BoundedInstanceContainer instance) { node.call(new InstanceTickEvent(instance, 0, 50)); }
    private abstract static class Handler implements BlockHandler, RandomTickHandler {
        @Override public Key getKey() { return Key.key("test:random-tick"); }
    }

    @Test void emptyAndPlainPaletteChunksDoNotSampleButCachedAirHandlersDo() {
        var world = world();
        world.setBlock(2, 3, 4, Block.STONE);
        tick(world);
        assertEquals(0, draws.get());
        var calls = new AtomicInteger();
        world.setBlock(2, 3, 4, Block.AIR.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { calls.incrementAndGet(); return null; }
        }));
        assertEquals(0, world.getChunk(0, 0).getSection(0).blockPalette().count());
        tick(world);
        assertEquals(3, calls.get(), "AIR handlers receive the same section sampling rate");
        assertEquals(3 * world.getChunk(0, 0).getSections().size(), draws.get());
    }

    @Test void handlerReplacementRemovalAndLoadedEditsAreImmediatelyVisible() {
        var world = world();
        var first = new AtomicInteger(); var second = new AtomicInteger();
        Handler replacement = new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { second.incrementAndGet(); return Block.AIR; }
        };
        world.setBlock(2, 3, 4, Block.WHEAT.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) {
                assertEquals(world, tick.getInstance());
                assertEquals(2, tick.getBlockPosition().blockX());
                assertEquals(3, tick.getBlockPosition().blockY());
                assertEquals(4, tick.getBlockPosition().blockZ());
                first.incrementAndGet(); return Block.STONE.withHandler(replacement);
            }
        }));
        tick(world);
        assertEquals(1, first.get()); assertEquals(1, second.get());
        assertEquals(Block.AIR, world.getBlock(2, 3, 4));
        draws.set(0); tick(world); assertEquals(0, draws.get());
        world.setBlock(2, 3, 4, Block.STONE.withHandler(replacement));
        tick(world); assertEquals(2, second.get());
    }

    @Test void frozenWorldAndMissingNeighborNeverInvokeHandlersAndReloadRestoresEligibility() {
        var world = world(); var calls = new AtomicInteger();
        world.setBlock(2, 3, 4, Block.STONE.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { calls.incrementAndGet(); return null; }
        }));
        world.setBlockUpdatesEnabled(false);
        world.unloadChunk(world.getChunk(1, 1));
        tick(world); assertEquals(0, calls.get()); assertEquals(0, draws.get());
        world.setBlockUpdatesEnabled(true);
        tick(world); assertEquals(0, calls.get()); assertEquals(0, draws.get());
        world.loadChunk(1, 1).join();
        tick(world); assertEquals(3, calls.get());
    }

    @Test void reentrantHandlerCanPopulateLaterEmptyChunkInSamePass() {
        var world = world(true, 2);
        InstanceOptionsProvider.getForInstance(world).setRandomTickSpeed(1);
        List<Chunk> inner = world.getChunks().stream().filter(c -> c.getChunkZ() == 0
                && (c.getChunkX() == 0 || c.getChunkX() == 1)).toList();
        Chunk first = inner.get(0), later = inner.get(1);
        var laterCalls = new AtomicInteger();
        Handler laterHandler = new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { laterCalls.incrementAndGet(); return null; }
        };
        world.setBlock(first.getChunkX() * 16 + 2, 3, 4, Block.STONE.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) {
                world.setBlock(later.getChunkX() * 16 + 2, 3, 4, Block.AIR.withHandler(laterHandler));
                world.setBlock(tick.getBlockPosition(), Block.AIR);
                return null;
            }
        }));
        tick(world);
        assertEquals(1, laterCalls.get(), "empty eligibility must be checked when a chunk is reached");
    }

    @Test void resetClearsCachedEligibilityAndPlainChunksRetainFallbackSampling() {
        var world = world();
        world.setBlock(2, 3, 4, Block.STONE.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { return null; }
        }));
        Chunk chunk = world.getChunk(0, 0);
        chunk.lockWriteLock(); try { chunk.reset(); } finally { chunk.unlockWriteLock(); }
        tick(world); assertEquals(0, draws.get());
        var ordinary = world(false, 1);
        tick(ordinary);
        assertEquals(3 * ordinary.getChunk(0, 0).getSections().size(), draws.get());
    }

    @Test void zeroAndNegativeTickSpeedNeverSampleOrInvoke() {
        var world = world();
        world.setBlock(2, 3, 4, Block.STONE.withHandler(new Handler() {
            @Override public Block onRandomTick(RandomTick tick) { fail("disabled speed invoked handler"); return null; }
        }));
        for (int speed : new int[]{0, -1}) {
            InstanceOptionsProvider.getForInstance(world).setRandomTickSpeed(speed);
            tick(world);
        }
        assertEquals(0, draws.get());
    }
}
