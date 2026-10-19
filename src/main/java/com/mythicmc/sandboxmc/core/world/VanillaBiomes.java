package com.mythicmc.sandboxmc.core.world;

import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import net.minestom.server.codec.Transcoder;
import net.minestom.server.registry.Registries;
import net.minestom.server.registry.RegistryTranscoder;
import net.minestom.server.world.biome.Biome;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Additional vanilla biome data required by clients joining through protocol translation. */
public final class VanillaBiomes {
    private VanillaBiomes() {
    }

    /**
     * Install before configuration packets are built. JEI builds vanilla loot lookups on recipe
     * updates and requires the client's vanilla biome keys even when the world never uses them.
     * Append entries without a known-pack association so every client receives their full data.
     */
    public static void install(Registries registries) {
        var biomes = registries.biome();
        var transcoder = new RegistryTranscoder<>(Transcoder.JSON, registries);
        try (var input = Objects.requireNonNull(VanillaBiomes.class.getResourceAsStream(
                "/vanilla/biomes.json"), "Missing vanilla biome data");
             var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                var key = Key.key(entry.getKey());
                if (biomes.get(key) != null) {
                    continue;
                }
                var biome = Biome.NETWORK_CODEC.decode(transcoder, entry.getValue())
                        .orElseThrow("Invalid vanilla biome " + key);
                biomes.register(key, biome);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not load vanilla biome data", e);
        }
    }
}
