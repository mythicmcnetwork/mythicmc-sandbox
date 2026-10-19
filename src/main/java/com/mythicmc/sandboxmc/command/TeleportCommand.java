package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.function.Predicate;

public final class TeleportCommand extends Command implements Gated {

    public TeleportCommand(Predicate<Player> mayReachPlayers, Predicate<Player> mayUseCoords) {
        super("tp", "teleport");

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.teleport-command.usage")));

        ArgumentDouble x = ArgumentType.Double("x");
        ArgumentDouble y = ArgumentType.Double("y");
        ArgumentDouble z = ArgumentType.Double("z");
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.teleport-command.player-only"));
                return;
            }
            if (!mayUseCoords.test(player)) {
                Msg.cant(player, Strings.text("command.teleport-command.not-own-sandbox-coords"));
                return;
            }
            Instance instance = player.getInstance();
            Pos current = player.getPosition();
            Pos target = new Pos(ctx.get(x), ctx.get(y), ctx.get(z), current.yaw(), current.pitch());
            if (!withinWorld(instance, target)) {
                Msg.cant(player, Strings.text("command.teleport-command.outside-sandbox"));
                return;
            }
            player.teleport(target);
            Msg.teleport(player, Strings.text("command.teleport-command.teleported-coords",
                    "x", fmt(target.x()), "y", fmt(target.y()), "z", fmt(target.z())));
        }, x, y, z);

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (!(sender instanceof Player player) || player.getInstance() == null) {
                return;
            }
            for (Player online : player.getInstance().getPlayers()) {
                if (!online.equals(player)) {
                    suggestion.addEntry(new SuggestionEntry(online.getUsername()));
                }
            }
        });
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.teleport-command.player-only"));
                return;
            }
            if (!mayReachPlayers.test(player)) {
                Msg.cant(player, Strings.text("command.teleport-command.not-own-sandbox"));
                return;
            }
            String name = ctx.get(targetArg);
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(name);
            if (target == null || target.getInstance() != player.getInstance()) {
                Msg.notFound(player, Strings.text("command.teleport-command.not-in-sandbox", "name", name));
                return;
            }
            if (target.equals(player)) {
                Msg.oops(player, Strings.text("command.teleport-command.already-there"));
                return;
            }
            player.teleport(target.getPosition());
            Msg.teleport(player, Strings.text("command.teleport-command.teleported-player",
                    "name", target.getUsername()));
        }, targetArg);
    }

    /**
     * Houses register a {@link WorldBoundsService} bound, but shared worlds only have the world border,
     * so also clamp to the border (x/z) and the dimension's y range.
     */
    private static boolean withinWorld(Instance instance, Pos target) {
        if (instance == null) {
            return false;
        }
        if (!WorldBoundsService.allows(instance, target)) {
            return false;
        }
        if (!instance.getWorldBorder().inBounds(target)) {
            return false;
        }
        var dim = instance.getCachedDimensionType();
        return target.blockY() >= dim.minY() && target.blockY() < dim.maxY();
    }

    private static String fmt(double value) {
        return String.format("%.1f", value);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("checked per syntax: you must manage the sandbox you stand in");
    }
}
