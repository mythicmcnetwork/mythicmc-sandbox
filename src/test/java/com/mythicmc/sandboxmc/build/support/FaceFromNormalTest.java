package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.build.support.physics.BoundingBoxFace;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regression for {@code computeFaceFromNormal}, which scored corners by direction from the WORLD origin and seeded
 * the max with {@code Double.MIN_VALUE} (the smallest POSITIVE double), so it only worked in the positive octant.
 * Plots start at y = -64 and sit on x = 0, z = 0. A wrong face is silent data loss in Move's cut.
 */
class FaceFromNormalTest {

    private static final Vec PLUS_X = new Vec(1, 0, 0);
    private static final Vec MINUS_X = new Vec(-1, 0, 0);
    private static final Vec PLUS_Y = new Vec(0, 1, 0);
    private static final Vec MINUS_Y = new Vec(0, -1, 0);

    private static void assertFaceOnX(BoundingBox bb, Vec normal, double expectedPlane) {
        BoundingBoxFace face = BoundingBoxUtils.computeFaceFromNormal(bb, normal);
        assertEquals(expectedPlane, face.min().x(), 1e-9, "face min on the wrong X plane");
        assertEquals(expectedPlane, face.max().x(), 1e-9, "face max on the wrong X plane");
        assertEquals(bb.minZ(), face.min().z(), 1e-9, "face should span the box on Z");
        assertEquals(bb.maxZ(), face.max().z(), 1e-9, "face should span the box on Z");
    }

    private static void assertFaceOnY(BoundingBox bb, Vec normal, double expectedPlane) {
        BoundingBoxFace face = BoundingBoxUtils.computeFaceFromNormal(bb, normal);
        assertEquals(expectedPlane, face.min().y(), 1e-9, "face min on the wrong Y plane");
        assertEquals(expectedPlane, face.max().y(), 1e-9, "face max on the wrong Y plane");
    }

    @Test
    void picksOppositeFacesForOppositeNormals() {
        BoundingBox bb = new BoundingBox(10, 4, 4, new Vec(100, 64, 100));
        assertFaceOnX(bb, PLUS_X, 110);
        assertFaceOnX(bb, MINUS_X, 100);
    }

    @Test
    void aBoxTouchingTheOriginStillKnowsItsTwoFacesApart() {
        // The old scoring normalized each corner and (0,0,0) normalizes to zero, so +X and -X returned the same face.
        BoundingBox bb = new BoundingBox(10, 4, 4, new Vec(0, 0, 0));
        assertFaceOnX(bb, PLUS_X, 10);
        assertFaceOnX(bb, MINUS_X, 0);
    }

    @Test
    void negativeCoordinatesSurviveTheMaximum() {
        // Double.MIN_VALUE is 4.9E-324, so every negative coordinate lost to the seed.
        BoundingBox bb = new BoundingBox(10, 4, 4, new Vec(-2000, 64, 3000));
        assertFaceOnX(bb, PLUS_X, -1990);
        assertFaceOnX(bb, MINUS_X, -2000);
    }

    @Test
    void theLowerHalfOfASandboxPlotWorks() {
        BoundingBox bb = new BoundingBox(8, 16, 8, new Vec(4, -64, 4));
        assertFaceOnY(bb, PLUS_Y, -48);
        assertFaceOnY(bb, MINUS_Y, -64);
    }

    @Test
    void theFaceIsFlatButKeepsTheBoxsOtherTwoDimensions() {
        BoundingBox bb = new BoundingBox(10, 4, 6, new Vec(-5, -10, -20));
        BoundingBoxFace face = BoundingBoxUtils.computeFaceFromNormal(bb, PLUS_X);
        assertEquals(0.0, face.max().x() - face.min().x(), 1e-9, "a face has no thickness");
        assertEquals(4.0, face.max().y() - face.min().y(), 1e-9);
        assertEquals(6.0, face.max().z() - face.min().z(), 1e-9);
    }
}
