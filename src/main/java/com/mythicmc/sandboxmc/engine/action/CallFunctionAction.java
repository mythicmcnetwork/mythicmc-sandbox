package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

public final class CallFunctionAction implements ActionType {

    @Override
    public String id() {
        return "call_function";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.call-function-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.WRITABLE_BOOK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.function("name", Strings.text("engine.action.call-function-action.param.name")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        String name = Params.str(params, "name", "").trim();
        if (name.isEmpty()) {
            return;
        }
        ctx.functions().run(ctx.house(), name, ctx);
    }
}
