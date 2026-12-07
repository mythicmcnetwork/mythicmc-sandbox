package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.ArrayList;
import java.util.List;

public final class SurfaceRuleSet {

    public String bedrockBlock = "minecraft:bedrock";
    public int bedrockRoughness = 0;
    public String deepslateBlock = "minecraft:deepslate";
    public int deepslateBelowY = 0;
    public List<SurfaceRule> rules = new ArrayList<>();
}
