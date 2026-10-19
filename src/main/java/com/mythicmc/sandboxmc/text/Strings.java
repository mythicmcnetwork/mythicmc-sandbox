package com.mythicmc.sandboxmc.text;

import module java.base;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The sandbox's copy, reached by key: {@code Strings.text("sound.tunes-menu.create.title")}.
 * {@code strings.json} (English) ships in the jar with one sibling per translation; {@code SANDBOX_LANG} picks one, missing keys fall back to English and unknown keys show as themselves. A same-named file under {@code data/} overrides keys.
 * Loaded on first use because enum constants and static finals ask for labels during class init, before boot. Fills are not escaped; callers escape player-typed text.
 */
public final class Strings {
    private static final Logger LOGGER = LoggerFactory.getLogger(Strings.class);
    private static final String DEFAULT_LANG = "en";

    private static final AtomicReference<Map<String, List<String>>> TABLE = new AtomicReference<>();
    private static final ConcurrentMap<String, Map<String, List<String>>> PLAYER_TABLES = new ConcurrentHashMap<>();
    /** What has already been complained about, so a line drawn every tick warns once, not forever. */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private Strings() {
    }

    public static String text(String key, Object... fills) {
        return String.join("\n", lines(key, fills));
    }

    public static String text(Player player, String key, Object... fills) {
        return String.join("\n", lines(player, key, fills));
    }

    public static List<String> lines(String key, Object... fills) {
        List<String> block = table().get(key);
        if (block == null) {
            warnOnce(key, "No string '" + key + "', showing the key itself.");
            return List.of(key);
        }
        if (fills.length == 0) {
            return block;
        }
        if (fills.length % 2 != 0) {
            warnOnce(key + "#fills", "String '" + key + "' was given an odd number of fills, so the"
                    + " last one has no name and is dropped.");
        }
        return block.stream().map(line -> fill(line, fills)).toList();
    }

    public static List<String> lines(Player player, String key, Object... fills) {
        List<String> block = playerTable(player).get(key);
        if (block == null) {
            warnOnce(key, "No string '" + key + "', showing the key itself.");
            return List.of(key);
        }
        if (fills.length == 0) return block;
        return block.stream().map(line -> fill(line, fills)).toList();
    }

    public static boolean has(String key) {
        return table().containsKey(key);
    }

    public static String language() {
        return Env.get("SANDBOX_LANG", DEFAULT_LANG).toLowerCase(Locale.ROOT);
    }

    /** Re-read every source. Safe from any thread: the table is swapped whole. */
    public static void reload() {
        TABLE.set(read());
        PLAYER_TABLES.clear();
        WARNED.clear();
    }

    private static Map<String, List<String>> table() {
        Map<String, List<String>> table = TABLE.get();
        if (table == null) {
            TABLE.compareAndSet(null, read());
            table = TABLE.get();
        }
        return table;
    }

    private static Map<String, List<String>> playerTable(Player player) {
        String lang = "es".equalsIgnoreCase(CoreStrings.language(player)) ? "es" : DEFAULT_LANG;
        return PLAYER_TABLES.computeIfAbsent(lang, Strings::readForLanguage);
    }

    private static Map<String, List<String>> readForLanguage(String lang) {
        Map<String, List<String>> out = new HashMap<>();
        readResource(fileName(DEFAULT_LANG), out);
        if (!DEFAULT_LANG.equals(lang)) readResource(fileName(lang), out);
        readFile(SandboxPaths.data(fileName(lang)), out);
        return Map.copyOf(out);
    }

    /** English first, then the chosen language over it, then whatever the box overrides on disk. */
    private static Map<String, List<String>> read() {
        Map<String, List<String>> out = new HashMap<>();
        String lang = language();
        readResource(fileName(DEFAULT_LANG), out);
        if (!lang.equals(DEFAULT_LANG)) {
            readResource(fileName(lang), out);
        }
        readFile(SandboxPaths.data(fileName(lang)), out);
        LOGGER.info("Strings loaded: {} key(s), language {}.", out.size(), lang);
        return Map.copyOf(out);
    }

    private static String fileName(String lang) {
        return lang.equals(DEFAULT_LANG) ? "strings.json" : "strings." + lang + ".json";
    }

    private static void readResource(String name, Map<String, List<String>> out) {
        try (InputStream in = Strings.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                LOGGER.warn("No {} on the classpath.", name);
                return;
            }
            parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), out);
        } catch (Exception error) {
            LOGGER.warn("Could not read {}: {}", name, error.toString());
        }
    }

    private static void readFile(Path file, Map<String, List<String>> out) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            parse(Files.readString(file), out);
        } catch (Exception error) {
            LOGGER.warn("Could not read the strings override {}: {}", file, error.toString());
        }
    }

    private static void parse(String json, Map<String, List<String>> out) {
        flatten("", JsonParser.parseString(json).getAsJsonObject(), out);
    }

    /**
     * Walks the tree into dotted keys: an object is a namespace, a string one line, an array a block. Keys opening with {@code //} or {@code _} are notes and skipped at every depth.
     */
    private static void flatten(String prefix, JsonObject object, Map<String, List<String>> out) {
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String name = entry.getKey();
            if (name.startsWith("//") || name.startsWith("_")) {
                continue;
            }
            String key = prefix.isEmpty() ? name : prefix + "." + name;
            JsonElement value = entry.getValue();
            if (value.isJsonObject()) {
                flatten(key, value.getAsJsonObject(), out);
            } else if (value.isJsonArray()) {
                List<String> block = new ArrayList<>();
                for (JsonElement line : value.getAsJsonArray()) {
                    if (line.isJsonPrimitive()) {
                        block.add(line.getAsString());
                    }
                }
                out.put(key, List.copyOf(block));
            } else if (value.isJsonPrimitive()) {
                out.put(key, List.of(value.getAsString()));
            }
        }
    }

    private static String fill(String template, Object... fills) {
        String out = template;
        for (int i = 0; i + 1 < fills.length; i += 2) {
            out = out.replace("{" + fills[i] + "}", String.valueOf(fills[i + 1]));
        }
        return out;
    }

    private static void warnOnce(String token, String message) {
        if (WARNED.add(token)) {
            LOGGER.warn(message);
        }
    }
}
