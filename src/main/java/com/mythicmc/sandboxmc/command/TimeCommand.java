package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Clock;
import net.minestom.server.instance.Instance;

import java.util.Map;

/** {@code /time set <day|noon|night|midnight|ticks>}; the BUILD gate is the command condition. */
public final class TimeCommand extends Command implements Gated {

    private static final Map<String, Long> PRESETS = Map.of("day", 1000L, "noon", 6000L, "night", 13000L, "midnight", 18000L);

    public TimeCommand() {
        super("time");
        setDefaultExecutor((sender, ctx) -> Msg.usage(sender, Strings.text("command.time-command.usage")));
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
        Long preset = PRESETS.get(raw.toLowerCase());
        if (preset != null) {
            return preset;
        }
        try {
            long t = Long.parseLong(raw);
            return t < 0 ? null : t % 24000;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
