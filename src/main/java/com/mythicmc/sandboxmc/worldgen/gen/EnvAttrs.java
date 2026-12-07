package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.color.AlphaColor;
import net.minestom.server.color.Color;
import net.minestom.server.world.DimensionType;
import net.minestom.server.world.attribute.EnvironmentAttribute;
import net.minestom.server.world.biome.Biome;
import net.minestom.server.world.biome.BiomeEffects;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The attribute holder class is package-private, so attributes are looked up from the public
 * EnvironmentAttribute#values() by key().value(). Unknown keys are skipped so a stale or hand-typed key never breaks
 * generation.
 */
// EnvironmentAttribute values come from a wildcard list, so the setters take the raw type.
@SuppressWarnings({"rawtypes", "unchecked"})
public final class EnvAttrs {

    private EnvAttrs() {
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

    public static void applyToBiome(Biome.Builder builder, BiomeStyle style) {
        builder.effects(BiomeEffects.builder()
                .grassColor(new Color(style.grass))
                .foliageColor(new Color(style.foliage))
                .dryFoliageColor(new Color(style.dryFoliage))
                .waterColor(new Color(style.water))
                .grassColorModifier(GenContext.enumOr(BiomeEffects.GrassColorModifier.class,
                        style.grassColorModifier, BiomeEffects.GrassColorModifier.NONE))
                .build());
        set(biomeSetter(builder), "sky_color", new Color(style.sky));
        set(biomeSetter(builder), "fog_color", new Color(style.fog));
        set(biomeSetter(builder), "water_fog_color", new Color(style.waterFog));
        applyAttributes(builder, style.attributes);
    }

    public static void applyAttributes(Biome.Builder builder, Map<String, EnvAttrValue> attributes) {
        apply(biomeSetter(builder), attributes);
    }

    public static void applyAttributes(DimensionType.Builder builder, Map<String, EnvAttrValue> attributes) {
        apply(builder::setAttribute, attributes);
    }

    private static BiConsumer<EnvironmentAttribute, Object> biomeSetter(Biome.Builder builder) {
        return builder::setAttribute;
    }

    private static void apply(BiConsumer<EnvironmentAttribute, Object> setter, Map<String, EnvAttrValue> attributes) {
        if (attributes == null) {
            return;
        }
        attributes.forEach((path, value) -> {
            Object resolved = resolve(value);
            if (resolved != null) {
                set(setter, path, resolved);
            }
        });
    }

    private static void set(BiConsumer<EnvironmentAttribute, Object> setter, String path, Object value) {
        for (EnvironmentAttribute<?> attribute : EnvironmentAttribute.values()) {
            if (attribute.key().value().equals(path)) {
                setter.accept(attribute, value);
                return;
            }
        }
    }
}
