package com.mythicmc.sandboxmc.house;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class HousePreparationTest {
    @TempDir Path root;
    @Test void activePreparationSurvivesExpiredGraceAndIdleSweepThenRetainsHandoffGrace() throws Exception {
        try { net.minestom.server.MinecraftServer.init(); } catch (IllegalStateException already) { }
        var manager=new HouseManager(root);UUID player=UUID.randomUUID();
        var pin=manager.prepareForJoin(player,3);House house=pin.house();
        try {
            var loaded=HouseManager.class.getDeclaredField("loaded");loaded.setAccessible(true);
            @SuppressWarnings("unchecked") var houses=(Map<String,House>)loaded.get(manager);
            String key=houses.keySet().iterator().next();
            var grace=HouseManager.class.getDeclaredField("preparedUntil");grace.setAccessible(true);
            @SuppressWarnings("unchecked") var deadlines=(Map<String,Long>)grace.get(manager);
            deadlines.put(key,System.nanoTime()-1); // even a preparation slower than the old60s grace stays pinned
            var idle=HouseManager.class.getDeclaredField("emptySince");idle.setAccessible(true);
            @SuppressWarnings("unchecked") var empty=(Map<String,Long>)idle.get(manager);
            empty.put(key,0L);
            var sweep=HouseManager.class.getDeclaredMethod("sweepIdle");sweep.setAccessible(true);sweep.invoke(manager);
            assertSame(house,houses.get(key));
            assertEquals(3,house.slot());assertTrue(house.instance().getPlayers().isEmpty());
            pin.close();pin.close();
            assertTrue(deadlines.get(key)-System.nanoTime()>0);
            sweep.invoke(manager);assertSame(house,houses.get(key));
        } finally { pin.close();net.minestom.server.MinecraftServer.getInstanceManager().unregisterInstance(house.instance()); }
    }
}
