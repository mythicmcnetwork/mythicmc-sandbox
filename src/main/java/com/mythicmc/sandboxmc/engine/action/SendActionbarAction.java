package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SendActionbarAction implements ActionType {

    @Override
    public String id() {
        return "send_actionbar";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.send-actionbar-action.name");
    }

    @Override
    public Material icon() {
        return Material.NAME_TAG;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.text("text", Strings.text("engine.action.send-actionbar-action.param.text"),
                Strings.text("engine.action.send-actionbar-action.param.text-default")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Component message = ctx.render(Params.str(params, "text", ""));
        if (message != null) {
            player.sendActionBar(message);
        }
    }
}
