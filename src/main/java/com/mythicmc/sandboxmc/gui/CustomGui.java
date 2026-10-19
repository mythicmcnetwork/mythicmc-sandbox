package com.mythicmc.sandboxmc.gui;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CustomGui {

    public String id;

    public String title = "";

    public int rows = 3;

    public Map<Integer, GuiSlot> slots = new LinkedHashMap<>();

    public CustomGui() {
    }

    public CustomGui(String id) {
        this.id = id;
    }

    public int rows() {
        return Math.max(1, Math.min(6, rows));
    }

    public Map<Integer, GuiSlot> slots() {
        if (slots == null) {
            slots = new LinkedHashMap<>();
        }
        return slots;
    }

    public String displayTitle() {
        return title == null || title.isBlank() ? id : title;
    }
}
