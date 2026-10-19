package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

/** relative adds the ticks to the current time; off sets it absolutely. */
public final class SetTimeAction implements ActionType {

    @Override
    public String id() {
        return "set_time";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-time-action.name");
    }

    @Override
    public Material icon() {
        return Material.CLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.intg("ticks", Strings.text("engine.action.set-time-action.param.ticks"), 1000),
                ParamSpec.bool("relative", Strings.text("engine.action.set-time-action.param.relative"), false));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return;
        }
        long ticks = Params.intg(params, "ticks", 1000);
        instance.setTime(Params.bool(params, "relative", false) ? instance.getTime() + ticks : ticks);
    }
}
