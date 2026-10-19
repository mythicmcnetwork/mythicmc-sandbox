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

public final class SendMessageAction implements ActionType {

    @Override
    public String id() {
        return "send_message";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.send-message-action.name");
    }

    @Override
    public Material icon() {
        return Material.PAPER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.text("text", Strings.text("engine.action.send-message-action.param.text"),
                Strings.text("engine.action.send-message-action.param.text-default")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Component message = ctx.render(Params.str(params, "text", ""));
        if (message != null) {
            player.sendMessage(message);
        }
    }
}
