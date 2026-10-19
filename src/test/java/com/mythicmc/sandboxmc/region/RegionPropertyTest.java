package com.mythicmc.sandboxmc.region;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RegionPropertyTest {

    @Test void oldFlagsAndFieldsLoadAsProperties(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("regions.json"), """
                {"spawn":{"name":"Spawn","boxes":[],"priority":3,
                  "flags":{"PVP":"DENY","FLY":"ALLOW","VISITOR_MINING":"ALLOW","DROWNING":"UNSET"},
                  "gamemode":"ADVENTURE","pvpStyle":"legacy","enterMessage":"&aWelcome","behaviours":[]}}
                """);
        Region spawn = new HouseRegions(dir).get("spawn");
        assertEquals("off", spawn.saved(RegionProperty.PVP));
        assertEquals("on", spawn.saved(RegionProperty.FLIGHT));
        assertEquals("on", spawn.saved(RegionProperty.VISITOR_MINING));
        assertNull(spawn.saved(RegionProperty.DROWNING));
        assertEquals("adventure", spawn.saved(RegionProperty.GAMEMODE));
        assertEquals("legacy", spawn.saved(RegionProperty.COMBAT_STYLE));
        assertEquals("&aWelcome", spawn.saved(RegionProperty.ENTER_MESSAGE));
        assertEquals(3, spawn.priority);
    }

    @Test void savedFileUsesOnlyTheNewFormAndRoundTrips(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("regions.json"),
                "{\"a\":{\"name\":\"a\",\"flags\":{\"PVP\":\"DENY\"},\"gamemode\":\"SURVIVAL\"}}");
        HouseRegions regions = new HouseRegions(dir);
        regions.get("a").setLive(RegionProperty.WALK_SPEED, "2");
        assertTrue(regions.save());
        String json = Files.readString(dir.resolve("regions.json"));
        assertFalse(json.contains("flags"), json);
        assertFalse(json.contains("\"gamemode\":\"SURVIVAL\""), json);
        assertFalse(json.contains("walk_speed"), json);
        Region reloaded = new HouseRegions(dir).get("a");
        assertEquals("off", reloaded.saved(RegionProperty.PVP));
        assertEquals("survival", reloaded.saved(RegionProperty.GAMEMODE));
        assertNull(reloaded.liveValue(RegionProperty.WALK_SPEED));
    }

    @Test void valuesNormaliseOrFailNamingTheProperty() {
        assertEquals("on", RegionProperty.PVP.normalize("Allow"));
        assertEquals("off", RegionProperty.PVP.normalize(" false "));
        assertEquals("members", RegionProperty.ENTRY.normalize("MEMBERS"));
        assertEquals("1.5", RegionProperty.WALK_SPEED.normalize("x1.50"));
        assertEquals("2", RegionProperty.GRAVITY.normalize("2.0"));
        IllegalArgumentException range = assertThrows(IllegalArgumentException.class,
                () -> RegionProperty.WALK_SPEED.normalize("9"));
        assertTrue(range.getMessage().contains("walk_speed"), range.getMessage());
        assertThrows(IllegalArgumentException.class, () -> RegionProperty.GAMEMODE.normalize("hardcore"));
        assertThrows(IllegalArgumentException.class, () -> RegionProperty.PVP.normalize("maybe"));
        assertThrows(IllegalArgumentException.class, () -> RegionProperty.ENTER_MESSAGE.normalize("  "));
    }

    @Test void everyPropertyHasAUniqueIdAndResolvesByIt() {
        for (RegionProperty property : RegionProperty.values()) {
            assertSame(property, RegionProperty.byId(property.id()));
        }
        assertEquals(RegionProperty.values().length, RegionProperty.ids().stream().distinct().count());
    }
}
