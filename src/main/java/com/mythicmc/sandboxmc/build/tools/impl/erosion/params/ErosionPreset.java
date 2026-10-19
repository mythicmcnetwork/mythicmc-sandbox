package com.mythicmc.sandboxmc.build.tools.impl.erosion.params;

import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

public enum ErosionPreset {
    MELT(Material.LAVA_BUCKET, Strings.text("build.tools.impl.erosion.params.erosion-preset.melt.description"),
            new ErosionParams(2, 1, 5, 1)),

    FILL(Material.IRON_SHOVEL, Strings.text("build.tools.impl.erosion.params.erosion-preset.fill.description"),
            new ErosionParams(5, 1, 2, 1)),

    SMOOTH(Material.IRON_HOE, Strings.text("build.tools.impl.erosion.params.erosion-preset.smooth.description"),
            new ErosionParams(3, 1, 3, 1)),

    LIFT(Material.ELYTRA, Strings.text("build.tools.impl.erosion.params.erosion-preset.lift.description"),
            new ErosionParams(0, 0, 1, 1)),

    LOWER(Material.POLISHED_BLACKSTONE_BRICK_SLAB, Strings.text("build.tools.impl.erosion.params.erosion-preset.lower.description"),
            new ErosionParams(1, 1, 0, 0)),

    FLOATCLEAN(Material.WARPED_BUTTON, Strings.text("build.tools.impl.erosion.params.erosion-preset.floatclean.description"),
            new ErosionParams(6, 1, 6, 1)),
    ;

    private final String name;
    private final Material icon;
    private final String description;
    private final ErosionParams params;

    ErosionPreset(Material icon, String description, ErosionParams params) {
        this.icon = icon;
        this.description = description;
        this.name = WordUtilsK.enumName(this);
        this.params = params;
    }

    public String getName() {
        return name;
    }

    public Material getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }

    public ErosionParams getErosionParams() {
        return params;
    }

    public boolean matches(ErosionParams params) {
        return this.params.equals(params);
    }

    public static EnumQuery<ErosionParams, ErosionPreset> BY_PARAMS = new EnumQuery<>(values(), p -> p.params);
}
