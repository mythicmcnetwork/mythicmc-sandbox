package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Centre defaults to where the NPC stands when the action runs. Runs until another movement action replaces
 * it.
 */
public final class NpcWanderAction implements ActionType {

    @Override
    public String id() {
        return "npc_wander";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.npc-wander-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.GRASS_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.dbl("radius", Strings.text("engine.action.npc-wander-action.param.radius"), 8.0),
                ParamSpec.bool("here", Strings.text("engine.action.npc-wander-action.param.here"), true),
                ParamSpec.dbl("x", Strings.text("engine.action.npc-wander-action.param.x"), 0.0)
                        .coord(ParamSpec.Coord.STAND_X),
                ParamSpec.dbl("y", Strings.text("engine.action.npc-wander-action.param.y"), 64.0)
                        .coord(ParamSpec.Coord.STAND_Y),
                ParamSpec.dbl("z", Strings.text("engine.action.npc-wander-action.param.z"), 0.0)
                        .coord(ParamSpec.Coord.STAND_Z),
                ParamSpec.dbl("speed", Strings.text("engine.action.npc-wander-action.param.speed"), 0.6));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        if (!(ctx.data("npc") instanceof Npc npc)) {
            return;
        }
        Pos centre = Params.bool(params, "here", true)
                ? npc.groundPosition()
                : new Pos(Params.dbl(params, "x", 0.0),
                        Params.dbl(params, "y", 64.0),
                        Params.dbl(params, "z", 0.0));
        npc.nav().wander(centre, Params.dbl(params, "radius", 8.0), Params.dbl(params, "speed", 0.6));
    }
}
