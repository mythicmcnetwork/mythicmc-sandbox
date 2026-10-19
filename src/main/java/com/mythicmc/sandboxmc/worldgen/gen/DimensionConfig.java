package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.LinkedHashMap;
import java.util.Map;

/** Y bounds must stay multiples of 16 with minY + height <= 2032 (Minestom constraint). */
public final class DimensionConfig {

    public int minY = -64;
    public int height = 384;
    public int logicalHeight = 384;
    public double coordinateScale = 1.0;
    public boolean skylight = true;
    public boolean ceiling = false;
    public float ambientLight = 0.0f;
    public int monsterSpawnLightLevel = 7;
    public String infiniburn = "#minecraft:infiniburn_overworld";
    public boolean fixedTime = false;
    public long fixedTimeTicks = 6000L;
    public String skybox = "OVERWORLD";
    public Map<String, EnvAttrValue> attributes = new LinkedHashMap<>();

    public DimensionConfig() {
    }

    public int maxY() {
        return minY + height;
    }

    public DimensionConfig copy() {
        DimensionConfig d = new DimensionConfig();
        d.minY = minY;
        d.height = height;
        d.logicalHeight = logicalHeight;
        d.coordinateScale = coordinateScale;
        d.skylight = skylight;
        d.ceiling = ceiling;
        d.ambientLight = ambientLight;
        d.monsterSpawnLightLevel = monsterSpawnLightLevel;
        d.infiniburn = infiniburn;
        d.fixedTime = fixedTime;
        d.fixedTimeTicks = fixedTimeTicks;
        d.skybox = skybox;
        if (attributes != null) {
            attributes.forEach((k, v) -> d.attributes.put(k, v == null ? null : v.copy()));
        }
        return d;
    }

    public String token() {
        StringBuilder sb = new StringBuilder();
        sb.append(minY).append(',').append(height).append(',').append(logicalHeight).append(',')
                .append(coordinateScale).append(',').append(skylight).append(',').append(ceiling)
                .append(',').append(ambientLight).append(',').append(monsterSpawnLightLevel).append(',')
                .append(infiniburn).append(',').append(fixedTime).append(',').append(fixedTimeTicks)
                .append(',').append(skybox);
        if (attributes != null) {
            attributes.forEach((k, v) -> sb.append('|').append(k).append('=')
                    .append(v == null ? "null" : v.token()));
        }
        return sb.toString();
    }
}
