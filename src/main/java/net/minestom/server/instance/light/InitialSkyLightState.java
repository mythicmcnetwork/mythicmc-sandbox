package net.minestom.server.instance.light;

/**
 * Transfers the actual internal skylight state for identical initial section geometry.
 * The caller must hold the appropriate chunk lock and ensure the source is settled,
 * the destination has not started propagation, and both sections have identical geometry.
 * This bridge does not infer lighting state from bytes or alter the lighting algorithm.
 */
public final class InitialSkyLightState {
    private InitialSkyLightState() {}

    public static boolean captureFullyLit(Light light) {
        SkyLight sky = requireSky(light);
        if (sky.requiresUpdate()) {
            throw new IllegalStateException("Cannot capture unsettled skylight");
        }
        return sky.initialFullyLit();
    }

    public static void restore(Light light, byte[] content, boolean fullyLit) {
        SkyLight sky = requireSky(light);
        sky.restoreInitial(content.clone(), fullyLit);
    }

    private static SkyLight requireSky(Light light) {
        if (!(light instanceof SkyLight sky)) {
            throw new IllegalArgumentException("Initial sky state requires skylight");
        }
        return sky;
    }
}
