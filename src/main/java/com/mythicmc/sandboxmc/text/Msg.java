package com.mythicmc.sandboxmc.text;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;

/**
 * Every chat line and action bar the sandbox sends a player.
 * The default is a plain line (a colour and a sentence); {@link #banner} is the bold SUBJECT! shout, kept for rare
 * moments and for {@link #changed}, the chat record of every edit an owner makes in a menu. Details are MiniMessage run through {@link MiniText}, so custom tags ({@code <cta>}, {@code <title>}, {@code <cmd>}) resolve and italics stay off.
 */
public final class Msg {

    /** An action landed: saved, created, teleported, granted. */
    public static final TextColor SUCCESS = NamedTextColor.GREEN;
    /** The player asked for something they can't have: no permission, wrong place, bad argument. */
    public static final TextColor FAIL = NamedTextColor.RED;
    /** We broke, not them. Pair with a log line. */
    public static final TextColor ERROR = NamedTextColor.DARK_RED;
    /** It worked, but they should know something. */
    public static final TextColor WARN = NamedTextColor.GOLD;
    /** An aside that teaches rather than reports. */
    public static final TextColor TIP = NamedTextColor.YELLOW;
    /** Neutral report: a listing header, a value they asked to see. */
    public static final TextColor INFO = NamedTextColor.AQUA;
    /** Movement, the "you are elsewhere now" family. */
    public static final TextColor TELEPORT = NamedTextColor.LIGHT_PURPLE;

    private Msg() {
    }

    /**
     * A plain coloured sentence as a component; the normal shape for everything.
     */
    public static Component plain(TextColor color, String detailsMM) {
        return MiniText.mm("<" + color.asHexString() + ">").append(MiniText.mm(detailsMM));
    }

    /**
     * The bold {@code SUBJECT!} shout, for rare moments and {@link #changed}. Never on an error.
     */
    public static Component pit(TextColor color, String subject, String detailsMM) {
        String subjectFmt = subject.toUpperCase();
        if (!subjectFmt.endsWith("!") && !subjectFmt.endsWith("?")) {
            subjectFmt = subjectFmt + "!";
        }
        String hex = color.asHexString();
        return MiniText.mm("<b><" + hex + ">" + subjectFmt + "</" + hex + "></b> ")
                .append(MiniText.mm(detailsMM));
    }

    public static void banner(Audience to, TextColor color, String subject, String detailsMM) {
        to.sendMessage(pit(color, subject, detailsMM));
    }

    /**
     * The chat record of a saved edit made in a menu, e.g. "TIME! resetmine now runs every 6m 40s.". {@link #SUCCESS}
     * for created/changed/on, {@link #WARN} for removed/deleted/off. Fills are key/value pairs; escape player-typed text
     * with {@code MiniText.escape} first.
     */
    public static void changed(Player player, TextColor color, String subjectKey, String detailKey, Object... fills) {
        banner(player, color, Strings.text(player, subjectKey), Strings.text(player, detailKey, fills));
    }

    public static void send(Audience to, TextColor color, String detailsMM) {
        to.sendMessage(plain(color, detailsMM));
    }

    /** A bare gray line with no colour of its own, for the body rows of a listing under {@link #info}. */
    public static void line(Audience to, String detailsMM) {
        to.sendMessage(MiniText.mm(detailsMM));
    }

    public static void blank(Audience to) {
        to.sendMessage(Component.empty());
    }

    public static void success(Audience to, String detailsMM) {
        send(to, SUCCESS, detailsMM);
    }

    public static void fail(Audience to, String detailsMM) {
        send(to, FAIL, detailsMM);
    }

    public static void warn(Audience to, String detailsMM) {
        send(to, WARN, detailsMM);
    }

    public static void info(Audience to, String detailsMM) {
        send(to, INFO, detailsMM);
    }

    public static void teleport(Audience to, String detailsMM) {
        send(to, TELEPORT, detailsMM);
    }

    /**
     * How a command is spelled after the player got it wrong; pass the bare form ({@code "/give <player> <item> [count]"}).
     */
    public static void usage(Audience to, String usageMM) {
        if (to instanceof Player player) {
            to.sendMessage(MiniText.mm("<red>" + Strings.text(player, "text.msg.usage-prefix") + " <white>")
                    .append(MiniText.mm(usageMM)));
        } else {
            to.sendMessage(usageLine(usageMM));
        }
    }

    public static Component usageLine(String usageMM) {
        return MiniText.mm("<red>Usage: <white>").append(MiniText.mm(usageMM));
    }

    /** The catch-all refusal. */
    public static void oops(Audience to, String detailsMM) {
        send(to, FAIL, detailsMM);
    }

    /** The player is somewhere or someone that can't do this. */
    public static void cant(Audience to, String detailsMM) {
        send(to, FAIL, detailsMM);
    }

    /** They named a thing that isn't there. */
    public static void notFound(Audience to, String detailsMM) {
        send(to, FAIL, detailsMM);
    }

    /** We failed them. Say so plainly and log the cause elsewhere. */
    public static void error(Audience to, String detailsMM) {
        send(to, ERROR, detailsMM);
    }

    public static void tip(Audience to, String detailsMM) {
        send(to, TIP, detailsMM);
    }
}
