package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

public interface ConditionType extends EngineType {

    boolean test(ActionContext ctx, JsonObject params);
}
