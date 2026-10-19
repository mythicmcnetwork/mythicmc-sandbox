package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.trigger.CommandBehaviourRuntime;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs only this sandbox's custom commands, and only as the owner: a registered server command from a
 * script would let a Scripting member make the owner run /invite, /restart or /admin. Shares the fire's
 * budget, so a self-calling command stops at the step cap.
 */
public final class RunCommandPlayerAction implements ActionType {

    private static final Logger LOGGER = LoggerFactory.getLogger(RunCommandPlayerAction.class);

    @Override
    public String id() {
        return "run_command_player";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.run-command-player-action.name");
    }

    @Override
    public Material icon() {
        return Material.COMMAND_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.str("command",
                Strings.text("engine.action.run-command-player-action.param.command"), "menu"));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        // Owner-only, never a bystander or visiting staff (privilege escalation). A shared world has no
        // owner.
        House house = ctx.house();
        if (house == null || !house.owner().equals(player.getUuid())) {
            return;
        }
        String command = strip(ctx.resolve(Params.str(params, "command", "")));
        if (command.isEmpty()) {
            return;
        }
        String word = command.split("\\s+", 2)[0].toLowerCase();
        if (MinecraftServer.getCommandManager().commandExists(word)
                || !CommandBehaviourRuntime.runInside(ctx, command)) {
            // Tell the owner who wired this why nothing happened.
            com.mythicmc.sandboxmc.text.Msg.cant(player, Strings.text("engine.action.run-command-player-action.refused",
                    "command", com.mythicmc.sandboxmc.core.gui.support.MiniText.escape(word)));
            LOGGER.info("run_command_player refused /{} in house {}#{}: not a custom command of this sandbox",
                    word, house.owner(), house.slot());
        }
    }

    private static String strip(String command) {
        String trimmed = command.trim();
        return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
    }
}
