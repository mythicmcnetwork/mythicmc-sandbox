package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.color.AlphaColor;
import net.minestom.server.color.Color;
import net.minestom.server.world.DimensionType;
import net.minestom.server.world.attribute.EnvironmentAttribute;
import net.minestom.server.world.biome.Biome;
import net.minestom.server.world.biome.BiomeEffects;

import java.util.Map;

/**
 * The attribute holder class is package-private, so attributes are looked up from the public
 * EnvironmentAttribute#values() by key().value(). Unknown keys are skipped so a stale or hand-typed key never breaks
 * generation.
 */
public final class EnvAttrs {

    private EnvAttrs() {
    }

    public static EnvironmentAttribute<?> findAttribute(String path) {
        if (path == null) {
            return null;
        }
        for (EnvironmentAttribute<?> attribute : EnvironmentAttribute.values()) {
            if (attribute.key().value().equals(path)) {
                return attribute;
            }
        }
        return null;
    }

    public static Object resolve(EnvAttrValue value) {
        if (value == null || value.kind == null) {
            return null;
        }
        return switch (value.kind) {
            case "rgb" -> new Color(value.rgb);
            case "argb" -> new AlphaColor(value.rgb);
            case "float" -> value.f;
            case "bool" -> value.b;
            case "int" -> value.i;
            default -> null;
        };
    }

    public static BiomeEffects buildEffects(BiomeStyle style) {
        BiomeEffects.Builder builder = BiomeEffects.builder()
                .grassColor(new Color(style.grass))
                .foliageColor(new Color(style.foliage))
                .dryFoliageColor(new Color(style.dryFoliage))
                .waterColor(new Color(style.water))
                .grassColorModifier(grassColorModifier(style.grassColorModifier));
        return builder.build();
    }

    public static void applyToBiome(Biome.Builder builder, BiomeStyle style) {
        if (style == null) {
            return;
        }
        builder.effects(buildEffects(style));
        setOnBiome(builder, "sky_color", new Color(style.sky));
        setOnBiome(builder, "fog_color", new Color(style.fog));
        setOnBiome(builder, "water_fog_color", new Color(style.waterFog));
        applyAttributes(builder, style.attributes);
    }

    public static void applyAttributes(Biome.Builder builder, Map<String, EnvAttrValue> attributes) {
        if (attributes == null) {
            return;
        }
        for (Map.Entry<String, EnvAttrValue> entry : attributes.entrySet()) {
            Object resolved = resolve(entry.getValue());
            if (resolved != null) {
                setOnBiome(builder, entry.getKey(), resolved);
            }
        }
    }

    public static void applyAttributes(DimensionType.Builder builder, Map<String, EnvAttrValue> attributes) {
        if (attributes == null) {
            return;
        }
        for (Map.Entry<String, EnvAttrValue> entry : attributes.entrySet()) {
            Object resolved = resolve(entry.getValue());
            if (resolved != null) {
                setOnDimension(builder, entry.getKey(), resolved);
            }
        }
    }

    private static BiomeEffects.GrassColorModifier grassColorModifier(String name) {
        if (name == null) {
            return BiomeEffects.GrassColorModifier.NONE;
        }
        try {
            return BiomeEffects.GrassColorModifier.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BiomeEffects.GrassColorModifier.NONE;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setOnBiome(Biome.Builder builder, String path, Object value) {
        EnvironmentAttribute attr = findAttribute(path);
        if (attr != null) {
            builder.setAttribute(attr, value);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setOnDimension(DimensionType.Builder builder, String path, Object value) {
        EnvironmentAttribute attr = findAttribute(path);
        if (attr != null) {
            builder.setAttribute(attr, value);
        }
    }
}
