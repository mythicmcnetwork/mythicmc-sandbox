package com.mythicmc.sandboxmc.house.storage;

import com.mythicmc.sandboxmc.bounds.FencedLightingChunk;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.light.InitialSkyLightState;
import net.minestom.server.network.ConnectionState;
import net.minestom.server.network.NetworkBuffer;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.ChunkDataPacket;
import net.minestom.server.network.packet.server.play.data.LightData;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class InitialLightTemplatesTest {
    private static final Pos CENTER = new Pos(8,1,8);
    private static final InitialLightTemplates.FlatTerrain TERRAIN = new InitialLightTemplates.FlatTerrain(32,0);
    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException already) { }
    }
    private static CreativeInstance fresh(int radius) {
        var instance = new CreativeInstance(DimensionType.OVERWORLD,null);
        instance.beginInitialPreparation();
        instance.setChunkSupplier(FencedLightingChunk::new);
        instance.setGenerator(unit -> {
            var start = unit.absoluteStart();
            int minX = Math.max(0,start.blockX()), minZ = Math.max(0,start.blockZ());
            int maxX = Math.min(32,start.blockX()+16), maxZ = Math.min(32,start.blockZ()+16);
            if (minX < maxX && minZ < maxZ)
                unit.modifier().fill(new Vec(minX,0,minZ),new Vec(maxX,1,maxZ),Block.GRASS_BLOCK);
        });
        MinecraftServer.getInstanceManager().registerInstance(instance);
        for (int x=-radius;x<=radius;x++) for (int z=-radius;z<=radius;z++) instance.loadChunk(x,z).join();
        return instance;
    }
    private static List<Chunk> chunks(CreativeInstance instance) {
        return instance.getChunks().stream().sorted(Comparator.comparingInt(Chunk::getChunkX)
                .thenComparingInt(Chunk::getChunkZ)).toList();
    }
    private static byte[] light(Chunk chunk) {
        var packet = (ChunkDataPacket)SendablePacket.extractServerPacket(ConnectionState.PLAY,chunk.getFullDataPacket());
        return NetworkBuffer.makeArray(b -> b.write(LightData.NETWORK_TYPE,packet.lightData()));
    }
    private static void materialize(CreativeInstance world) { for (var chunk:chunks(world)) light(chunk); }
    private static boolean prepare(InitialLightTemplates cache,CreativeInstance world,int radius) {
        return cache.prepare(world,CENTER,radius,TERRAIN,chunks(world),()->materialize(world));
    }
    private static InitialLightTemplates cache() { return new InitialLightTemplates(2,8L<<20,4L<<20); }
    private static void sameLight(CreativeInstance a,CreativeInstance b) {
        for (var chunk:chunks(a)) {
            var other = b.getChunk(chunk.getChunkX(),chunk.getChunkZ());
            assertArrayEquals(light(chunk),light(other),
                    "light differs at chunk "+chunk.getChunkX()+","+chunk.getChunkZ());
            for (int y=chunk.getMinSection();y<chunk.getMaxSection();y++)
                assertEquals(InitialSkyLightState.captureFullyLit(chunk.getSection(y).skyLight()),
                        InitialSkyLightState.captureFullyLit(other.getSection(y).skyLight()),
                        "sky state differs at section "+y);
        }
    }
    @Test void reusedLightMatchesNormalGenerationAndHighRoofCrossChunkEditsAndNewNeighbors() {
        var cache=cache();var baseline=fresh(1);var reused=fresh(1);
        try {
            assertFalse(prepare(cache,baseline,1));assertTrue(prepare(cache,reused,1));sameLight(baseline,reused);
            baseline.completeInitialPreparation();reused.completeInitialPreparation();
            for(var world:List.of(baseline,reused)) {
                for(int x=12;x<20;x++) for(int z=4;z<12;z++) world.setBlock(x,48,z,Block.STONE);
                world.setBlock(15,2,8,Block.GLOWSTONE);world.setBlock(16,0,8,Block.AIR);
            }
            sameLight(baseline,reused);
            baseline.loadChunk(2,0).join();reused.loadChunk(2,0).join();
            sameLight(baseline,reused);
        } finally {baseline.close();reused.close();}
    }
    @Test void editedMixedLoadedAndWrongGeometryViewsNeverReuse() {
        var cache=cache();var baseline=fresh(0);var edited=fresh(0);var loaded=fresh(0);var mismatch=fresh(0);
        try {
            assertFalse(prepare(cache,baseline,0));
            edited.setBlock(8,2,8,Block.STONE);
            assertFalse(prepare(cache,edited,0));
            loaded.unloadChunk(loaded.getChunk(0,0));
            loaded.setChunkLoader(new net.minestom.server.instance.ChunkLoader(){
                @Override public Chunk loadChunk(net.minestom.server.instance.Instance instance,int x,int z) {
                    var chunk = new FencedLightingChunk(instance,x,z);
                    chunk.lockWriteLock();
                    try {
                        // Identical geometry, but saved loaders do not call onGenerate.
                        for(int bx=0;bx<16;bx++)for(int bz=0;bz<16;bz++)
                            chunk.setBlock(bx,0,bz,Block.GRASS_BLOCK,null,null);
                    } finally {chunk.unlockWriteLock();}
                    return chunk;
                }
                @Override public void saveChunk(Chunk chunk) { }
            });
            loaded.loadChunk(0,0).join();assertFalse(prepare(cache,loaded,0));
            // Bypass setBlock provenance deliberately; independent geometry validation must reject it.
            mismatch.getChunk(0,0).getSection(0).blockPalette().set(8,2,8,Block.STONE.stateId());
            assertFalse(prepare(cache,mismatch,0));
        } finally {baseline.close();edited.close();loaded.close();mismatch.close();}
    }
    @Test void evenOneRestoredChunkOrAnExtraNeighborDisqualifiesWholeView() {
        var cache=cache();var donor=fresh(1);var mixed=fresh(1);var extra=fresh(1);
        try {
            assertFalse(prepare(cache,donor,1));
            var old=mixed.getChunk(-1,-1);mixed.unloadChunk(old);
            mixed.setChunkLoader(new net.minestom.server.instance.ChunkLoader(){
                @Override public Chunk loadChunk(net.minestom.server.instance.Instance instance,int x,int z) {
                    return new FencedLightingChunk(instance,x,z); // This outside-plot corner is correctly all air.
                }
                @Override public void saveChunk(Chunk chunk) { }
            });
            mixed.loadChunk(-1,-1).join();assertFalse(prepare(cache,mixed,1));
            extra.loadChunk(2,0).join();
            var initial=chunks(extra).stream().filter(c->c.getChunkX()<=1).toList();
            assertFalse(cache.prepare(extra,CENTER,1,TERRAIN,initial,()->materialize(extra)),
                    "a differently loaded halo changes boundary lighting and cannot use this template");
        } finally {donor.close();mixed.close();extra.close();}
    }
    @Test void cacheCopiesDoNotAliasRecipientsAndByteBudgetDeclinesOversizedTemplates() {
        var cache=cache();var original=fresh(0);var changed=fresh(0);var later=fresh(0);
        try {
            assertFalse(prepare(cache,original,0));byte[] expected=light(original.getChunk(0,0));
            assertTrue(prepare(cache,changed,0));
            // A mixed ground section avoids Minestom's interned all-lit/all-dark constants.
            var array=changed.getChunk(0,0).getSection(0).skyLight().array();
            assertEquals(2048,array.length);
            assertNotEquals(array[0],array[array.length-1]);
            array[0]=42;
            changed.setBlock(1,2,1,Block.GLOWSTONE);materialize(changed);
            assertTrue(prepare(cache,later,0));assertArrayEquals(expected,light(later.getChunk(0,0)));
            var tiny=new InitialLightTemplates(1,1,1);
            assertFalse(prepare(tiny,original,0));assertFalse(prepare(tiny,later,0));
        } finally {original.close();changed.close();later.close();}
    }
    @Test void cachedSkyStateRemainsIndependentOfDonorAndRecipientMutations() {
        var cache=cache();var donor=fresh(0);var recipient=fresh(0);var later=fresh(0);
        try {
            assertFalse(prepare(cache,donor,0));
            var source=donor.getChunk(0,0);
            var expected=new ArrayList<Boolean>();
            for (var section:source.getSections())
                expected.add(InitialSkyLightState.captureFullyLit(section.skyLight()));
            assertTrue(expected.contains(true), "fixture must include fully lit sections");
            assertTrue(expected.contains(false), "fixture must include occluded sections");
            byte[] expectedPacket=light(source);
            assertTrue(prepare(cache,recipient,0));
            // Changing either live instance after capture must not mutate the reusable state.
            for (var world:List.of(donor,recipient)) {
                var chunk=world.getChunk(0,0);
                chunk.lockWriteLock();
                try {
                    for (int i=0;i<chunk.getSections().size();i++) {
                        var sky=chunk.getSections().get(i).skyLight();
                        InitialSkyLightState.restore(sky,sky.array(),!expected.get(i));
                    }
                } finally {chunk.unlockWriteLock();}
            }
            assertTrue(prepare(cache,later,0));
            assertArrayEquals(expectedPacket,light(later.getChunk(0,0)));
            var actual=later.getChunk(0,0).getSections().stream()
                    .map(section->InitialSkyLightState.captureFullyLit(section.skyLight())).toList();
            assertEquals(expected,actual);
        } finally {donor.close();recipient.close();later.close();}
    }
    @Test void concurrentFirstViewsShareOneComputationAndFailuresDoNotPoisonFutureLoads() throws Exception {
        var cache=cache();var one=fresh(0);var two=fresh(0);var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        var computations=new AtomicInteger();
        try(var workers=Executors.newFixedThreadPool(2)) {
            var first=workers.submit(()->cache.prepare(one,CENTER,0,TERRAIN,chunks(one),()->{
                computations.incrementAndGet();entered.countDown();
                try {if(!release.await(3,TimeUnit.SECONDS))throw new IllegalStateException("timed out");}
                catch(InterruptedException e){throw new RuntimeException(e);} materialize(one);
            }));
            assertTrue(entered.await(2,TimeUnit.SECONDS));
            var second=workers.submit(()->cache.prepare(two,CENTER,0,TERRAIN,chunks(two),()->{
                if(two.getChunk(0,0).getSection(0).skyLight().requiresUpdate())computations.incrementAndGet();
                materialize(two);
            }));
            release.countDown();assertFalse(first.get(3,TimeUnit.SECONDS));assertTrue(second.get(3,TimeUnit.SECONDS));
            assertEquals(1,computations.get());
            var failed=cache();
            assertThrows(IllegalStateException.class,()->failed.prepare(one,CENTER,0,TERRAIN,chunks(one),()->{throw new IllegalStateException("lighting failure");}));
            assertFalse(prepare(failed,two,0));
        } finally {release.countDown();one.close();two.close();}
    }
}
