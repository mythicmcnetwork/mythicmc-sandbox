package com.mythicmc.sandboxmc.scoreboard;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;

import java.util.ArrayList;
import java.util.List;

/**
 * Translates a board between a line list and engine actions (a seeded function of set_scoreboard_title / set_scoreboard_line).
 * {@link #read} only answers for the plain shape written here (optional title, then lines 1..n in order); anything else returns null so the editor steps aside to /functions.
 */
public final class BoardScript {

    public static final String TITLE_ACTION = "set_scoreboard_title";
    public static final String LINE_ACTION = "set_scoreboard_line";

    private static final String SANDBOX = "sandbox";

    public record Simple(String title, List<String> lines) {

        public Simple {
            lines = List.copyOf(lines);
        }
    }

    private BoardScript() {
    }

    public static List<ActionInstance> body(String title, List<String> lines) {
        List<ActionInstance> body = new ArrayList<>(lines.size() + 1);
        JsonObject titleParams = new JsonObject();
        titleParams.addProperty("scope", SANDBOX);
        titleParams.addProperty("title", title == null ? "" : title);
        body.add(new ActionInstance(TITLE_ACTION, titleParams));
        for (int i = 0; i < lines.size() && i < ScoreboardConfig.MAX_LINES; i++) {
            JsonObject params = new JsonObject();
            params.addProperty("scope", SANDBOX);
            params.addProperty("line", i + 1);
            params.addProperty("text", lines.get(i));
            body.add(new ActionInstance(LINE_ACTION, params));
        }
        return body;
    }

    public static Simple read(List<ActionInstance> body) {
        if (body == null) {
            return null;
        }
        String title = "";
        List<String> lines = new ArrayList<>();
        boolean seenTitle = false;
        for (ActionInstance action : body) {
            if (action == null || action.typeId == null) {
                return null;
            }
            JsonObject params = action.params;
            if (!SANDBOX.equalsIgnoreCase(str(params, "scope"))) {
                return null; // a per-player line: scripted, not a flat board
            }
            switch (action.typeId) {
                case TITLE_ACTION -> {
                    if (seenTitle || !lines.isEmpty()) {
                        return null;
                    }
                    seenTitle = true;
                    title = str(params, "title");
                }
                case LINE_ACTION -> {
                    if (intg(params, "line") != lines.size() + 1) {
                        return null;
                    }
                    lines.add(str(params, "text"));
                }
                default -> {
                    return null;
                }
            }
        }
        return new Simple(title, lines);
    }

    private static String str(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static int intg(JsonObject o, String key) {
        try {
            return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : -1;
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
