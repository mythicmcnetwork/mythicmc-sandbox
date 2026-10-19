package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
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
public final class DelayAction implements ActionType {

    private static final int MAX_TICKS = 20 * 60 * 60;

    @Override
    public String id() {
        return "delay";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.delay-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.CLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.expr("ticks", Strings.text("engine.action.delay-action.param.ticks"), "20"),
                ParamSpec.actions("body", Strings.text("engine.action.delay-action.param.body")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        List<ActionInstance> body = NestedList.readActions(params, "body");
        if (body.isEmpty()) {
            return;
        }
        long ticks = (long) Math.floor(ExprEval.number(Params.str(params, "ticks", "20"), ctx::resolve));
        int delay = (int) Math.max(1, Math.min(ticks, MAX_TICKS));

        Scheduler scheduler = ctx.player() != null ? ctx.player().scheduler()
                : ctx.instance() != null ? ctx.instance().scheduler()
                : MinecraftServer.getSchedulerManager();
        ActionContext continuation = ctx.deferred();
        scheduler.buildTask(() -> ctx.engine().run(body, continuation))
                .delay(TaskSchedule.tick(delay))
                .schedule();
    }
}
