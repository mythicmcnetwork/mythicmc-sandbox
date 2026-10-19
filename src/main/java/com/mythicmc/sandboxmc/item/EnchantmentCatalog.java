package com.mythicmc.sandboxmc.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.item.enchant.Enchantment;
import net.minestom.server.registry.DynamicRegistry;
import net.minestom.server.registry.RegistryKey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Vanilla enchantments for the {@code /item} editor, read live from the registry. Looked up lazily: the registry is only populated after {@code MinecraftServer.init()}.
 */
public final class EnchantmentCatalog {

    public static List<RegistryKey<Enchantment>> matching(String query) {
        List<RegistryKey<Enchantment>> keys = new ArrayList<>(registry().keys());
        keys.sort(Comparator.comparing(EnchantmentCatalog::prettyName));
        if (query == null || query.isBlank()) {
            return keys;
        }
        String q = query.toLowerCase().replace(' ', '_');
        return keys.stream().filter(k -> shortName(k).contains(q)).toList();
    }

    public static int maxLevel(RegistryKey<Enchantment> key) {
        Enchantment enchant = registry().get(key);
        return enchant != null ? Math.max(1, enchant.maxLevel()) : 1;
    }

    public static String prettyName(RegistryKey<Enchantment> key) {
        return shortName(key).replace('_', ' ');
    }

    private static String shortName(RegistryKey<Enchantment> key) {
        String name = key.name();
        int colon = name.indexOf(':');
        return colon >= 0 ? name.substring(colon + 1) : name;
    }

    private static DynamicRegistry<Enchantment> registry() {
        return MinecraftServer.getEnchantmentRegistry();
    }

    private EnchantmentCatalog() {
    }
}
