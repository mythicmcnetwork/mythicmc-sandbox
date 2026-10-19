package com.mythicmc.sandboxmc.build.tools.impl.shape.walls;

import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work.WallsWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WallsWorkTest {

    private static final BoundingBox BOX = new BoundingBox(5, 4, 5, new Vec(0, 0, 0));

    private static boolean shell(int x, int y, int z, boolean floor, boolean roof) {
        return WallsWork.isShell(BOX, new Vec(x, y, z), floor, roof);
    }

    @Test
    void verticalFacesAreAlwaysShell() {
        assertTrue(shell(0, 2, 2, false, false), "min-x face");
        assertTrue(shell(4, 2, 2, false, false), "max-x face");
        assertTrue(shell(2, 2, 0, false, false), "min-z face");
        assertTrue(shell(2, 2, 4, false, false), "max-z face");
        assertTrue(shell(0, 0, 0, false, false), "corner column");
        assertTrue(shell(0, 3, 0, false, false), "corner column at top");
    }

    @Test
    void interiorIsOpenWithoutFloorOrRoof() {
        assertFalse(shell(2, 0, 2, false, false), "interior at base");
        assertFalse(shell(2, 2, 2, false, false), "interior mid");
        assertFalse(shell(2, 3, 2, false, false), "interior at top");
    }

    @Test
    void floorTogglesOnlyTheBottomPlane() {
        assertTrue(shell(2, 0, 2, true, false), "interior base is floor when floor=on");
        assertFalse(shell(2, 3, 2, true, false), "top is still open when only floor=on");
        assertFalse(shell(2, 2, 2, true, false), "mid interior still open when only floor=on");
    }

    @Test
    void roofTogglesOnlyTheTopPlane() {
        assertTrue(shell(2, 3, 2, false, true), "interior top is roof when roof=on");
        assertFalse(shell(2, 0, 2, false, true), "base is still open when only roof=on");
    }

    @Test
    void floorAndRoofTogetherLeaveMidInteriorOpen() {
        assertTrue(shell(2, 0, 2, true, true), "base filled");
        assertTrue(shell(2, 3, 2, true, true), "top filled");
        assertFalse(shell(2, 1, 2, true, true), "mid interior still hollow");
    }
}
