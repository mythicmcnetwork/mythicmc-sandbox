package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.HeadBrowserMenu;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentStringArray;
import net.minestom.server.entity.Player;

public final class HeadsCommand extends Command implements Gated {

    public HeadsCommand() {
        super("heads", "head", "customheads");

        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                HeadBrowserMenu.openFor(player, "", null);
            }
        });

        ArgumentStringArray queryArg = ArgumentType.StringArray("query");
        addSyntax((sender, ctx) -> {
            if (sender instanceof Player player) {
                HeadBrowserMenu.openFor(player, String.join(" ", ctx.get(queryArg)), null);
            }
        }, queryArg);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the head browser, which gates itself");
    }
}
