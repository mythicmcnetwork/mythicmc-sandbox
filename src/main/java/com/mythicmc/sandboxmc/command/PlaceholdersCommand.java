package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.menu.PlaceholderBrowserMenu;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentLiteral;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentStringArray;
import net.minestom.server.entity.Player;

public final class PlaceholdersCommand extends Command implements Gated {

    public PlaceholdersCommand() {
        super("placeholders", "papi", "ph");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.placeholders-command.players-only"));
                return;
            }
            sendList(player);
        });

        ArgumentLiteral menuArg = ArgumentType.Literal("menu");
        addSyntax((sender, ctx) -> {
            if (sender instanceof Player player) {
                PlaceholderBrowserMenu.openFor(player);
            }
        }, menuArg);

        ArgumentStringArray textArg = ArgumentType.StringArray("text");
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.placeholders-command.players-only"));
                return;
            }
            String raw = String.join(" ", ctx.get(textArg));
            player.sendMessage(Msg.plain(Msg.INFO, "<aqua>").append(Text.color(raw)));
            player.sendMessage(Msg.plain(Msg.SUCCESS, "<green>").append(Placeholders.render(player, raw)));
        }, textArg);
    }

    public static void sendList(Player player) {
        Msg.blank(player);
        Msg.info(player, Strings.text("command.placeholders-command.showing", "count", Placeholders.listed().size()));
        Msg.line(player, Strings.text("command.placeholders-command.hover-hint"));
        Msg.line(player, Strings.text("command.placeholders-command.menu-hint"));
        Msg.blank(player);
        for (Placeholders.Entry entry : Placeholders.listed()) {
            String token = "%" + entry.id() + "%";
            Component hover = MiniText.mm("<gray>" + entry.description())
                    .append(Component.newline())
                    .append(MiniText.mm(Strings.text("command.placeholders-command.click-to-copy", "token", token)));
            Component line = MiniText.mm("<green>" + token)
                    .hoverEvent(HoverEvent.showText(hover))
                    .clickEvent(ClickEvent.copyToClipboard(token))
                    .append(MiniText.mm("<dark_gray>: <gray>"))
                    .append(Placeholders.render(player, token));
            player.sendMessage(line);
        }
        Msg.blank(player);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the placeholder browser, which gates itself");
    }
}
