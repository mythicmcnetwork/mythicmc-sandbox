package com.mythicmc.sandboxmc.region;

import net.minestom.server.item.Material;
import com.mythicmc.sandboxmc.text.Strings;

/**
 * The shape a {@link RegionBox}'s bounding cuboid fills. Non-cuboid shapes fit the box as an ellipsoid or ellipse, so
 * stretching the selection stretches the shape. Stored by name; a null (older save) reads as CUBOID via {@link
 * RegionBox#effectiveShape()}.
 */
public enum RegionShape {

    CUBOID(Strings.text("region.region-shape.cuboid.label"), Material.STRUCTURE_VOID, "#5ec8d8"),

    SPHERE(Strings.text("region.region-shape.sphere.label"), Material.SNOWBALL, "#f5a05c"),

    CYLINDER(Strings.text("region.region-shape.cylinder.label"), Material.CAULDRON, "#5edc8f");

    private final String label;
    private final Material icon;
    private final String color;

    RegionShape(String label, Material icon, String color) {
        this.label = label;
        this.icon = icon;
        this.color = color;
    }

    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }

    public String color() {
        return color;
    }

    public RegionShape next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
