package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/** Only records the intent; the NPC's next tick does the A* under the global budget (see NpcNav). */
public final class NpcWalkToAction implements ActionType {

    @Override
    public String id() {
        return "npc_walk_to";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.npc-walk-to-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.LEATHER_BOOTS;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.enom("target", Strings.text("engine.action.npc-walk-to-action.param.target"),
                        "point", List.of("point", "player")),
                ParamSpec.dbl("x", Strings.text("engine.action.npc-walk-to-action.param.x"), 0.0)
                        .coord(ParamSpec.Coord.STAND_X),
                ParamSpec.dbl("y", Strings.text("engine.action.npc-walk-to-action.param.y"), 64.0)
                        .coord(ParamSpec.Coord.STAND_Y),
                ParamSpec.dbl("z", Strings.text("engine.action.npc-walk-to-action.param.z"), 0.0)
                        .coord(ParamSpec.Coord.STAND_Z),
                ParamSpec.bool("follow", Strings.text("engine.action.npc-walk-to-action.param.follow"), false),
                ParamSpec.dbl("speed", Strings.text("engine.action.npc-walk-to-action.param.speed"), 1.0),
                ParamSpec.dbl("stop_distance",
                        Strings.text("engine.action.npc-walk-to-action.param.stop-distance"), 1.5));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        if (!(ctx.data("npc") instanceof Npc npc)) {
            return;
        }
        double speed = Params.dbl(params, "speed", 1.0);
        double stopDistance = Params.dbl(params, "stop_distance", 1.5);
        if ("player".equals(Params.str(params, "target", "point"))) {
            Player player = ctx.player();
            if (player == null) {
                return; // a global fire (interval, on_spawn) has nobody to walk to
            }
            npc.nav().walkTo(player, Params.bool(params, "follow", false), speed, stopDistance);
            return;
        }
        npc.nav().walkTo(new Pos(
                Params.dbl(params, "x", 0.0),
                Params.dbl(params, "y", 64.0),
                Params.dbl(params, "z", 0.0)), speed, stopDistance);
    }
}
