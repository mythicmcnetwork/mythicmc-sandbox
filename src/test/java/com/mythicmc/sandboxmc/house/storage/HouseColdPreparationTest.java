package com.mythicmc.sandboxmc.house.storage;

import com.mythicmc.sandboxmc.bounds.FencedLightingChunk;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.ConnectionState;
import net.minestom.server.network.NetworkBuffer;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.ChunkDataPacket;
import net.minestom.server.network.packet.server.play.data.LightData;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class HouseColdPreparationTest {
    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException already) { }
    }
    private static CreativeInstance world(boolean prepare) {
        var instance = new CreativeInstance(DimensionType.OVERWORLD, null);
        if (prepare) instance.beginInitialPreparation();
        instance.setChunkSupplier(prepare ? FencedLightingChunk::new : LightingChunk::new);
        instance.setGenerator(unit -> {
            var start = unit.absoluteStart();
            unit.modifier().fill(new Vec(start.x(), 0, start.z()),
                    new Vec(start.x() + 16, 1, start.z() + 16), Block.STONE);
        });
        MinecraftServer.getInstanceManager().registerInstance(instance);
        return instance;
    }
    private static byte[] light(Chunk chunk) {
        var packet = (ChunkDataPacket) SendablePacket.extractServerPacket(ConnectionState.PLAY, chunk.getFullDataPacket());
        return NetworkBuffer.makeArray(buffer -> buffer.write(LightData.NETWORK_TYPE, packet.lightData()));
    }
    @Test void completeViewLightingMatchesOrdinaryWorldAndEditsStillRecompute() {
        var prepared = world(true); var ordinary = world(false);
        try {
            HouseChunkStreaming.prepareCold(prepared, new Pos(8, 1, 8), 1);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) ordinary.loadChunk(x,z).join();
            assertEquals(9, prepared.getChunks().size());
            for (Chunk chunk : prepared.getChunks()) {
                assertArrayEquals(light(ordinary.getChunk(chunk.getChunkX(), chunk.getChunkZ())), light(chunk));
                for (var section : chunk.getSections()) {
                    assertFalse(section.blockLight().requiresUpdate());
                    assertFalse(section.skyLight().requiresUpdate());
                }
            }
            byte[] before = light(prepared.getChunk(0,0));
            prepared.completeInitialPreparation();
            prepared.setBlock(8,1,8,Block.GLOWSTONE);
            ordinary.setBlock(8,1,8,Block.GLOWSTONE);
            byte[] after = light(prepared.getChunk(0,0));
            assertFalse(Arrays.equals(before, after), "admitted worlds retain real block lighting updates");
            assertArrayEquals(light(ordinary.getChunk(0,0)), after);
            assertThrows(IllegalStateException.class, prepared::beginInitialPreparation,
                    "a live world cannot reenter initial preparation");
        } finally { prepared.close(); ordinary.close(); }
    }
    @Test void initialWorldDoesNotRunTickTasksAndLostAuthorityCannotCompletePreparation() {
        var instance = world(true);
        try {
            var ticks = new AtomicInteger();
            instance.scheduler().scheduleNextTick(ticks::incrementAndGet);
            instance.tick(1);
            assertEquals(0, ticks.get());
            instance.setWriteAuthority(() -> false);
            assertThrows(RuntimeException.class, () -> HouseChunkStreaming.prepareCold(instance,new Pos(8,1,8),1));
            assertTrue(instance.isInitiallyPreparing());
            assertTrue(instance.getChunks().isEmpty());
            instance.setWriteAuthority(() -> true);
            HouseChunkStreaming.prepareCold(instance,new Pos(8,1,8),0);
            var blockTicks = new AtomicInteger();
            instance.setBlock(8,1,8,Block.STONE.withHandler(new net.minestom.server.instance.block.BlockHandler() {
                @Override public net.kyori.adventure.key.Key getKey() { return net.kyori.adventure.key.Key.key("test:initial-tick"); }
                @Override public boolean isTickable() { return true; }
                @Override public void tick(Tick tick) { blockTicks.incrementAndGet(); }
            }));
            instance.getChunk(0,0).tick(1);
            assertEquals(0,blockTicks.get(), "dispatcher chunk ticks must also remain frozen");
            instance.completeInitialPreparation();
            instance.tick(2);
            instance.getChunk(0,0).tick(2);
            assertEquals(1,ticks.get());
            assertEquals(1,blockTicks.get());
            assertThrows(IllegalStateException.class, () -> HouseChunkStreaming.prepareCold(instance,new Pos(8,1,8),0));
        } finally { instance.close(); }
    }
    @Test void interruptedAdmissionDoesNotLeakTheSinglePermit() throws Exception {
        var waiting = new java.util.concurrent.CountDownLatch(1);
        var cancelled = new java.util.concurrent.CompletableFuture<Boolean>();
        try (var occupied = HouseChunkStreaming.acquireCold(() -> true)) {
            Thread thread = Thread.startVirtualThread(() -> {
                try (var admission = HouseChunkStreaming.acquireCold(() -> {
                    waiting.countDown(); return true;
                })) {
                    cancelled.complete(false);
                } catch (java.util.concurrent.CancellationException expected) {
                    cancelled.complete(Thread.currentThread().isInterrupted());
                } catch (Throwable failure) { cancelled.completeExceptionally(failure); }
            });
            assertTrue(waiting.await(2, java.util.concurrent.TimeUnit.SECONDS));
            thread.interrupt();
            assertTrue(cancelled.get(2, java.util.concurrent.TimeUnit.SECONDS));
            thread.join(2000);
            assertFalse(thread.isAlive());
        }
        try (var admission = HouseChunkStreaming.acquireCold(() -> true)) { admission.requireHeld(); }
    }

}
