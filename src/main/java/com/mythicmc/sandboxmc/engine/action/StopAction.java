package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.StopSignal;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Unwinds through enclosing if/repeat/foreach to the behaviour; inside a called function it ends only that
 * function.
 */
public final class StopAction implements ActionType {

    @Override
    public String id() {
        return "stop";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.stop-action.name");
    }

    @Override
    public Material icon() {
        return Material.BARRIER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        throw StopSignal.INSTANCE;
    }
}
