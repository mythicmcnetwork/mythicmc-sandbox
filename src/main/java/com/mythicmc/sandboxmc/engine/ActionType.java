package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

public interface ActionType extends EngineType {

    void execute(ActionContext ctx, JsonObject params);
}
