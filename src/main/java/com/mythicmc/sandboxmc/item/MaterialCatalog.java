package com.mythicmc.sandboxmc.item;

import net.minestom.server.item.Material;

import java.util.Comparator;
import java.util.List;

public final class MaterialCatalog {

    public static final List<Material> ALL = Material.values().stream()
            .filter(m -> !m.key().value().equals("air"))
            .sorted(Comparator.comparing(m -> m.key().value()))
            .toList();

    public static List<Material> matching(String query) {
        if (query == null || query.isBlank()) {
            return ALL;
        }
        String q = query.toLowerCase().replace(' ', '_');
        return ALL.stream().filter(m -> m.key().value().contains(q)).toList();
    }

    public static String prettyName(Material material) {
        return material.key().value().replace('_', ' ');
    }

    private MaterialCatalog() {
    }
}
