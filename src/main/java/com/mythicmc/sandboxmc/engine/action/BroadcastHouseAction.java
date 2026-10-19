package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Placeholders resolve once against the acting player, so "%player_name% joined" reads as that actor for
 * every viewer.
 */
public final class BroadcastHouseAction implements ActionType {

    @Override
    public String id() {
        return "broadcast_house";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.broadcast-house-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.BELL;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.text("text", Strings.text("engine.action.broadcast-house-action.param.text"),
                Strings.text("engine.action.broadcast-house-action.text-default")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return;
        }
        Component message = ctx.render(Params.str(params, "text", ""));
        if (message == null) {
            return;
        }
        for (Player viewer : instance.getPlayers()) {
            viewer.sendMessage(message);
        }
    }
}
