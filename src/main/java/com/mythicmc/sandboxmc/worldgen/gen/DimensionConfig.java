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

    public int maxY() {
        return minY + height;
    }
}
