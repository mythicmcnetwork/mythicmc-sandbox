package com.mythicmc.sandboxmc.core.gui.support;

public final class InputFmt {
    private InputFmt() {}

    public static final String CLICK = "🖰";
    public static final String LEFT_CLICK = "'🖰"; // '🖰
    public static final String RIGHT_CLICK = "🖰'"; // 🖰'

    public static final String CLICK_GREEN = "<green>🖰";
    public static final String LEFT_CLICK_GREEN = "<green>'🖰"; // '🖰
    public static final String RIGHT_CLICK_GREEN = "<green>🖰'"; // 🖰'

    public static final String SNEAK = sneak("");
    public static final String SNEAK_CLICK = sneak(CLICK);
    public static final String SNEAK_CLICK_GREEN = sneak(CLICK_GREEN);
    public static final String SNEAK_LCLICK_GREEN = sneak(LEFT_CLICK_GREEN);
    public static final String SNEAK_RCLICK_GREEN = sneak(RIGHT_CLICK_GREEN);

    public static String sneak(String input) {
        return "<dark_gray>🚼" + input;
    }

    public static final String KEYBOARD = "🖮"; // 🖮
}
