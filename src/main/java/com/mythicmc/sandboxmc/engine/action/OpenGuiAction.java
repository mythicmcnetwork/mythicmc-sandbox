package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class OpenGuiAction implements ActionType {

    @Override
    public String id() {
        return "open_gui";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.open-gui-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.CHEST;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.gui("gui", Strings.text("engine.action.open-gui-action.param.gui")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        String id = Params.str(params, "gui", "").trim();
        if (id.isEmpty()) {
            return;
        }
        ctx.gui().open(player, ctx.house(), id, ctx);
    }
}
