package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

public final class ConditionInstance {

    public String typeId;
    public JsonObject params = new JsonObject();
    public boolean invert;

    public ConditionInstance() {
    }

    public ConditionInstance(String typeId, JsonObject params, boolean invert) {
        this.typeId = typeId;
        this.params = params != null ? params : new JsonObject();
        this.invert = invert;
    }
}
