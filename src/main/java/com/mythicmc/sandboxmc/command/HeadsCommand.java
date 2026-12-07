package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.HeadBrowserMenu;
import net.minestom.server.command.builder.arguments.ArgumentStringArray;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.entity.Player;

public final class HeadsCommand extends SandboxCommands.PlayerCommand {
    public HeadsCommand() {
        super(MenuGate.open("opens the head browser, which gates itself"), null,
                player -> HeadBrowserMenu.openFor(player, "", null), "heads", "head", "customheads");
        ArgumentStringArray queryArg = ArgumentType.StringArray("query");
        addSyntax((sender, ctx) -> {
            if (sender instanceof Player player) {
                HeadBrowserMenu.openFor(player, String.join(" ", ctx.get(queryArg)), null);
            }
        }, queryArg);
    }
}
