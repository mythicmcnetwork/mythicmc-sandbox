package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.ArrayList;
import java.util.List;

/** derivative is reserved for a future hermite curve and ignored by the linear eval. */
public final class Spline {

    public static final class Point {
        public double location;
        public double value;
        public double derivative;

        public Point() {
        }

        public Point(double location, double value) {
            this.location = location;
            this.value = value;
        }

        public Point(double location, double value, double derivative) {
            this.location = location;
            this.value = value;
            this.derivative = derivative;
        }
    }

    public List<Point> points = new ArrayList<>();

    public Spline() {
    }

    public Spline(List<Point> points) {
        this.points = points;
    }

    public static Spline of(double... pairs) {
        Spline s = new Spline();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            s.points.add(new Point(pairs[i], pairs[i + 1]));
        }
        return s;
    }

    /** Empty is a flat zero; a single point is that value everywhere. */
    public double eval(double x) {
        if (points == null || points.isEmpty()) {
            return 0.0;
        }
        List<Point> sorted = sorted();
        Point first = sorted.get(0);
        if (x <= first.location) {
            return first.value;
        }
        Point last = sorted.get(sorted.size() - 1);
        if (x >= last.location) {
            return last.value;
        }
        for (int i = 0; i < sorted.size() - 1; i++) {
            Point a = sorted.get(i);
            Point b = sorted.get(i + 1);
            if (x >= a.location && x <= b.location) {
                double span = b.location - a.location;
                if (span == 0.0) {
                    return a.value;
                }
                double t = (x - a.location) / span;
                return a.value + t * (b.value - a.value);
            }
        }
        return last.value;
    }

    private List<Point> sorted() {
        List<Point> copy = new ArrayList<>(points);
        copy.sort((a, b) -> Double.compare(a.location, b.location));
        return copy;
    }

    public Spline copy() {
        Spline s = new Spline();
        for (Point p : points) {
            s.points.add(new Point(p.location, p.value, p.derivative));
        }
        return s;
    }
}
