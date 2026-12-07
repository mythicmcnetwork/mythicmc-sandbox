package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;

/** Strict reads: a value of the wrong kind throws, so the action is logged as failed. */
final class Params {

    private Params() {
    }

    private static boolean has(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull();
    }

    static String str(JsonObject o, String key, String def) {
        return has(o, key) ? o.get(key).getAsString() : def;
    }

    static double dbl(JsonObject o, String key, double def) {
        return has(o, key) ? o.get(key).getAsDouble() : def;
    }

    static int intg(JsonObject o, String key, int def) {
        return has(o, key) ? o.get(key).getAsInt() : def;
    }

    static boolean bool(JsonObject o, String key, boolean def) {
        if (!has(o, key)) {
            return def;
        }
        try {
            return Boolean.parseBoolean(o.get(key).getAsString().trim());
        } catch (UnsupportedOperationException | IllegalStateException e) {
            return def;
        }
    }
}
