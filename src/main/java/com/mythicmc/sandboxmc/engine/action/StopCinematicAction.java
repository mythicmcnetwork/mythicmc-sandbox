package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/** Ends the acting player's cinematic early. */
public final class StopCinematicAction implements ActionType {

    @Override
    public String id() {
        return "stop_cinematic";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.stop-cinematic-action.name");
    }

    @Override
    public Material icon() {
        return Material.MAP;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player != null) {
            ctx.cinematics().stop(player.getUuid());
        }
    }
}
