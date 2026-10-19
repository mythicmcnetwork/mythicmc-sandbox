package com.mythicmc.sandboxmc.gui;

import java.util.Locale;

final class GuiIds {

    private GuiIds() {
    }

    static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replaceAll("[^a-z0-9_\\-]", "");
    }
}
