package com.mythicmc.sandboxmc.skin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minestom.server.entity.PlayerSkin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Resolves a SIGNED player skin from a player name, UUID or skin/texture URL: online clients ignore an unsigned skin on a player entity and render Steve, so every path returns Mojang's signed value/signature pair.
 * A name goes through Mojang name->UUID then the session server's signed profile; a UUID goes straight to the profile; an http(s) URL goes to MineSkin, which re-uploads under a throwaway account. Calls are blocking HTTP run off the tick on a small daemon pool, and the callback gets null on any failure.
 */
public final class CustomSkin {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomSkin.class);
    private static final String ENDPOINT = "https://api.mineskin.org/generate/url";
    private static final String NAME_TO_UUID = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final java.util.regex.Pattern USERNAME = java.util.regex.Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final java.util.regex.Pattern UUID = java.util.regex.Pattern.compile(
            "[0-9a-fA-F]{8}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{12}");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "custom-skin-io");
        t.setDaemon(true);
        return t;
    });

    /**
     * Off the tick; the callback gets null on any failure.
     */
    public static void fromInput(String input, Consumer<PlayerSkin> onResolved) {
        IO.execute(() -> onResolved.accept(resolveInput(input)));
    }

    public static void fromUrl(String url, Consumer<PlayerSkin> onResolved) {
        IO.execute(() -> onResolved.accept(resolve(url)));
    }

    private static PlayerSkin resolveInput(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return resolve(value);
        }
        if (UUID.matcher(value).matches()) {
            return profileSkin(value.replace("-", ""));
        }
        if (USERNAME.matcher(value).matches()) {
            String uuid = nameToUuid(value);
            return uuid == null ? null : profileSkin(uuid);
        }
        LOGGER.warn("Skin input '{}' is not a URL, UUID or player name", value);
        return null;
    }

    private static String nameToUuid(String name) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(NAME_TO_UUID + name))
                    .header("User-Agent", "MythicMC-Sandbox")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200 || resp.body() == null || resp.body().isBlank()) {
                return null;
            }
            JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
            return json != null && json.has("id") ? json.get("id").getAsString() : null;
        } catch (Exception e) {
            LOGGER.warn("Mojang name lookup failed for {}: {}", name, e.getMessage());
            return null;
        }
    }

    private static PlayerSkin profileSkin(String uuid) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(PROFILE + uuid + "?unsigned=false"))
                    .header("User-Agent", "MythicMC-Sandbox")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            JsonObject json = resp.statusCode() == 200 ? GSON.fromJson(resp.body(), JsonObject.class) : null;
            if (json == null || !json.has("properties")) {
                LOGGER.warn("No profile for {} (HTTP {})", uuid, resp.statusCode());
                return null;
            }
            for (var element : json.getAsJsonArray("properties")) {
                JsonObject prop = element.getAsJsonObject();
                if ("textures".equals(prop.get("name").getAsString()) && prop.has("signature")) {
                    return new PlayerSkin(prop.get("value").getAsString(), prop.get("signature").getAsString());
                }
            }
            return null;
        } catch (Exception e) {
            LOGGER.warn("Mojang profile lookup failed for {}: {}", uuid, e.getMessage());
            return null;
        }
    }

    private static PlayerSkin resolve(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "MythicMC-Sandbox")
                    .timeout(Duration.ofSeconds(40))
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(Map.of("url", url))))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
            JsonObject data = json == null ? null : json.getAsJsonObject("data");
            JsonObject texture = data == null ? null : data.getAsJsonObject("texture");
            if (texture == null || !texture.has("value") || !texture.has("signature")) {
                String body = resp.body() == null ? "" : resp.body();
                LOGGER.warn("MineSkin gave no signed texture for {} (HTTP {}): {}", url, resp.statusCode(),
                        body.substring(0, Math.min(200, body.length())));
                return null;
            }
            return new PlayerSkin(texture.get("value").getAsString(), texture.get("signature").getAsString());
        } catch (Exception e) {
            LOGGER.warn("MineSkin request failed for {}: {}", url, e.getMessage());
            return null;
        }
    }

    private CustomSkin() {
    }
}
