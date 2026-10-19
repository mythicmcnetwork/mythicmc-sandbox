package com.mythicmc.sandboxmc.build.support;

import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.UnknownNullability;

import java.util.HashMap;
import java.util.Map;

public enum ArmorFamily {
    LEATHER(Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_LEATHER),
    CHAINMAIL(Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_CHAIN),
    IRON(Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_IRON),
    GOLDEN(Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE, Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_GOLD),
    DIAMOND(Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_DIAMOND),
    NETHERITE(Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS, SoundEvent.ITEM_ARMOR_EQUIP_NETHERITE);

    private final Material helmet;
    private final Material chestplate;
    private final Material leggings;
    private final Material boots;
    private final SoundEvent equipSound;

    ArmorFamily(Material helmet, Material chestplate, Material leggings, Material boots, SoundEvent equipSound) {
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.equipSound = equipSound;
    }

    public Material material(ArmorSlot slot) {
        return get(slot);
    }

    public Material get(ArmorSlot slot) {
        return switch (slot) {
            case HELMET -> helmet;
            case CHESTPLATE -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }

    public SoundEvent equipSound() {
        return equipSound;
    }

    private static final Map<Material, ArmorFamily> FAMILY_BY_MATERIAL = new HashMap<>();
    static {
        for (ArmorFamily family : values()) {
            FAMILY_BY_MATERIAL.put(family.helmet, family);
            FAMILY_BY_MATERIAL.put(family.chestplate, family);
            FAMILY_BY_MATERIAL.put(family.leggings, family);
            FAMILY_BY_MATERIAL.put(family.boots, family);
        }
    }

    @UnknownNullability
    public static ArmorFamily get(Material material) {
        return FAMILY_BY_MATERIAL.get(material);
    }

    @UnknownNullability
    public static ArmorFamily get(ItemStack item) {
        return get(item.material());
    }
}
