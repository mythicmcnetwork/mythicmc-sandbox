package com.mythicmc.sandboxmc.sound;

import com.google.gson.JsonObject;

/**
 * Reads and writes a single sound's fields (sound, source, volume, pitch) on an action's params object, so a SOUND
 * param round-trips through a {@link TuneStep}.
 */
public final class SoundParams {

    private SoundParams() {
    }

    public static TuneStep read(JsonObject params) {
        TuneStep step = new TuneStep();
        if (params == null) {
            return step;
        }
        if (has(params, "sound")) {
            step.sound = params.get("sound").getAsString();
        }
        if (has(params, "source")) {
            step.source = params.get("source").getAsString();
        }
        if (params.has("volume") && !params.get("volume").isJsonNull()) {
            step.volume = (float) params.get("volume").getAsDouble();
        }
        if (params.has("pitch") && !params.get("pitch").isJsonNull()) {
            step.pitch = (float) params.get("pitch").getAsDouble();
        }
        return step;
    }

    public static void write(JsonObject target, TuneStep step) {
        target.addProperty("sound", step.sound);
        target.addProperty("source", step.source);
        target.addProperty("volume", step.volume);
        target.addProperty("pitch", step.pitch);
    }

    private static boolean has(JsonObject params, String key) {
        return params.has(key) && !params.get(key).isJsonNull() && !params.get(key).getAsString().isBlank();
    }
}
