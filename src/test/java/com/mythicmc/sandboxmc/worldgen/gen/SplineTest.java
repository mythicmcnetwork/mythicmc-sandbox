package com.mythicmc.sandboxmc.worldgen.gen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SplineTest {

    @Test
    void linearInterpolationBetweenPoints() {
        Spline s = Spline.of(0.0, 0.0, 1.0, 10.0);
        assertEquals(0.0, s.eval(0.0), 1e-9);
        assertEquals(5.0, s.eval(0.5), 1e-9);
        assertEquals(2.5, s.eval(0.25), 1e-9);
        assertEquals(10.0, s.eval(1.0), 1e-9);
    }

    @Test
    void clampsOutsideTheRange() {
        Spline s = Spline.of(-1.0, -4.0, 1.0, 8.0);
        assertEquals(-4.0, s.eval(-5.0), 1e-9, "below first point clamps to its value");
        assertEquals(8.0, s.eval(5.0), 1e-9, "above last point clamps to its value");
    }

    @Test
    void singlePointIsConstant() {
        Spline s = Spline.of(0.3, 7.0);
        assertEquals(7.0, s.eval(-100.0), 1e-9);
        assertEquals(7.0, s.eval(0.3), 1e-9);
        assertEquals(7.0, s.eval(100.0), 1e-9);
    }

    @Test
    void emptyIsFlatZero() {
        Spline s = new Spline(List.of());
        assertEquals(0.0, s.eval(0.0), 1e-9);
        assertEquals(0.0, s.eval(42.0), 1e-9);
    }

    @Test
    void unsortedPointsStillInterpolate() {
        Spline s = Spline.of(1.0, 10.0, 0.0, 0.0);
        assertEquals(5.0, s.eval(0.5), 1e-9, "eval sorts points before interpolating");
    }
}
