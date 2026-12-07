package com.mythicmc.sandboxmc.sound;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;

import java.util.List;

/**
 * Bridges a {@link Tune} to and from an {@link ActionInstance}: a studio tune lives as a one-action preset of the
 * runnable {@link #TYPE} ({@code play_tune}), its params a {@code notes} array of {@code sound}, {@code source},
 * {@code volume}, {@code pitch}, {@code delay} objects.
 */
public final class TuneActions {

    public static final String TYPE = "play_tune";

    private TuneActions() {
    }

    public static ActionInstance toAction(Tune tune) {
        JsonObject params = new JsonObject();
        writeParams(params, tune);
        return new ActionInstance(TYPE, params);
    }

    public static Tune fromAction(ActionInstance action) {
        return fromParams(action == null ? null : action.params);
    }

    public static void writeParams(JsonObject target, Tune tune) {
        JsonArray notes = new JsonArray();
        for (TuneStep step : tune.steps) {
            JsonObject note = new JsonObject();
            note.addProperty("sound", step.sound);
            note.addProperty("source", step.source);
            note.addProperty("volume", step.volume);
            note.addProperty("pitch", step.pitch);
            note.addProperty("delay", step.delay);
            notes.add(note);
        }
        target.add("notes", notes);
        // The notes array defines the tune; drop legacy top-level single-sound keys so the two forms can't disagree.
        List.of("sound", "source", "volume", "pitch").forEach(target::remove);
    }

    /** The tune in {@code params}: its {@code notes}, else a legacy single-sound form (old play_sound) as one note. */
    public static Tune fromParams(JsonObject params) {
        Tune tune = new Tune();
        if (params == null) {
            return tune;
        }
        if (!params.has("notes") || !params.get("notes").isJsonArray()) {
            if (params.has("sound") && !params.get("sound").isJsonNull()) {
                tune.steps.add(readStep(params));
            }
            return tune;
        }
        for (var element : params.getAsJsonArray("notes")) {
            if (element.isJsonObject()) {
                JsonObject note = element.getAsJsonObject();
                TuneStep step = readStep(note);
                if (note.has("delay")) {
                    step.delay = note.get("delay").getAsInt();
                }
                tune.steps.add(step);
            }
        }
        return tune;
    }

    private static TuneStep readStep(JsonObject json) {
        TuneStep step = new TuneStep();
        if (hasText(json, "sound")) {
            step.sound = json.get("sound").getAsString();
        }
        if (hasText(json, "source")) {
            step.source = json.get("source").getAsString();
        }
        if (json.has("volume") && !json.get("volume").isJsonNull()) {
            step.volume = (float) json.get("volume").getAsDouble();
        }
        if (json.has("pitch") && !json.get("pitch").isJsonNull()) {
            step.pitch = (float) json.get("pitch").getAsDouble();
        }
        return step;
    }

    public static boolean isTunePreset(List<ActionInstance> body) {
        return body != null && body.size() == 1 && body.getFirst() != null && TYPE.equals(body.getFirst().typeId);
    }

    private static boolean hasText(JsonObject json, String key) {
        return json.has(key) && !json.get(key).isJsonNull() && !json.get(key).getAsString().isBlank();
    }
}
