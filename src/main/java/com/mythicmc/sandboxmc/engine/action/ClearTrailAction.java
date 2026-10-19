package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public final class ClearTrailAction implements ActionType {

    @Override
    public String id() {
        return "clear_trail";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.clear-trail-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.BARRIER;
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        ctx.particles().clearTrail(player.getUuid());
    }
}
