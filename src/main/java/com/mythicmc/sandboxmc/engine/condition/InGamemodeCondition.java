package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class InGamemodeCondition implements ConditionType {

    private static final List<String> MODES =
            List.of("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR");

    @Override
    public String id() {
        return "in_gamemode";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.in-gamemode-condition.name");
    }

    @Override
    public Material icon() {
        return Material.COMMAND_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.enom("mode",
                Strings.text("engine.condition.in-gamemode-condition.param.mode"), "SURVIVAL", MODES));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        GameMode wanted;
        try {
            wanted = GameMode.valueOf(Params.str(params, "mode", "SURVIVAL"));
        } catch (IllegalArgumentException e) {
            return false;
        }
        return player.getGameMode() == wanted;
    }
}
