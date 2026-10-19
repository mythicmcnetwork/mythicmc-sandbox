package com.mythicmc.sandboxmc.sound;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;

import java.util.List;

/**
 * Bridges a {@link Tune} to and from an {@link ActionInstance} so a Studio tune lives as a one-action preset. Unlike the particle
 * studio's inert tag, {@link #TYPE} ({@code "play_tune"}) is a real runnable action ({@code PlayTuneAction}), so a saved tune also plays
 * when pasted into a behaviour. The tune rides in the params as a {@code notes} array of {@code sound}, {@code volume}, {@code pitch},
 * {@code delay} objects, which deep-copies so a pasted tune never shares state with its source.
 */
public final class TuneActions {

    public static final String TYPE = "play_tune";

    private TuneActions() {
    }

    public static ActionInstance toAction(Tune tune) {
        return new ActionInstance(TYPE, toParams(tune));
    }

    public static Tune fromAction(ActionInstance action) {
        return fromParams(action == null ? null : action.params);
    }

    public static JsonObject toParams(Tune tune) {
        JsonObject params = new JsonObject();
        writeParams(params, tune);
        return params;
    }

    public static void writeParams(JsonObject target, Tune tune) {
        JsonArray notes = new JsonArray();
        if (tune != null) {
            for (TuneStep step : tune.steps) {
                JsonObject note = new JsonObject();
                note.addProperty("sound", step.sound);
                note.addProperty("source", step.source);
                note.addProperty("volume", step.volume);
                note.addProperty("pitch", step.pitch);
                note.addProperty("delay", step.delay);
                notes.add(note);
            }
        }
        target.add("notes", notes);
        // The notes array defines the tune; drop legacy top-level single-sound keys so the two forms can't disagree.
        target.remove("sound");
        target.remove("source");
        target.remove("volume");
        target.remove("pitch");
    }

    /**
     * The tune in a params object: its {@code notes} array, else a legacy single-sound form (old play_sound) read as a
     * one-note tune. Skips bad notes.
     */
    public static Tune fromParams(JsonObject params) {
        Tune tune = new Tune();
        if (params == null) {
            return tune;
        }
        if (!params.has("notes") || !params.get("notes").isJsonArray()) {
            if (params.has("sound") && !params.get("sound").isJsonNull()) {
                tune.steps.add(SoundParams.read(params));
            }
            return tune;
        }
        for (var element : params.getAsJsonArray("notes")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject note = element.getAsJsonObject();
            TuneStep step = new TuneStep();
            if (has(note, "sound")) {
                step.sound = note.get("sound").getAsString();
            }
            if (has(note, "source")) {
                step.source = note.get("source").getAsString();
            }
            if (note.has("volume")) {
                step.volume = (float) note.get("volume").getAsDouble();
            }
            if (note.has("pitch")) {
                step.pitch = (float) note.get("pitch").getAsDouble();
            }
            if (note.has("delay")) {
                step.delay = note.get("delay").getAsInt();
            }
            tune.steps.add(step);
        }
        return tune;
    }

    public static boolean isTunePreset(List<ActionInstance> body) {
        return body != null && body.size() == 1 && body.get(0) != null && TYPE.equals(body.get(0).typeId);
    }

    private static boolean has(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() && !o.get(key).getAsString().isBlank();
    }
}
