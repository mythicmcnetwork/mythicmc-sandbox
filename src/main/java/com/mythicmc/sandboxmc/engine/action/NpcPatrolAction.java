package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.nav.NpcNav;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Route is "x,y,z; x,y,z; ..." and goes through the placeholder pass. loop walks 1-2-3-1-2-3, off ping-
 * pongs. Fewer than two waypoints is ignored (use npc_walk_to).
 */
public final class NpcPatrolAction implements ActionType {

    @Override
    public String id() {
        return "npc_patrol";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.npc-patrol-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.OAK_SIGN;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("route", Strings.text("engine.action.npc-patrol-action.param.route"), ""),
                ParamSpec.bool("loop", Strings.text("engine.action.npc-patrol-action.param.loop"), true),
                ParamSpec.dbl("speed", Strings.text("engine.action.npc-patrol-action.param.speed"), 1.0));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        if (!(ctx.data("npc") instanceof Npc npc)) {
            return;
        }
        List<Pos> route = NpcNav.parseRoute(ctx.resolve(Params.str(params, "route", "")));
        npc.nav().patrol(route, !Params.bool(params, "loop", true), Params.dbl(params, "speed", 1.0));
    }
}
