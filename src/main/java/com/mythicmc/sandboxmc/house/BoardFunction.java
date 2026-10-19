package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.BoardService;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.scoreboard.BoardScript;
import com.mythicmc.sandboxmc.scoreboard.ScoreboardConfig;
import net.minestom.server.entity.Player;

import java.util.List;

/**
 * The sandbox's sidebar as an editable engine function, seeded once per sandbox from its saved scoreboard.json (or
 * ScoreboardConfig#example()). Nothing is converted in place; a sandbox migrates the day somebody enters.
 */
public final class BoardFunction {

    public static final String FUNCTION = "on_board";

    private BoardFunction() {
    }

    public static List<ActionInstance> defaultBody(House house) {
        ScoreboardConfig config = house.scoreboard();
        return BoardScript.body(config.title(), config.lines());
    }

    public static void onEnter(House house, Player player) {
        if (house == null || player == null) {
            return;
        }
        FunctionStore functions = SandboxServices.functionStore();
        Engine engine = SandboxServices.engine();
        if (functions == null || engine == null) {
            return;
        }
        functions.seedDefault(house, FUNCTION, () -> defaultBody(house));
        ActionContext ctx = engine.context(player, house.instance());
        ctx.functions().run(house, FUNCTION, ctx);
    }

    public static void reapply(House house) {
        Engine engine = SandboxServices.engine();
        if (house == null || engine == null) {
            return;
        }
        ActionContext ctx = engine.context(null, house.instance());
        // Board actions only set lines, never shorten the board, so clear the shared layer first or a deleted line
        // stays until restart.
        ctx.board().reset(null, house.instance().getUuid(), BoardService.Scope.SANDBOX);
        ctx.functions().run(house, FUNCTION, ctx);
    }
}
