package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.customcommand.CommandBehaviourStore;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerCommandEvent;

/**
 * Real registered commands always win, so a house can only bind a command the server doesn't own. A
 * matched custom command cancels the event to suppress "unknown command". The full command text rides the
 * context under "command".
 */
public final class CommandBehaviourRuntime {

    private static Engine engine;
    private static HouseManager houses;
    private static CommandBehaviourStore store;

    public static void init(Engine engine, HouseManager houses, CommandBehaviourStore store) {
        CommandBehaviourRuntime.engine = engine;
        CommandBehaviourRuntime.houses = houses;
        CommandBehaviourRuntime.store = store;
    }

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerCommandEvent.class, event -> {
            if (engine == null || houses == null || store == null) {
                return;
            }
            Player player = event.getPlayer();
            String raw = event.getCommand().trim();
            if (raw.isEmpty()) {
                return;
            }
            String word = raw.split("\\s+", 2)[0].toLowerCase();
            if (MinecraftServer.getCommandManager().commandExists(word)) {
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                return; // outside a house (a shared world) - custom commands are house-scoped
            }
            Behaviour behaviour = store.get(house, word);
            if (behaviour == null) {
                return;
            }
            // No real command behind it: cancel to suppress "unknown command".
            event.setCancelled(true);
            ActionContext ctx = engine.context(player, player.getInstance()).withData("command", raw);
            if (engine.testAll(behaviour.conditions, ctx, behaviour.match)) {
                engine.run(behaviour.onPass, ctx);
            } else {
                engine.run(behaviour.onFail, ctx);
            }
        });
    }

    /** Runs inside an existing fire, sharing its budget. False when the house binds no such command. */
    public static boolean runInside(ActionContext ctx, String raw) {
        House house = ctx.house();
        if (engine == null || store == null || house == null || raw.isEmpty()) {
            return false;
        }
        Behaviour behaviour = store.get(house, raw.split("\\s+", 2)[0].toLowerCase());
        if (behaviour == null) {
            return false;
        }
        ActionContext inner = ctx.withData("command", raw);
        engine.runFunction(engine.testAll(behaviour.conditions, inner, behaviour.match)
                ? behaviour.onPass : behaviour.onFail, inner);
        return true;
    }

    private CommandBehaviourRuntime() {
    }
}
