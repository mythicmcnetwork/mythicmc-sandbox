package com.mythicmc.sandboxmc.util;

import com.mythicmc.sandboxmc.core.config.Env;

import java.nio.file.Path;

/**
 * Runtime data roots, resolved once from {@code SANDBOX_ROOT} (default {@code .}).
 * {@link #worlds}: house instances (Polar). {@link #data}: JSON stores and shared-world manifests. {@link #backups}: plot snapshots, often the only copy of a build.
 */
public final class SandboxPaths {

    private static final Path ROOT =
            Path.of(Env.get("SANDBOX_ROOT", ".")).normalize();

    private SandboxPaths() {}

    public static Path root() {
        return ROOT;
    }

    public static Path data(String... parts) {
        return under("data", parts);
    }

    public static Path worlds(String... parts) {
        return under("worlds", parts);
    }

    public static Path backups(String... parts) {
        return under("backups", parts);
    }

    private static Path under(String first, String... more) {
        Path path = ROOT.resolve(first);
        for (String part : more) {
            path = path.resolve(part);
        }
        return path.normalize();
    }
}
