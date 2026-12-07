package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.Material;
import net.minestom.server.timer.Scheduler;
import net.minestom.server.timer.TaskSchedule;

import java.util.List;

/**
 * Runs the nested list later without blocking: earlier actions run now, so run stays synchronous. The block
 * shares the original budget; stop inside it ends only that block. Player-bound work is revoked on
 * departure, even if the player returns.
 */
public final class DelayAction extends Action {

    private static final int MAX_TICKS = 20 * 60 * 60;

    public DelayAction() {
        super("delay", "delay-action.display-name", Material.CLOCK, () -> List.of(
                ParamSpec.expr("ticks", label("delay-action.param.ticks"), "20"),
                ParamSpec.actions("body", label("delay-action.param.body"))), (ctx, p) -> {
            List<ActionInstance> body = NestedList.readActions(p, "body");
            if (body.isEmpty()) {
                return;
            }
            long ticks = (long) Math.floor(ExprEval.number(Params.str(p, "ticks", "20"), ctx::resolve));
            Scheduler scheduler = ctx.player() != null ? ctx.player().scheduler()
                    : ctx.instance() != null ? ctx.instance().scheduler()
                    : MinecraftServer.getSchedulerManager();
            ActionContext continuation = ctx.deferred();
            scheduler.buildTask(() -> ctx.engine().run(body, continuation))
                    .delay(TaskSchedule.tick((int) Math.max(1, Math.min(ticks, MAX_TICKS))))
                    .schedule();
        });
    }
}
