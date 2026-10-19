package com.mythicmc.sandboxmc.npc;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityType;
import net.minestom.server.item.Material;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The entities pickable when creating or retyping an NPC: the player first, then every type with a spawn egg. */
public final class SpawnableEntities {

    private static final List<EntityType> EGG_TYPES = EntityType.values().stream()
            .filter(type -> spawnEgg(type) != null)
            .sorted(Comparator.comparing(type -> type.key().value()))
            .toList();

    public static final List<EntityType> ALL =
            Stream.concat(Stream.of(EntityType.PLAYER), EGG_TYPES.stream()).toList();

    /** Spawnable types whose name contains {@code query}; underscores and spaces are equivalent. */
    public static List<EntityType> matching(String query) {
        if (query == null || query.isBlank()) {
            return ALL;
        }
        String q = query.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
        return ALL.stream()
                .filter(type -> type.key().value().replace('_', ' ').contains(q))
                .toList();
    }

    public static Material spawnEgg(EntityType type) {
        return Material.fromKey("minecraft:" + type.key().value() + "_spawn_egg");
    }

    public static Material icon(EntityType type) {
        return type == EntityType.PLAYER ? Material.PLAYER_HEAD : spawnEgg(type);
    }

    /**
     * The creature's name as a translatable component, so the client shows it in the player's language. Use {@link
     * #prettyName} only where a String is required.
     */
    public static Component displayName(EntityType type) {
        return Component.translatable(type.translationKey());
    }

    /** Title-cased name for places a component cannot go (audit records, chat, string-built lore). */
    public static String prettyName(EntityType type) {
        String[] words = type.key().value().split("_");
        StringBuilder out = new StringBuilder(type.key().value().length());
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return out.toString();
    }

    /**
     * "a" or "an" for {@link #prettyName}, decided by the vowel letter, which matches the sound for every spawnable
     * name.
     */
    public static String article(EntityType type) {
        String name = prettyName(type);
        return name.isEmpty() || "aeiou".indexOf(Character.toLowerCase(name.charAt(0))) < 0 ? "a" : "an";
    }

    private SpawnableEntities() {
    }
}
