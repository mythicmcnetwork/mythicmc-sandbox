package com.mythicmc.sandboxmc.region;

import net.minestom.server.coordinate.Pos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RegionResolutionTest {
    @Test void sortingIsReusedAndTracksPriorityRenameAndRemoval(@TempDir Path dir) {
        HouseRegions regions = new HouseRegions(dir);
        Region a = regions.create("a"), b = regions.create("b");
        a.priority = 0; b.priority = 0;
        var first = regions.ordered();
        assertEquals(List.of(a, b), first);
        assertSame(first, regions.ordered());
        b.priority = 10; // public editor mutation, even before save()
        assertEquals(b, regions.ordered().getFirst());
        b.priority = 0;
        assertTrue(regions.rename("a", "z"));
        assertEquals(b, regions.ordered().getFirst());
        regions.remove("b");
        assertEquals(List.of(a), regions.ordered());
    }

    @Test void newRegionsStartOnTopAndMoveRenumbersStrictly(@TempDir Path dir) {
        HouseRegions regions = new HouseRegions(dir);
        Region a = regions.create("a"), b = regions.create("b"), c = regions.create("c");
        assertEquals(List.of(c, b, a), regions.ordered());
        assertFalse(regions.move(c, -1));
        assertFalse(regions.move(a, 1));
        assertTrue(regions.move(a, -1));
        assertEquals(List.of(c, a, b), regions.ordered());
        assertEquals(List.of(2, 1, 0), regions.ordered().stream().map(r -> r.priority).toList());
        assertEquals(List.of(c, a, b), new HouseRegions(dir).ordered().stream()
                .map(r -> regions.get(r.name)).toList());
    }

    @Test void onePassResolvesOverlapsAndSeesEditsImmediately(@TempDir Path dir) {
        HouseRegions regions = new HouseRegions(dir);
        Region low = regions.create("low"), high = regions.create("high");
        var box = new RegionBox(0, 0, 0, 10, 10, 10, RegionShape.CUBOID);
        low.boxes.add(box); high.boxes.add(box); high.priority = 10;
        low.set(RegionProperty.FLIGHT, "on"); low.set(RegionProperty.GAMEMODE, "creative");
        high.set(RegionProperty.COMBAT_STYLE, "legacy");
        var view = RegionServiceImpl.resolve(regions.ordered(), new Pos(5, 5, 5));
        assertEquals(List.of("high", "low"), List.copyOf(view.names()));
        assertEquals("creative", view.value(RegionProperty.GAMEMODE));
        assertEquals("legacy", view.value(RegionProperty.COMBAT_STYLE));
        assertEquals(Boolean.TRUE, view.toggle(RegionProperty.FLIGHT));
        high.set(RegionProperty.FLIGHT, "off");
        assertEquals(Boolean.FALSE, RegionServiceImpl.resolve(regions.ordered(), new Pos(5, 5, 5)).toggle(RegionProperty.FLIGHT));
        high.boxes.clear();
        assertNull(RegionServiceImpl.resolve(regions.ordered(), new Pos(5, 5, 5)).value(RegionProperty.COMBAT_STYLE));
        var outside = RegionServiceImpl.resolve(regions.ordered(), new Pos(20, 5, 5));
        assertTrue(outside.names().isEmpty()); assertNull(outside.toggle(RegionProperty.FLIGHT));
        assertNull(outside.value(RegionProperty.GAMEMODE));
    }

    @Test void switchedOffRegionIsInvisibleAndLiveValuesWin(@TempDir Path dir) {
        HouseRegions regions = new HouseRegions(dir);
        Region arena = regions.create("arena");
        arena.boxes.add(new RegionBox(0, 0, 0, 10, 10, 10, RegionShape.CUBOID));
        arena.set(RegionProperty.PVP, "off");
        Pos inside = new Pos(5, 5, 5);
        assertEquals(Boolean.FALSE, RegionServiceImpl.resolve(regions.ordered(), inside).toggle(RegionProperty.PVP));

        arena.setLive(RegionProperty.PVP, "on");
        assertEquals(Boolean.TRUE, RegionServiceImpl.resolve(regions.ordered(), inside).toggle(RegionProperty.PVP));
        arena.setLive(RegionProperty.PVP, Region.LIVE_DEFAULT);
        assertNull(RegionServiceImpl.resolve(regions.ordered(), inside).toggle(RegionProperty.PVP));
        arena.setLive(RegionProperty.PVP, null);
        assertEquals("off", arena.value(RegionProperty.PVP));

        arena.set(RegionProperty.ACTIVE, "off");
        var view = RegionServiceImpl.resolve(regions.ordered(), inside);
        assertTrue(view.names().isEmpty());
        assertNull(view.toggle(RegionProperty.PVP));
    }
}
