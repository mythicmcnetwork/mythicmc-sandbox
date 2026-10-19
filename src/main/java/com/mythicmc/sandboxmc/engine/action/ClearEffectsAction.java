package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public final class ClearEffectsAction implements ActionType {

    @Override
    public String id() {
        return "clear_effects";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.clear-effects-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.MILK_BUCKET;
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        player.clearEffects();
    }
}
