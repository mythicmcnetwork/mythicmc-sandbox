package com.mythicmc.sandboxmc.core.gui.support;

/**
 * Kloon's progress bar, ported verbatim from {@code util/formatting/BarFmt}: the filled part as
 * struck-through dashes in {@code #FF266E}, the rest as plain dashes in {@code #A3266E}. It is the
 * bar Kloon's job tiles put after {@code <gray>Progress: }, followed by the percentage in
 * {@code #FF266E}.
 */
public final class BarFmt {
    private BarFmt() {
    }

    public static String renderBar(int length, double percent) {
        StringBuilder sb = new StringBuilder();

        sb.append("<#FF266E><st>");
        long done = Math.round(length * percent);
        for (int i = 0; i < done; ++i) {
            sb.append("-");
        }
        sb.append("</st></#FF266E>");

        sb.append("<#A3266E>");
        long missing = Math.round(length * (1 - percent));
        for (int i = 0; i < missing; ++i) {
            sb.append("-");
        }
        sb.append("</#A3266E>");

        return sb.toString();
    }
}
