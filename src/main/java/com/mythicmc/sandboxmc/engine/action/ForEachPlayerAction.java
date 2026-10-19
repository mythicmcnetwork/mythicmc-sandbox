package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Context is re-aimed at each target; variables are copied into each run, not shared back. A stop in the
 * body ends the whole loop.
 */
public final class ForEachPlayerAction implements ActionType {

    private static final List<String> SCOPES = List.of("world", "radius");

    @Override
    public String id() {
        return "foreach_player";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.for-each-player-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.PLAYER_HEAD;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.enom("scope", Strings.text("engine.action.for-each-player-action.param.scope"),
                        "world", SCOPES),
                ParamSpec.intg("radius", Strings.text("engine.action.for-each-player-action.param.radius"), 10),
                ParamSpec.actions("body", Strings.text("engine.action.for-each-player-action.param.body")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return;
        }
        List<ActionInstance> body = NestedList.readActions(params, "body");
        if (body.isEmpty()) {
            return;
        }
        List<Player> targets = new ArrayList<>();
        boolean radius = "radius".equalsIgnoreCase(Params.str(params, "scope", "world"));
        if (radius) {
            Player origin = ctx.player();
            if (origin == null) {
                return;
            }
            double r = Math.max(0, Params.dbl(params, "radius", 10));
            double r2 = r * r;
            for (Player p : instance.getPlayers()) {
                if (p.getPosition().distanceSquared(origin.getPosition()) <= r2) {
                    targets.add(p);
                }
            }
        } else {
            targets.addAll(instance.getPlayers());
        }
        for (Player target : targets) {
            // withForeachTarget (not withPlayer) marks a bystander so persistent-state actions skip them.
            ctx.engine().runNested(body, ctx.withForeachTarget(target));
        }
    }
}
