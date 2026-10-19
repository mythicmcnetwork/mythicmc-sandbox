package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

public final class TriggerInstance {

    public String typeId;
    public JsonObject params = new JsonObject();

    public TriggerInstance() {
    }

    public TriggerInstance(String typeId, JsonObject params) {
        this.typeId = typeId;
        this.params = params != null ? params : new JsonObject();
    }
}
