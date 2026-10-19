package com.mythicmc.sandboxmc.worldedit;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;

/**
 * The one place build-tool and blueprint feedback is styled: a bold uppercase subject in a semantic colour, then detail in gray, results
 * in green and numbers in aqua. See {@code Msg}. Operation results and errors go to the action bar so spamming
 * edits never floods chat; only a share code goes to chat ({@link #shared}), where it persists and is clickable.
 */
public final class Feedback {

    private static final TextColor CODE_COLOR = TextColor.color(0xFCCA56);

    private Feedback() {
    }

    public static void set(Player player, long count) {
        blocks(player, "set", count);
    }

    public static void replaced(Player player, long count) {
        blocks(player, "replaced", count);
    }

    public static void walls(Player player, long count) {
        blocks(player, "walls", count);
    }

    public static void copied(Player player, long count) {
        blocks(player, "copied", count);
    }

    public static void pasted(Player player, long count) {
        blocks(player, "pasted", count);
    }

    public static void undone(Player player, long count) {
        blocks(player, "undid", count);
    }

    private static void blocks(Player player, String verb, long count) {
        player.sendActionBar(Msg.plain(Msg.SUCCESS, "<green><aqua>" + commas(count) + "<green> blocks."));
    }

    public static void corner(Player player, boolean first, BlockVec at, long completedVolume) {
        String details = "<gray>Point <aqua>" + (first ? 1 : 2)
                + "<gray> at <dark_gray>(<aqua>" + at.blockX() + "<dark_gray>, <aqua>" + at.blockY()
                + "<dark_gray>, <aqua>" + at.blockZ() + "<dark_gray>)<gray>";
        if (completedVolume > 0) {
            details += ", selection <aqua>" + commas(completedVolume) + "<gray> blocks!";
        } else {
            details += "!";
        }
        player.sendActionBar(Msg.plain(Msg.SUCCESS, details));
    }

    public static void ok(Player player, String body) {
        player.sendActionBar(Msg.plain(Msg.SUCCESS, "<green>" + body));
    }

    public static void error(Player player, String message) {
        player.sendActionBar(Msg.plain(Msg.FAIL, "<red>" + message));
    }

    public static void note(Player player, String body) {
        player.sendActionBar(Msg.plain(Msg.INFO, "<aqua>" + body));
    }

    public static void shared(Player player, String code) {
        Component codeComponent = Component.text(code)
                .color(CODE_COLOR)
                .clickEvent(ClickEvent.copyToClipboard(code))
                .hoverEvent(HoverEvent.showText(MiniText.mm("<gray>Click to copy this code")));
        player.sendMessage(Msg.plain(Msg.SUCCESS, "<green>Give this code to a friend, ")
                .append(codeComponent));
    }

    static String commas(long n) {
        return String.format("%,d", n);
    }
}
