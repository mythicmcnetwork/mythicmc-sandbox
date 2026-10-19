package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;

final class Params {

    private Params() {
    }

    static String str(JsonObject o, String key, String def) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : def;
    }

    static double dbl(JsonObject o, String key, double def) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsDouble() : def;
    }

    static int intg(JsonObject o, String key, int def) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : def;
    }

    static boolean bool(JsonObject o, String key, boolean def) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return def;
        }
        try {
            return Boolean.parseBoolean(o.get(key).getAsString().trim());
        } catch (Exception e) {
            return def;
        }
    }
}
