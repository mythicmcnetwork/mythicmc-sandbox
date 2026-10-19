package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.color.AlphaColor;
import net.minestom.server.color.Color;
import net.minestom.server.world.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class EnvAttrsTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void resolvesEachKind() {
        assertInstanceOf(Color.class, EnvAttrs.resolve(EnvAttrValue.rgb(0x336699)));
        assertInstanceOf(AlphaColor.class, EnvAttrs.resolve(EnvAttrValue.argb(0x80336699)));
        assertInstanceOf(Float.class, EnvAttrs.resolve(EnvAttrValue.ofFloat(0.5f)));
        assertInstanceOf(Boolean.class, EnvAttrs.resolve(EnvAttrValue.ofBool(true)));
        assertInstanceOf(Integer.class, EnvAttrs.resolve(EnvAttrValue.ofInt(7)));
        assertNull(EnvAttrs.resolve(new EnvAttrValue()), "raw kind resolves to null and is skipped");
        assertNull(EnvAttrs.resolve(null));
    }

    @Test
    void applyingAStyleWithAttributesDoesNotThrow() {
        BiomeStyle style = BiomeStyle.vanillaDefault();
        style.attributes.put("water_color", EnvAttrValue.rgb(0x3F76E4));
        style.attributes.put("sky_light_level", EnvAttrValue.ofFloat(0.8f));
        assertDoesNotThrow(() -> {
            Biome.Builder builder = Biome.builder();
            EnvAttrs.applyToBiome(builder, style);
            builder.build();
        });
    }

    @Test
    void unknownAttributeKeyIsSkipped() {
        Map<String, EnvAttrValue> attributes = new LinkedHashMap<>();
        attributes.put("definitely_not_a_real_attribute", EnvAttrValue.rgb(0xFFFFFF));
        attributes.put("sky_color", EnvAttrValue.rgb(0x101010));
        assertDoesNotThrow(() -> {
            Biome.Builder builder = Biome.builder();
            EnvAttrs.applyAttributes(builder, attributes);
            builder.build();
        });
    }
}
