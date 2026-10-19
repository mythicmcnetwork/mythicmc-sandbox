package com.mythicmc.sandboxmc.core.text;

import com.mythicmc.sandboxmc.core.sound.Sounds;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

/**
 * Every command reply in one shape: a short bold subject in a semantic color, then the detail
 * sentence, following the house style. Built on {@link Text#parse}, so the detail is
 * MiniMessage with the custom tags and italics stay off. Reach for this in a command body so all
 * of them speak the same way instead of hand-building a component each time.
 *
 * <pre>{@code
 * Feedback.success(player, "Set", "<gray>Gamemode set to <green>creative<gray>.");
 * Feedback.fail(sender, "Not found", "<gray>No player named <green>Steve<gray> is online.");
 * }</pre>
 *
 * <p>The subject is capitalised and gets a trailing {@code !} when it lacks sentence punctuation, so
 * pass {@code "Set"} or {@code "Not found"} and let this punctuate. Lead the detail with
 * {@code <gray>} and lift values back out with {@code <green>} (names, results) or {@code <aqua>}
 * (numbers, measurements), closing to {@code <gray>} again.</p>
 */
public final class Feedback {

    private Feedback() {
    }

    /** An action landed: set, gave, teleported. */
    public static void success(Audience to, String subject, String detailMM) {
        to.sendMessage(line("green", subject, detailMM));
    }

    /**
     * The sender asked for something they cannot have: no target, wrong place, bad argument. This is
     * the one level that plays {@link Sounds#FAILURE}, so a refusal is heard as well as read and a
     * player who missed the line still knows nothing happened.
     */
    public static void fail(Audience to, String subject, String detailMM) {
        to.sendMessage(line("red", subject, detailMM));
        Sounds.failure(to);
    }

    /** A neutral read-out: a debug dump header, a value they asked to see. */
    public static void info(Audience to, String subject, String detailMM) {
        to.sendMessage(line("aqua", subject, detailMM));
    }

    /** It worked, but they should know something. */
    public static void warn(Audience to, String subject, String detailMM) {
        to.sendMessage(line("gold", subject, detailMM));
    }

    /** An aside that teaches rather than reports. */
    public static void tip(Audience to, String subject, String detailMM) {
        to.sendMessage(line("yellow", subject, detailMM));
    }

    /** A bare detail line with no subject, for the body rows under an {@link #info} header. */
    public static void detail(Audience to, String detailMM) {
        to.sendMessage(Text.parse(detailMM));
    }

    public static void blank(Audience to) {
        to.sendMessage(Component.empty());
    }

    /** The composed "SUBJECT! detail" component, for a caller that wants it without sending. */
    public static Component line(String colorTag, String subject, String detailMM) {
        String subjectFmt = subject.toUpperCase();
        if (!subjectFmt.endsWith("!") && !subjectFmt.endsWith("?")) {
            subjectFmt = subjectFmt + "!";
        }
        return Text.parse("<b><" + colorTag + ">" + subjectFmt + "</" + colorTag + "></b> " + detailMM);
    }
}
