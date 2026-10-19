package com.mythicmc.sandboxmc.build.menu.worldadmin.time.preset;

import com.mythicmc.sandboxmc.text.Strings;

public enum PresetTime {
    MORNING(Strings.text("build.menu.worldadmin.time.preset.preset-time.morning.label"), 0,
            Strings.text("build.menu.worldadmin.time.preset.preset-time.morning.description")),
    DAY(Strings.text("build.menu.worldadmin.time.preset.preset-time.day.label"), 6000,
            Strings.text("build.menu.worldadmin.time.preset.preset-time.day.description")),
    EVENING(Strings.text("build.menu.worldadmin.time.preset.preset-time.evening.label"), 12000,
            Strings.text("build.menu.worldadmin.time.preset.preset-time.evening.description")),
    NIGHT(Strings.text("build.menu.worldadmin.time.preset.preset-time.night.label"), 18000,
            Strings.text("build.menu.worldadmin.time.preset.preset-time.night.description")),
    ;

    private final String label;
    private final int mcTime;
    private final String description;

    PresetTime(String label, int mcTime, String description) {
        this.label = label;
        this.mcTime = mcTime;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public int getMcTime() {
        return mcTime;
    }

    public String getDescription() {
        return description;
    }
}
