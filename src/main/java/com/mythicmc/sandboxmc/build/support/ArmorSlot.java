package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.UnknownNullability;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public enum ArmorSlot {
    HELMET("⛑", 5, Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET, Material.GOLDEN_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET, Material.TURTLE_HELMET, Material.PLAYER_HEAD),
    CHESTPLATE("🥼", 6, Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE, Material.GOLDEN_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE),
    LEGGINGS("👖", 7, Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS, Material.GOLDEN_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS),
    BOOTS("🥾", 8, Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS, Material.GOLDEN_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS),
    ;

    private final String name;
    private final String icon;
    private final int inventorySlot;
    private final Set<Material> materials;

    ArmorSlot(String icon, int inventorySlot, Material... materials) {
        this.name = name().charAt(0) + name().substring(1).toLowerCase();
        this.icon = icon;
        this.inventorySlot = inventorySlot;
        this.materials = Set.of(materials);
    }

    public String getName() {
        return name;
    }

    public String getNameMM() {
        return icon + " " + name;
    }

    public String icon() {
        return icon;
    }

    public int inventorySlot() {
        return inventorySlot;
    }

    public Set<Material> materials() {
        return materials;
    }

    public void set(Player player, ItemStack item) {
        switch (this) {
            case HELMET -> player.setHelmet(item);
            case CHESTPLATE -> player.setChestplate(item);
            case LEGGINGS -> player.setLeggings(item);
            case BOOTS -> player.setBoots(item);
        }
    }

    public void set(BuildPlayer player, ItemStack item) {
        set(player.getPlayer(), item);
    }

    public ItemStack get(Player player) {
        return switch (this) {
            case HELMET -> player.getHelmet();
            case CHESTPLATE -> player.getChestplate();
            case LEGGINGS -> player.getLeggings();
            case BOOTS -> player.getBoots();
        };
    }

    public ItemStack get(BuildPlayer player) {
        return get(player.getPlayer());
    }

    public static final ArmorSlot[] VALUES = values();

    private static final Map<Material, ArmorSlot> SLOT_BY_MATERIAL = new HashMap<>();
    static {
        for (ArmorSlot slot : values()) {
            slot.materials().forEach(mat -> SLOT_BY_MATERIAL.put(mat, slot));
        }
    }

    @UnknownNullability
    public static ArmorSlot get(Material material) {
        return SLOT_BY_MATERIAL.get(material);
    }

    @UnknownNullability
    public static ArmorSlot get(ItemStack item) {
        return get(item.material());
    }
}
