package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

final class Params {

    private Params() {
    }

    static String str(JsonObject params, String key, String def) {
        if (params == null) {
            return def;
        }
        JsonElement el = params.get(key);
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            return el.getAsString();
        } catch (Exception e) {
            return def;
        }
    }

    static double dbl(JsonObject params, String key, double def) {
        String raw = str(params, key, null);
        if (raw == null || raw.isBlank()) {
            return def;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    static int intg(JsonObject params, String key, int def) {
        return (int) Math.round(dbl(params, key, def));
    }

    static boolean bool(JsonObject params, String key, boolean def) {
        String raw = str(params, key, null);
        if (raw == null || raw.isBlank()) {
            return def;
        }
        return Boolean.parseBoolean(raw.trim());
    }
}
