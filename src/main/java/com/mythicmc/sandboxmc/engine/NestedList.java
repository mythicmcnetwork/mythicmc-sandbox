package com.mythicmc.sandboxmc.engine;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Nested action/condition lists live as a JSON array under a key of a control-flow action's params.
 */
public final class NestedList {

    private static final Gson GSON = new Gson();
    private static final Type ACTIONS = new TypeToken<List<ActionInstance>>() { }.getType();
    private static final Type CONDITIONS = new TypeToken<List<ConditionInstance>>() { }.getType();

    private NestedList() {
    }

    public static List<ActionInstance> readActions(JsonObject params, String key) {
        if (params == null || !params.has(key) || !params.get(key).isJsonArray()) {
            return new ArrayList<>();
        }
        List<ActionInstance> list = GSON.fromJson(params.get(key), ACTIONS);
        return list != null ? list : new ArrayList<>();
    }

    public static void writeActions(JsonObject params, String key, List<ActionInstance> list) {
        params.add(key, list == null ? new JsonArray() : GSON.toJsonTree(list, ACTIONS));
    }

    public static List<ConditionInstance> readConditions(JsonObject params, String key) {
        if (params == null || !params.has(key) || !params.get(key).isJsonArray()) {
            return new ArrayList<>();
        }
        List<ConditionInstance> list = GSON.fromJson(params.get(key), CONDITIONS);
        return list != null ? list : new ArrayList<>();
    }

    public static void writeConditions(JsonObject params, String key, List<ConditionInstance> list) {
        params.add(key, list == null ? new JsonArray() : GSON.toJsonTree(list, CONDITIONS));
    }
}
