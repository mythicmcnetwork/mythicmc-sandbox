package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.HouseSettingsEditor;
import com.mythicmc.sandboxmc.menu.MembersEditor;
import com.mythicmc.sandboxmc.menu.StatsEditor;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.CommandManager;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.function.Consumer;

public final class SandboxMenuCommands {

    private SandboxMenuCommands() {}

    public static void registerAll(CommandManager commands) {
        SandboxCommands.register(commands, menu(HouseSettingsEditor::open, "settings", "sandboxsettings"));
        SandboxCommands.register(commands, menu(MembersEditor::open, "members", "trust", "guestbook"));
        SandboxCommands.register(commands, menu(HouseManageMenu::openContent, "content"));
        SandboxCommands.register(commands, menu(HouseManageMenu::openLogic, "logic"));
        SandboxCommands.register(commands, menu(HouseManageMenu::openStudio, "studio"));
        SandboxCommands.register(commands, menu(StatsEditor::openStats, "stats", "statistics"));
        SandboxCommands.register(commands, menu(StatsEditor::openLeaderboards, "leaderboards", "lb"));
    }

    // Gated subclass so it satisfies {@code C extends Command & Gated}.
    private static MenuCommand menu(Consumer<Player> opener, String name, String... aliases) {
        MenuCommand command = new MenuCommand(name, aliases);
        command.setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.sandbox-menu-commands.player-only"));
                return;
            }
            if (!Access.can(player, Capability.OPEN_MENU)) {
                Msg.cant(player, Strings.text("command.sandbox-menu-commands.not-while-visiting"));
                return;
            }
            opener.accept(player);
        });
        return command;
    }

    private static final class MenuCommand extends Command implements Gated {
        MenuCommand(String name, String... aliases) {
            super(name, aliases);
        }

        @Override
        public MenuGate gate() {
            return Gates.of(Capability.OPEN_MENU);
        }
    }
}
