package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Context is re-aimed at each target; variables are copied into each run, not shared back. A stop in the
 * body ends the whole loop. scope radius counts players around the acting one and needs one.
 */
public final class ForEachPlayerAction extends Action {

    public ForEachPlayerAction() {
        super("foreach_player", "for-each-player-action.display-name", Material.PLAYER_HEAD, () -> List.of(
                ParamSpec.enom("scope", label("for-each-player-action.param.scope"), "world", List.of("world", "radius")),
                ParamSpec.intg("radius", label("for-each-player-action.param.radius"), 10),
                ParamSpec.actions("body", label("for-each-player-action.param.body"))), instance((ctx, instance, p) -> {
            List<ActionInstance> body = NestedList.readActions(p, "body");
            boolean radius = "radius".equalsIgnoreCase(Params.str(p, "scope", "world"));
            Player origin = ctx.player();
            if (body.isEmpty() || radius && origin == null) {
                return;
            }
            double r = radius ? Math.max(0, Params.dbl(p, "radius", 10)) : 0;
            List<Player> targets = instance.getPlayers().stream()
                    .filter(t -> !radius || t.getPosition().distanceSquared(origin.getPosition()) <= r * r)
                    .toList();
            for (Player target : targets) {
                // withForeachTarget (not withPlayer) marks a bystander so persistent-state actions skip them.
                ctx.engine().runNested(body, ctx.withForeachTarget(target));
            }
        }));
    }
}
