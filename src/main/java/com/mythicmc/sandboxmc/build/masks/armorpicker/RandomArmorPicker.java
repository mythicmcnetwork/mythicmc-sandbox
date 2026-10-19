package com.mythicmc.sandboxmc.build.masks.armorpicker;

import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import net.minestom.server.item.Material;

import java.util.Arrays;
import java.util.List;

public class RandomArmorPicker implements MaskArmorPicker {
    public static final List<ArmorSlot> POSSIBLE_SLOTS = Arrays.asList(
            ArmorSlot.CHESTPLATE,
            ArmorSlot.LEGGINGS,
            ArmorSlot.BOOTS
    );

    public static final List<Material> POSSIBLE = Arrays.asList(
            Material.LEATHER_CHESTPLATE,
            Material.LEATHER_LEGGINGS,
            Material.LEATHER_BOOTS
    );

    @Override
    public Material pick() {
        return RandUtil.getRandom(POSSIBLE);
    }
}
