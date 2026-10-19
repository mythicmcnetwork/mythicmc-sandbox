package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.List;

public final class HelpCommand extends Command implements Gated {

    private record Basic(String name, String args, String blurb) {
    }

    private static final List<Basic> BASICS = List.of(
            new Basic("sandbox", "", Strings.text("command.help-command.basics.sandbox.blurb")),
            new Basic("manage", "", Strings.text("command.help-command.basics.manage.blurb")),
            new Basic("build", "", Strings.text("command.help-command.basics.build.blurb")),
            new Basic("members", "", Strings.text("command.help-command.basics.members.blurb")),
            new Basic("visit", Strings.text("command.help-command.basics.visit.args"),
                    Strings.text("command.help-command.basics.visit.blurb")),
            new Basic("browse", "", Strings.text("command.help-command.basics.browse.blurb")),
            new Basic("stars", "", Strings.text("command.help-command.basics.stars.blurb")),
            new Basic("help", "", Strings.text("command.help-command.basics.help.blurb")),
            new Basic("credits", "", Strings.text("command.help-command.basics.credits.blurb")));

    public HelpCommand() {
        super("help");

        setDefaultExecutor((sender, ctx) -> send(sender));
    }

    public static void send(Audience to) {
        Msg.blank(to);
        Msg.banner(to, Msg.TIP, Strings.text("command.help-command.banner.subject"),
                Strings.text("command.help-command.banner.detail", "count", BASICS.size()));
        Msg.blank(to);
        for (Basic basic : BASICS) {
            to.sendMessage(line(basic));
        }
        Msg.blank(to);
        Msg.line(to, Strings.text("command.help-command.footer.menu-hint"));
        Msg.blank(to);
        if (to instanceof Player player) {
            Sounds.click(player);
        }
    }

    // Two components under an empty root so the click lands on the command, not the sentence.
    private static Component line(Basic basic) {
        String shown = "/" + basic.name() + (basic.args().isEmpty() ? "" : " " + basic.args());
        boolean runnable = basic.args().isEmpty();
        Component command = MiniText.mm("<green>" + MiniText.escape(shown))
                .clickEvent(runnable
                        ? ClickEvent.runCommand("/" + basic.name())
                        : ClickEvent.suggestCommand("/" + basic.name() + " "))
                .hoverEvent(HoverEvent.showText(MiniText.mm(runnable
                        ? Strings.text("command.help-command.line.hover-run", "command", "/" + basic.name())
                        : Strings.text("command.help-command.line.hover-type", "command", "/" + basic.name()))));
        return Component.empty()
                .append(command)
                .append(MiniText.mm("<dark_gray> - <gray>" + basic.blurb()));
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("tells a lost player where to start; nobody is too new for it");
    }
}
