package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Lenient reads: a missing, blank or malformed value is the default, so a condition never fails on input. */
final class Params {

    private Params() {
    }

    static String str(JsonObject params, String key, String def) {
        JsonElement el = params == null ? null : params.get(key);
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            return el.getAsString();
        } catch (UnsupportedOperationException | IllegalStateException e) {
            return def;
        }
    }

    static double dbl(JsonObject params, String key, double def) {
        String raw = str(params, key, "");
        try {
            return raw.isBlank() ? def : Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    static int intg(JsonObject params, String key, int def) {
        return (int) Math.round(dbl(params, key, def));
    }

    static boolean bool(JsonObject params, String key, boolean def) {
        String raw = str(params, key, "");
        return raw.isBlank() ? def : Boolean.parseBoolean(raw.trim());
    }
}
