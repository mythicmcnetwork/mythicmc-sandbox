package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.ArrayList;
import java.util.List;

public final class SurfaceRuleSet {

    public String bedrockBlock = "minecraft:bedrock";
    public int bedrockRoughness = 0;
    public String deepslateBlock = "minecraft:deepslate";
    public int deepslateBelowY = 0;
    public List<SurfaceRule> rules = new ArrayList<>();

    public SurfaceRuleSet() {
    }

    public SurfaceRuleSet copy() {
        SurfaceRuleSet s = new SurfaceRuleSet();
        s.bedrockBlock = bedrockBlock;
        s.bedrockRoughness = bedrockRoughness;
        s.deepslateBlock = deepslateBlock;
        s.deepslateBelowY = deepslateBelowY;
        for (SurfaceRule r : rules) {
            s.rules.add(r == null ? null : r.copy());
        }
        return s;
    }
}
