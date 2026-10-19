package com.mythicmc.sandboxmc.build.storage.datainworld;

import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointColor;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import net.minestom.server.coordinate.Pos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreativeWorldStorageTest {

    @Test
    void waypointsAndWorldSpawnSurviveReload(@TempDir Path dir) {
        UUID waypointId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        WaypointStorage waypoint = new WaypointStorage(
                waypointId, new Pos(12.5, 64, -3.5, 90, 15), ownerId, "Builder")
                .withName("Spawn Plaza")
                .withColor(WaypointColor.BLUE)
                .withWorldSpawn(true);

        CreativeWorldStorage first = new CreativeWorldStorage(dir);
        first.getWaypoints().add(waypoint);
        first.save();

        assertTrue(Files.isRegularFile(dir.resolve("build-waypoints.json")));
        CreativeWorldStorage loaded = new CreativeWorldStorage(dir);
        WaypointStorage restored = loaded.getWaypoints().getByUuid(waypointId);

        assertNotNull(restored);
        assertEquals("Spawn Plaza", restored.getName());
        assertEquals(new Pos(12.5, 64, -3.5, 90, 15), restored.getPosition());
        assertEquals(ownerId, restored.getOwnerId());
        assertEquals(WaypointColor.BLUE, restored.getColor());
        assertEquals(restored, loaded.getWaypoints().getWorldSpawn());
    }
}
