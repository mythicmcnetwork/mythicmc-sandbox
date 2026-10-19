package com.mythicmc.sandboxmc.cinematic;

import net.minestom.server.coordinate.Pos;

/** One camera keyframe; {@link #travelMs} is the time to the NEXT point and unused on the last. */
public record CinematicPoint(double x, double y, double z, float yaw, float pitch, long travelMs) {

    public static final long DEFAULT_TRAVEL_MS = 2000;

    public static final long MAX_TRAVEL_MS = 60_000;

    public CinematicPoint {
        travelMs = Math.clamp(travelMs, 0, MAX_TRAVEL_MS);
    }

    public static CinematicPoint of(Pos pos) {
        return new CinematicPoint(pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch(), DEFAULT_TRAVEL_MS);
    }

    public Pos pos() {
        return new Pos(x, y, z, yaw, pitch);
    }

    public CinematicPoint withTravelMs(long millis) {
        return new CinematicPoint(x, y, z, yaw, pitch, millis);
    }

    public CinematicPoint movedTo(Pos pos) {
        return new CinematicPoint(pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch(), travelMs);
    }

    /**
     * The pose {@code t} (0..1) of the way to {@code next}. Angles take the short arc via {@link #lerpAngle}: yaw wraps
     * at 180.
     */
    public Pos interpolate(CinematicPoint next, double t) {
        return new Pos(
                x + (next.x - x) * t,
                y + (next.y - y) * t,
                z + (next.z - z) * t,
                lerpAngle(yaw, next.yaw, t),
                lerpAngle(pitch, next.pitch, t));
    }

    private static float lerpAngle(float from, float to, double t) {
        float delta = ((to - from) % 360f + 540f) % 360f - 180f;
        return from + (float) (delta * t);
    }
}
