package com.mythicmc.sandboxmc.region;

import net.minestom.server.coordinate.Vec;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RegionOutlineTest {
    private static List<Vec> points(RegionBox box, int budget) {
        List<Vec> out = new ArrayList<>();
        RegionOutline.draw(box, budget, out::add);
        return out;
    }

    @Test void cuboidTracesItsEdgesOnTheBlockBounds() {
        var box = new RegionBox(0, 0, 0, 3, 3, 3, RegionShape.CUBOID);
        List<Vec> pts = points(box, 500);
        assertTrue(pts.contains(new Vec(0, 0, 0)));
        assertTrue(pts.contains(new Vec(4, 4, 4)));
        for (Vec p : pts) {
            int onFace = (p.x() == 0 || p.x() == 4 ? 1 : 0) + (p.y() == 0 || p.y() == 4 ? 1 : 0)
                    + (p.z() == 0 || p.z() == 4 ? 1 : 0);
            assertTrue(onFace >= 2, "edge point " + p);
        }
    }

    @Test void sphereAndCylinderPointsSitOnTheirSurface() {
        var sphere = new RegionBox(0, 0, 0, 9, 9, 9, RegionShape.SPHERE);
        for (Vec p : points(sphere, 800)) {
            double d = p.distance(new Vec(5, 5, 5));
            assertEquals(5, d, 1e-6, "sphere point " + p);
        }
        var cylinder = new RegionBox(0, 0, 0, 9, 3, 9, RegionShape.CYLINDER);
        for (Vec p : points(cylinder, 800)) {
            double r = Math.hypot(p.x() - 5, p.z() - 5);
            assertEquals(5, r, 1e-6, "cylinder point " + p);
            assertTrue(p.y() >= 0 && p.y() <= 4);
        }
    }

    @Test void budgetCapsHugeBoxesAndStepNeverCrowds() {
        var huge = new RegionBox(0, 0, 0, 999, 255, 999, RegionShape.CUBOID);
        assertTrue(points(huge, 600).size() <= 600 + 24);
        var tiny = new RegionBox(0, 0, 0, 0, 0, 0, RegionShape.CUBOID);
        assertTrue(points(tiny, 10_000).size() <= 12 * (int) Math.ceil(1 / RegionOutline.MIN_STEP + 1));
    }
}
