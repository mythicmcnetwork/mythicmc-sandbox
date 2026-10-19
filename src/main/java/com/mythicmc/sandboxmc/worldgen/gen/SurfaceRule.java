package com.mythicmc.sandboxmc.worldgen.gen;

public final class SurfaceRule {

    public String conditionKind = "y_above";
    public double a = 0.0;
    public String biomeId = "";
    public String resultBlock = "minecraft:stone";

    public SurfaceRule() {
    }

    public SurfaceRule copy() {
        SurfaceRule r = new SurfaceRule();
        r.conditionKind = conditionKind;
        r.a = a;
        r.biomeId = biomeId;
        r.resultBlock = resultBlock;
        return r;
    }
}
