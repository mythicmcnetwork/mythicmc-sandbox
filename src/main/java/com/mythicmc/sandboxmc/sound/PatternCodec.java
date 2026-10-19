package com.mythicmc.sandboxmc.sound;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;

/**
 * Writes the sequencer's grid as a {@code pattern} object beside the {@code notes} of a saved {@code play_tune} action, so re-opening
 * restores the channels, steps and tempo. The engine never reads it (PlayTuneAction takes the notes only), so a stale or missing grid
 * still plays as saved and just opens in the note editor. The notes are the truth; the grid is how they were written.
 */
public final class PatternCodec {

    public static final String KEY = "pattern";

    private PatternCodec() {
    }

    public static JsonObject toJson(Pattern pattern) {
        JsonObject json = new JsonObject();
        json.addProperty("bpm", pattern.bpm);
        json.addProperty("steps", pattern.steps);

        JsonArray channels = new JsonArray();
        for (PatternChannel channel : pattern.channels) {
            JsonObject row = new JsonObject();
            row.addProperty("sound", channel.sound);
            row.addProperty("source", channel.source);
            row.addProperty("volume", channel.volume);
            row.addProperty("note", channel.note);
            if (channel.muted) {
                row.addProperty("muted", true);
            }
            // Steps as a run of 0s and 1s: short and readable in the saved file.
            StringBuilder bits = new StringBuilder(pattern.steps);
            for (int i = 0; i < pattern.steps; i++) {
                bits.append(channel.on(i) ? '1' : '0');
            }
            row.addProperty("on", bits.toString());
            channels.add(row);
        }
        json.add("channels", channels);
        return json;
    }

    /** Best effort, like every other reader here: a malformed row is skipped, not fatal. */
    public static Pattern fromJson(JsonObject json) {
        Pattern pattern = new Pattern();
        if (json == null) {
            return pattern;
        }
        if (json.has("bpm")) {
            pattern.bpm = clamp(json.get("bpm").getAsInt(), Pattern.MIN_BPM, Pattern.MAX_BPM);
        }
        if (json.has("steps")) {
            pattern.steps = clamp(json.get("steps").getAsInt(), Pattern.MIN_STEPS, Pattern.MAX_STEPS);
        }
        if (!json.has("channels") || !json.get("channels").isJsonArray()) {
            return pattern;
        }
        for (var element : json.getAsJsonArray("channels")) {
            if (!element.isJsonObject() || pattern.channels.size() >= Pattern.MAX_CHANNELS) {
                continue;
            }
            JsonObject row = element.getAsJsonObject();
            PatternChannel channel = new PatternChannel();
            if (row.has("sound")) {
                channel.sound = row.get("sound").getAsString();
            }
            if (row.has("source")) {
                channel.source = row.get("source").getAsString();
            }
            if (row.has("volume")) {
                channel.volume = (float) row.get("volume").getAsDouble();
            }
            if (row.has("note")) {
                channel.note = clamp(row.get("note").getAsInt(), 0, Notes.COUNT - 1);
            }
            channel.muted = row.has("muted") && row.get("muted").getAsBoolean();
            if (row.has("on")) {
                String bits = row.get("on").getAsString();
                for (int i = 0; i < bits.length() && i < channel.on.length; i++) {
                    channel.on[i] = bits.charAt(i) == '1';
                }
            }
            pattern.channels.add(channel);
        }
        return pattern;
    }

    public static void write(JsonObject params, Pattern pattern) {
        TuneActions.writeParams(params, pattern.compile());
        params.add(KEY, toJson(pattern));
    }

    public static ActionInstance toAction(Pattern pattern) {
        JsonObject params = new JsonObject();
        write(params, pattern);
        return new ActionInstance(TuneActions.TYPE, params);
    }

    public static Pattern read(ActionInstance action) {
        if (action == null || action.params == null || !action.params.has(KEY)
                || !action.params.get(KEY).isJsonObject()) {
            return null;
        }
        Pattern pattern = fromJson(action.params.getAsJsonObject(KEY));
        return pattern.channels.isEmpty() ? null : pattern;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
