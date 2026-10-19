package com.mythicmc.sandboxmc.head;

import module java.base;
import module java.net.http;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Custom-head catalog backed by the minecraft-heads.com API v2 for the {@code /heads} browser. Config comes from the environment: {@code HEADS_API_KEY} (required; sent as the {@code api-key} header and bearer token), {@code HEADS_APP_UUID} (sent as {@code app_uuid}), {@code HEADS_DEMO=true} (limited licence-free sample).
 * One shared load, started at boot: the last good catalog is kept on disk so a restart serves it at once and refreshes from the API in the background.
 */
public final class HeadCatalog {

    private static final Logger LOGGER = LoggerFactory.getLogger(HeadCatalog.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<CustomHead>>() {}.getType();
    private static final Path CACHE_FILE = SandboxPaths.data("heads", "catalog.json");
    private static final String ENDPOINT = "https://minecraft-heads.com/api/heads/custom-heads";
    // A browser-like UA: the site fronts with Cloudflare, which 403s obviously-scripted agents.
    private static final String USER_AGENT =
            "Mozilla/5.0 (compatible; MythicMC-Sandbox/1.0; +https://minecraft-heads.com)";
    private static final String TEXTURE_URL = "http://textures.minecraft.net/texture/";
    // The API caps a page at 10,000 records; a page shorter than this is the last one.
    private static final int PAGE_SIZE = 10_000;
    private static final int MAX_PAGES = 10;

    private static final String API_KEY = Env.get("HEADS_API_KEY", null);
    private static final String APP_UUID = Env.get("HEADS_APP_UUID", null);
    private static final boolean DEMO = Env.getBool("HEADS_DEMO", false);

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "head-catalog-io");
        t.setDaemon(true);
        return t;
    });

    private static CompletableFuture<List<CustomHead>> load;

    private HeadCatalog() {
    }

    /**
     * {@code app_uuid} is mandatory (the endpoint 400s without it), so the browser gates on that.
     */
    public static boolean configured() {
        return APP_UUID != null;
    }

    /** Starts the load at boot, so the first /heads opens on a warm catalog. */
    public static void preload() {
        if (configured()) {
            heads();
        }
    }

    /**
     * The shared catalog load: every caller gets the same future, so repeated opens never fetch twice. A failed load is
     * dropped, so the next call retries. Completes on the IO thread; hop to the tick before touching a player.
     */
    public static synchronized CompletableFuture<List<CustomHead>> heads() {
        if (load != null && !load.isCompletedExceptionally()) {
            return load;
        }
        List<CustomHead> saved = readCache();
        if (!saved.isEmpty()) {
            load = CompletableFuture.completedFuture(saved);
            IO.execute(HeadCatalog::refresh);
            return load;
        }
        load = CompletableFuture.supplyAsync(HeadCatalog::fetchAndCache, IO);
        return load;
    }

    private static void refresh() {
        try {
            List<CustomHead> fresh = fetchAndCache();
            synchronized (HeadCatalog.class) {
                load = CompletableFuture.completedFuture(fresh);
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Refreshing the head catalog failed, still serving the {} saved heads: {}",
                    CACHE_FILE, e.getMessage());
        }
    }

    private static List<CustomHead> fetchAndCache() {
        List<CustomHead> heads = fetchAll();
        try {
            Files.createDirectories(CACHE_FILE.getParent());
            AtomicWrite.writeString(CACHE_FILE, GSON.toJson(heads, LIST_TYPE));
        } catch (IOException e) {
            LOGGER.error("Failed to save the head catalog to {}: {}", CACHE_FILE, e.getMessage());
        }
        return heads;
    }

    private static List<CustomHead> readCache() {
        if (!Files.exists(CACHE_FILE)) {
            return List.of();
        }
        try {
            List<CustomHead> heads = GSON.fromJson(Files.readString(CACHE_FILE), LIST_TYPE);
            if (heads == null) {
                return List.of();
            }
            heads.removeIf(h -> h == null || h.name() == null || h.textureValue() == null);
            return List.copyOf(heads);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read the saved head catalog {}, fetching from the API instead: {}",
                    CACHE_FILE, e.getMessage());
            return List.of();
        }
    }

    private static List<CustomHead> fetchAll() {
        long started = System.nanoTime();
        List<CustomHead> out = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            List<CustomHead> batch = fetchPage(page);
            out.addAll(batch);
            if (batch.size() < PAGE_SIZE) {
                break;
            }
        }
        if (out.isEmpty()) {
            throw new IllegalStateException("minecraft-heads returned no heads");
        }
        LOGGER.info("Loaded {} custom heads from minecraft-heads in {} ms.", out.size(),
                (System.nanoTime() - started) / 1_000_000);
        return List.copyOf(out);
    }

    private static List<CustomHead> fetchPage(int page) {
        StringBuilder url = new StringBuilder(ENDPOINT).append("?value=true&page=").append(page);
        if (APP_UUID != null) {
            url.append("&app_uuid=").append(APP_UUID);
        }
        if (DEMO) {
            url.append("&demo=true");
        }
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url.toString()))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(40))
                .GET();
        if (API_KEY != null) {
            req.header("api-key", API_KEY);
            req.header("Authorization", "Bearer " + API_KEY);
        } else {
            LOGGER.warn("HEADS_API_KEY not set; minecraft-heads will deliver limited/no data.");
        }
        HttpResponse<String> resp;
        try {
            resp = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new UncheckedIOException("minecraft-heads request failed for page " + page, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("minecraft-heads request interrupted on page " + page, e);
        }
        if (resp.statusCode() / 100 != 2) {
            String body = resp.body() == null ? "" : resp.body();
            throw new IllegalStateException("minecraft-heads page " + page + " failed (HTTP " + resp.statusCode()
                    + "): " + body.substring(0, Math.min(200, body.length())));
        }
        return parse(resp.body());
    }

    private static List<CustomHead> parse(String body) {
        JsonObject root = GSON.fromJson(body, JsonObject.class);
        if (root == null) {
            return List.of();
        }
        logMeta(root);
        JsonArray data = root.getAsJsonArray("data");
        if (data == null) {
            return List.of();
        }
        List<CustomHead> heads = new ArrayList<>(data.size());
        for (JsonElement el : data) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            String name = str(o, "n");
            String texture = textureValue(o);
            if (name != null && texture != null) {
                heads.add(new CustomHead(name, texture));
            }
        }
        return heads;
    }

    /**
     * Prefers the API's ready-made {@code v} value, else builds one from the {@code u} texture hash/url.
     */
    private static String textureValue(JsonObject o) {
        String value = str(o, "v");
        if (value != null) {
            return value;
        }
        String u = str(o, "u");
        if (u == null) {
            return null;
        }
        String textureUrl = u.startsWith("http") ? u : TEXTURE_URL + u;
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + textureUrl + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static void logMeta(JsonObject root) {
        JsonObject meta = root.getAsJsonObject("meta");
        if (meta != null && (meta.has("demo_mode") || meta.has("data_limited"))) {
            boolean demo = meta.has("demo_mode") && meta.get("demo_mode").getAsBoolean();
            boolean limited = meta.has("data_limited") && meta.get("data_limited").getAsBoolean();
            if (demo || limited) {
                LOGGER.info("minecraft-heads: demo_mode={} data_limited={} license={}", demo, limited,
                        meta.has("license") ? meta.get("license").getAsString() : "?");
            }
        }
        JsonArray warnings = root.getAsJsonArray("warnings");
        if (warnings != null && !warnings.isEmpty()) {
            LOGGER.warn("minecraft-heads warnings: {}", warnings);
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull()) {
            return null;
        }
        String s = el.getAsString();
        return s.isBlank() ? null : s;
    }
}
