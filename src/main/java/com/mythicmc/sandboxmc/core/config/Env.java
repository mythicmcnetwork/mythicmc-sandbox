package com.mythicmc.sandboxmc.core.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * The server's small config reader. A value is read from a JVM system property first (so
 * {@code -DSERVER_PORT=...} works), then the environment, then any {@code .env} file loaded through
 * {@link #loadDotenv}, then the fallback. Same precedence {@code NetworkAuth} uses, so a launcher, a
 * container and an IDE run config all reach the same setting.
 *
 * <p>Deliberately tiny: every setting is a flat key, with no config file format or framework.</p>
 *
 * <p>A blank value counts as unset everywhere here. An empty environment variable is how a shell
 * spells "I did not set this", and treating it as a real value hands an empty host or an empty URL
 * to whatever asked, which fails much further from the cause.</p>
 */
public final class Env {

    private static final Logger LOGGER = LoggerFactory.getLogger(Env.class);

    // Values from a dotenv file, the lowest-priority source (below real env vars and -D properties),
    // so a server started with real env vars is never affected by a stray local file.
    private static final Map<String, String> DOTENV = new HashMap<>();

    private Env() {
    }

    /**
     * Name a setting for this process when the environment has not, so code can supply a default
     * without it becoming a constant somewhere else.
     *
     * <p>The lowest priority there is: a real environment variable, a {@code -D} property and a
     * dotenv line all still win, because this writes into the same map a dotenv file fills and only
     * where nothing has answered yet. Call before anything reads the key.</p>
     */
    public static void defaultTo(String key, String value) {
        if (get(key, null) == null) {
            DOTENV.put(key, value);
        }
    }

    /** The raw value for {@code key}, or {@code fallback} when nothing set it to anything non-blank. */
    public static String get(String key, String fallback) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key);
        }
        if (value == null || value.isBlank()) {
            value = DOTENV.get(key);
        }
        return (value == null || value.isBlank()) ? fallback : value;
    }

    /**
     * Load simple {@code KEY=VALUE} lines from each candidate file that exists, so running the server
     * straight from the IDE ("press Play" on {@code Main}) picks up local config without editing the
     * run configuration. Blank lines and {@code #} comments are skipped, a leading {@code export } is
     * stripped, and surrounding single or double quotes are removed.
     *
     * <p>A key already set in the real environment, as a property, or by an earlier file always
     * wins, so this only ever fills gaps. That is what keeps it safe to ship: a stray {@code .env}
     * left in the server directory cannot override what the environment actually set. Call once, early
     * in {@code main}, before anything reads config.</p>
     */
    public static void loadDotenv(String... candidates) {
        for (String name : candidates) {
            Path path = Path.of(name);
            if (!Files.isRegularFile(path)) {
                continue;
            }
            int loaded = 0;
            try {
                for (String raw : Files.readAllLines(path)) {
                    String line = raw.strip();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    if (line.startsWith("export ")) {
                        line = line.substring("export ".length()).strip();
                    }
                    int eq = line.indexOf('=');
                    if (eq <= 0) {
                        continue;
                    }
                    String key = line.substring(0, eq).strip();
                    // A real env var or -D property always wins; only fill gaps from the file, and
                    // don't let a later candidate override an earlier one.
                    if (System.getenv(key) != null || System.getProperty(key) != null
                            || DOTENV.containsKey(key)) {
                        continue;
                    }
                    DOTENV.put(key, unquote(line.substring(eq + 1).strip()));
                    loaded++;
                }
            } catch (IOException e) {
                LOGGER.warn("Could not read env file {}: {}", path, e.getMessage());
                continue;
            }
            LOGGER.info("Loaded {} config value(s) from {}", loaded, path.toAbsolutePath());
        }
    }

    private static String unquote(String value) {
        if (value.length() >= 2
                && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    /** Whether {@code key} has a non-blank value set (property or env). */
    public static boolean has(String key) {
        String value = get(key, null);
        return value != null && !value.isBlank();
    }

    public static int getInt(String key, int fallback) {
        String value = get(key, null);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static double getDouble(String key, double fallback) {
        String value = get(key, null);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean getBool(String key, boolean fallback) {
        String value = get(key, null);
        return value == null || value.isBlank() ? fallback : Boolean.parseBoolean(value.trim());
    }
}
