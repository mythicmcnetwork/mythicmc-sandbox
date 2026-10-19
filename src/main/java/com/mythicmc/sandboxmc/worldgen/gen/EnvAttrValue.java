package com.mythicmc.sandboxmc.worldgen.gen;

/**
 * Tagged union so the ~45 effects store in one Gson shape. kind picks the field: rgb is packed 0xRRGGBB, argb
 * 0xAARRGGBB, float is f, bool is b, int is i, raw is opaque and not interpreted.
 */
public final class EnvAttrValue {

    public String kind = "raw";
    public int rgb;
    public float f;
    public boolean b;
    public int i;
    public String raw = "";

    public EnvAttrValue() {
    }

    public static EnvAttrValue rgb(int packed) {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = "rgb";
        v.rgb = packed;
        return v;
    }

    public static EnvAttrValue argb(int packed) {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = "argb";
        v.rgb = packed;
        return v;
    }

    public static EnvAttrValue ofFloat(float value) {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = "float";
        v.f = value;
        return v;
    }

    public static EnvAttrValue ofBool(boolean value) {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = "bool";
        v.b = value;
        return v;
    }

    public static EnvAttrValue ofInt(int value) {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = "int";
        v.i = value;
        return v;
    }

    public EnvAttrValue copy() {
        EnvAttrValue v = new EnvAttrValue();
        v.kind = kind;
        v.rgb = rgb;
        v.f = f;
        v.b = b;
        v.i = i;
        v.raw = raw;
        return v;
    }

    public String token() {
        return kind + ":" + rgb + ":" + f + ":" + b + ":" + i + ":" + raw;
    }
}
