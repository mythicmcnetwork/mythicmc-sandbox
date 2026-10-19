package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.family.ColorFamily;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.IntProp;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.LinkedHashMap;
import java.util.Map;

public class CakeBlock {
    public static final Map<Material, Block> CANDLE_TO_CAKE;

    static {
        Map<Material, Block> map = new LinkedHashMap<>();
        map.put(Material.CANDLE, Block.CANDLE_CAKE);
        for (ColorFamily colorFamily : ColorFamily.getAll()) {
            Material candle = colorFamily.getMaterial(ColorFamily.Variant.CANDLE);
            Block cake = colorFamily.getBlock(ColorFamily.Variant.CANDLE_CAKE);
            map.put(candle, cake);
        }
        CANDLE_TO_CAKE = map;
    }

    public static final IntProp BITES = new IntProp("bites", 0, 7);
    public static final BooleanProp LIT = new BooleanProp("lit");
}
