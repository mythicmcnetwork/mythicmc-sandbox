package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

public final class ActionInstance {

    public String typeId;
    public JsonObject params = new JsonObject();

    public ActionInstance() {
    }

    public ActionInstance(String typeId, JsonObject params) {
        this.typeId = typeId;
        this.params = params != null ? params : new JsonObject();
    }
}
