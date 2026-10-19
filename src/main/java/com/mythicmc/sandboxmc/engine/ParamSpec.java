package com.mythicmc.sandboxmc.engine;

import java.util.List;

public record ParamSpec(String key, String label, ParamType type, String def, List<String> enumValues, Coord coord) {

    /**
     * What a coordinate param fills from the Build Mode selection on shift-click (ParamListMenu). BLOCK is the first
     * corner itself, STAND is standing on top of it (block centre, one up), MIN_Y / MAX_Y are the selection's Y span.
     */
    public enum Coord { BLOCK_X, BLOCK_Y, BLOCK_Z, STAND_X, STAND_Y, STAND_Z, MIN_Y, MAX_Y }

    public ParamSpec(String key, String label, ParamType type, String def, List<String> enumValues) {
        this(key, label, type, def, enumValues, null);
    }

    public ParamSpec coord(Coord c) {
        return new ParamSpec(key, label, type, def, enumValues, c);
    }

    public static ParamSpec str(String key, String label, String def) {
        return new ParamSpec(key, label, ParamType.STRING, def, List.of());
    }

    public static ParamSpec text(String key, String label, String def) {
        return new ParamSpec(key, label, ParamType.TEXT, def, List.of());
    }

    public static ParamSpec expr(String key, String label, String def) {
        return new ParamSpec(key, label, ParamType.EXPRESSION, def, List.of());
    }

    public static ParamSpec intg(String key, String label, long def) {
        return new ParamSpec(key, label, ParamType.INT, Long.toString(def), List.of());
    }

    public static ParamSpec dbl(String key, String label, double def) {
        return new ParamSpec(key, label, ParamType.DOUBLE, Double.toString(def), List.of());
    }

    public static ParamSpec bool(String key, String label, boolean def) {
        return new ParamSpec(key, label, ParamType.BOOLEAN, Boolean.toString(def), List.of());
    }

    public static ParamSpec material(String key, String label, String def) {
        return new ParamSpec(key, label, ParamType.MATERIAL, def, List.of());
    }

    public static ParamSpec enom(String key, String label, String def, List<String> values) {
        return new ParamSpec(key, label, ParamType.ENUM, def, List.copyOf(values));
    }

    public static ParamSpec stat(String key, String label) {
        return new ParamSpec(key, label, ParamType.STAT_KEY, "", List.of());
    }

    public static ParamSpec dialogue(String key, String label) {
        return new ParamSpec(key, label, ParamType.DIALOGUE, "", List.of());
    }

    public static ParamSpec function(String key, String label) {
        return new ParamSpec(key, label, ParamType.FUNCTION, "", List.of());
    }

    public static ParamSpec gui(String key, String label) {
        return new ParamSpec(key, label, ParamType.GUI, "", List.of());
    }

    public static ParamSpec cinematic(String key, String label) {
        return new ParamSpec(key, label, ParamType.CINEMATIC, "", List.of());
    }

    public static ParamSpec particle(String key, String label) {
        return new ParamSpec(key, label, ParamType.PARTICLE, "", List.of());
    }

    public static ParamSpec sound(String key, String label) {
        return new ParamSpec(key, label, ParamType.SOUND, "", List.of());
    }

    public static ParamSpec actions(String key, String label) {
        return new ParamSpec(key, label, ParamType.ACTION_LIST, "", List.of());
    }

    public static ParamSpec conditions(String key, String label) {
        return new ParamSpec(key, label, ParamType.CONDITION_LIST, "", List.of());
    }
}
