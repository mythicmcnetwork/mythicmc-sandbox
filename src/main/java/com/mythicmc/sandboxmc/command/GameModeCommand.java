package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;

public final class GameModeCommand extends Command implements Gated, SelfAudited {

    public GameModeCommand() {
        super("gamemode", "gm");

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.game-mode-command.usage")));

        ArgumentEnum<GameMode> modeArg = ArgumentType.Enum("mode", GameMode.class)
                .setFormat(ArgumentEnum.Format.LOWER_CASED);
        addSyntax((sender, ctx) -> apply(sender, ctx.get(modeArg)), modeArg);

        ArgumentInteger numArg = ArgumentType.Integer("id");
        addSyntax((sender, ctx) -> {
            GameMode mode = byNumber(ctx.get(numArg));
            if (mode == null) {
                Msg.fail(sender, Strings.text("command.game-mode-command.unknown-mode"));
                return;
            }
            apply(sender, mode);
        }, numArg);
    }

    private static GameMode byNumber(int n) {
        return switch (n) {
            case 0 -> GameMode.SURVIVAL;
            case 1 -> GameMode.CREATIVE;
            case 2 -> GameMode.ADVENTURE;
            case 3 -> GameMode.SPECTATOR;
            default -> null;
        };
    }

    private static void apply(net.minestom.server.command.CommandSender sender, GameMode mode) {
        if (!(sender instanceof Player player)) {
            Msg.cant(sender, Strings.text("command.game-mode-command.player-only"));
            return;
        }
        if (!Access.can(player, Capability.CHANGE_GAMEMODE)) {
            Msg.cant(player, Strings.text("command.game-mode-command.not-own-sandbox"));
            return;
        }
        player.setGameMode(mode);
        AuditLog.record(player, AuditAction.GAMEMODE_CHANGED, player.getUsername(),
                mode.name().toLowerCase());
        Msg.success(player, Strings.text("command.game-mode-command.set",
                "mode", mode.name().toLowerCase()));
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.CHANGE_GAMEMODE);
    }
}
