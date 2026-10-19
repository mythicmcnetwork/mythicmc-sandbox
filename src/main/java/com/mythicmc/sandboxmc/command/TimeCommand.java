package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Clock;
import net.minestom.server.instance.Instance;

public final class TimeCommand extends Command implements Gated {

    public TimeCommand() {
        super("time");

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.time-command.usage")));

        ArgumentWord valueArg = ArgumentType.Word("time");
        valueArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            for (String preset : new String[]{"day", "night", "noon", "midnight"}) {
                suggestion.addEntry(new SuggestionEntry(preset));
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.time-command.players-only"));
                return;
            }
            if (!Access.can(player, Capability.BUILD)) {
                Msg.cant(player, Strings.text("command.time-command.not-own-sandbox"));
                return;
            }
            Instance instance = player.getInstance();
            if (instance == null) {
                return;
            }
            Long ticks = parseTime(ctx.get(valueArg));
            if (ticks == null) {
                Msg.fail(player, Strings.text("command.time-command.unknown-time"));
                return;
            }
            Clock clock = instance.defaultClock();
            clock.time(ticks);
            Msg.success(player, Strings.text("command.time-command.set", "ticks", ticks));
            if (clock.paused()) {
                Msg.tip(player, Strings.text("command.time-command.frozen"));
            }
        }, ArgumentType.Literal("set"), valueArg);
    }

    private static Long parseTime(String raw) {
        return switch (raw.toLowerCase()) {
            case "day" -> 1000L;
            case "noon" -> 6000L;
            case "night" -> 13000L;
            case "midnight" -> 18000L;
            default -> {
                try {
                    long t = Long.parseLong(raw);
                    yield t < 0 ? null : t % 24000;
                } catch (NumberFormatException e) {
                    yield null;
                }
            }
        };
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
