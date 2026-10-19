package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class TeleportAction implements ActionType {

    @Override
    public String id() {
        return "teleport";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.teleport-action.name");
    }

    @Override
    public Material icon() {
        return Material.ENDER_PEARL;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.dbl("x", Strings.text("engine.action.teleport-action.param.x"), 0.0)
                        .coord(ParamSpec.Coord.STAND_X),
                ParamSpec.dbl("y", Strings.text("engine.action.teleport-action.param.y"), 64.0)
                        .coord(ParamSpec.Coord.STAND_Y),
                ParamSpec.dbl("z", Strings.text("engine.action.teleport-action.param.z"), 0.0)
                        .coord(ParamSpec.Coord.STAND_Z),
                ParamSpec.dbl("yaw", Strings.text("engine.action.teleport-action.param.yaw"), 0.0),
                ParamSpec.dbl("pitch", Strings.text("engine.action.teleport-action.param.pitch"), 0.0));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Pos target = new Pos(
                Params.dbl(params, "x", 0.0),
                Params.dbl(params, "y", 64.0),
                Params.dbl(params, "z", 0.0),
                (float) Params.dbl(params, "yaw", 0.0),
                (float) Params.dbl(params, "pitch", 0.0));
        player.teleport(target);
    }
}
