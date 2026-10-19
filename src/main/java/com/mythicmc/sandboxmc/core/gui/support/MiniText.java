package com.mythicmc.sandboxmc.core.gui.support;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;

import java.util.List;

/**
 * MiniMessage template for the build tools, a faithful port of Kloon's MiniMessageTemplate: the custom
 * tags below expand to the exact same glyphs (mouse buttons, icons) and colors the original menus used,
 * so ported menu strings render identically. Do not swap the glyphs for words, that is what produced the
 * doubled "Click Click" call to action text.
 */
public final class MiniText {
    public static final TextColor TITLE_COLOR = TextColor.color(255, 81, 142);
    public static final TextColor INFRA_COLOR = TextColor.color(234, 121, 159);

    public static final String SELECTION_ICON = "⿻";
    public static final String SNIPE_ICON = "⌖";

    public static final int WRAP_LENGTH = 32;

    private static final MiniMessage MINI = MiniMessage.builder()
            .editTags(builder -> {
                builder.tag("!cta", Tag.preProcessParsed("<red>✘ "));
                // The third state line: not an offer and not a refusal, but nothing left to do. A tile
                // ends on exactly one of <cta>, <!cta> and <done>.
                builder.tag("done", Tag.preProcessParsed("<#7BE05D>✔ "));
                builder.tag("cta", Tag.preProcessParsed("<#FFE056>" + InputFmt.CLICK + " "));
                builder.tag("lcta", Tag.preProcessParsed("<#FFE056>" + InputFmt.LEFT_CLICK + " "));
                builder.tag("rcta", Tag.preProcessParsed("<aqua>" + InputFmt.RIGHT_CLICK + " "));
                builder.tag("title", Tag.preProcessParsed("<" + TITLE_COLOR.asHexString() + ">"));
                builder.tag("cmd", Tag.preProcessParsed("<dark_gray>/"));
                builder.tag("undo", Tag.preProcessParsed("<dark_gray>⏪"));
                builder.tag("can_undo", Tag.preProcessParsed("<dark_gray>⏪ Can /undo"));
                builder.tag("snipe_target", Tag.preProcessParsed("<#D2FF63>" + SNIPE_ICON + "snipe target"));
                builder.tag("selection", Tag.preProcessParsed("<#A8FFE7>" + SELECTION_ICON + "selection"));
            })
            .build();

    private MiniText() {
    }

    public static Component mm(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        // <!i> added to alleviate the default italic in menus, same as Kloon's toComponent.
        return MINI.deserialize("<!i>" + text);
    }

    /**
     * Escape MiniMessage tags in {@code text} so a player-authored string renders as literal text
     * instead of being parsed. Use it on any user input embedded inside a templated {@link #mm} line.
     */
    public static String escape(String text) {
        return text == null ? "" : MINI.escapeTags(text);
    }

    public static List<Component> wrap(String text) {
        return ComponentWrapper.wrap(mm(text == null ? "" : text), WRAP_LENGTH);
    }
}
