package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.HouseSettingsEditor;
import com.mythicmc.sandboxmc.menu.MembersEditor;
import com.mythicmc.sandboxmc.menu.StatsEditor;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.CommandManager;
import net.minestom.server.entity.Player;

import java.util.function.Consumer;

public final class SandboxMenuCommands {

    private SandboxMenuCommands() {}

    public static void registerAll(CommandManager commands) {
        SandboxCommands.register(commands, new MenuCommand(HouseSettingsEditor::open, "settings", "sandboxsettings"));
        SandboxCommands.register(commands, new MenuCommand(MembersEditor::open, "members", "trust", "guestbook"));
        SandboxCommands.register(commands, new MenuCommand(HouseManageMenu::openContent, "content"));
        SandboxCommands.register(commands, new MenuCommand(HouseManageMenu::openLogic, "logic"));
        SandboxCommands.register(commands, new MenuCommand(HouseManageMenu::openStudio, "studio"));
        SandboxCommands.register(commands, new MenuCommand(StatsEditor::openStats, "stats", "statistics"));
        SandboxCommands.register(commands, new MenuCommand(StatsEditor::openLeaderboards, "leaderboards", "lb"));
    }

    private static final class MenuCommand extends SandboxCommands.PlayerCommand {
        MenuCommand(Consumer<Player> opener, String name, String... aliases) {
            super(Gates.of(Capability.OPEN_MENU), "command.sandbox-menu-commands.player-only", player -> {
                if (Access.can(player, Capability.OPEN_MENU)) {
                    opener.accept(player);
                } else {
                    Msg.cant(player, Strings.text("command.sandbox-menu-commands.not-while-visiting"));
                }
            }, name, aliases);
        }
    }
}
