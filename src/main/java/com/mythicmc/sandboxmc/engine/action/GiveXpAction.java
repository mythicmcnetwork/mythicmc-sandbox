package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class GiveXpAction implements ActionType {

    @Override
    public String id() {
        return "give_xp";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.give-xp-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.EXPERIENCE_BOTTLE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.intg("levels", Strings.text("engine.action.give-xp-action.param.levels"), 1));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        player.setLevel(Math.max(0, player.getLevel() + Params.intg(params, "levels", 1)));
    }
}
