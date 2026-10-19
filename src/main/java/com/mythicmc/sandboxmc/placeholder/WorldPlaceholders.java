package com.mythicmc.sandboxmc.placeholder;

import com.mythicmc.sandboxmc.core.placeholder.Placeholders;

import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.Locale;
import java.util.function.Function;

/** Resolves for the world the viewer stands in; blank outside any world. */
public final class WorldPlaceholders {

    private static final String BLANK = "-";

    private WorldPlaceholders() {
    }

    public static void registerAll(WorldStore worlds) {
        Placeholders.register("world_name", Strings.text("placeholder.world-placeholders.world-name.description"),
                forWorld(worlds, SandboxWorld::name, BLANK));

        Placeholders.register("world_type", Strings.text("placeholder.world-placeholders.world-type.description"),
                forWorld(worlds, w -> capitalize(w.type().name()), BLANK));

        Placeholders.register("world_decorations", Strings.text("placeholder.world-placeholders.world-decorations.description"),
                forWorld(worlds, w -> Integer.toString(w.decorationCount()), "0"));

        Placeholders.register("world_edits", Strings.text("placeholder.world-placeholders.world-edits.description"),
                forWorld(worlds, w -> Integer.toString(w.editCount()), "0"));

        // Biome needs the player's position, so it bypasses forWorld.
        Placeholders.register("world_biome", Strings.text("placeholder.world-placeholders.world-biome.description"), player -> {
            if (player == null) {
                return BLANK;
            }
            SandboxWorld world = worlds.byInstance(player.getInstance());
            if (world == null) {
                return BLANK;
            }
            Pos pos = player.getPosition();
            CustomBiome biome = world.biomeAt(pos.blockX(), pos.blockZ());
            return capitalize(biome.id);
        });
    }

    private static Placeholders.Resolver forWorld(WorldStore worlds, Function<SandboxWorld, String> map,
                                                  String blank) {
        return player -> {
            if (player == null) {
                return blank;
            }
            SandboxWorld world = worlds.byInstance(player.getInstance());
            if (world == null) {
                return blank;
            }
            String value = map.apply(world);
            return value == null ? blank : value;
        };
    }

    private static String capitalize(String word) {
        if (word == null || word.isEmpty()) {
            return word;
        }
        return word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT);
    }
}
