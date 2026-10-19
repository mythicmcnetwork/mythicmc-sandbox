package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;

public enum CreativeToolCategory {
    ESSENTIAL(Strings.text("build.tools.creative-tool-category.essential.name")),
    SELECTION(Strings.text("build.tools.creative-tool-category.selection.name")),
    GENERAL(Strings.text("build.tools.creative-tool-category.general.name")),
    SHAPE(Strings.text("build.tools.creative-tool-category.shape.name")),
    TERRAFORMING(Strings.text("build.tools.creative-tool-category.terraforming.name")),
    MOVEMENT(Strings.text("build.tools.creative-tool-category.movement.name")),
    SYSTEM(Strings.text("build.tools.creative-tool-category.system.name"));

    private final String displayName;

    CreativeToolCategory(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public Component getLoreLine() {
        return MiniText.mm(Strings.text("build.tools.creative-tool-category.lore-line", "name", displayName));
    }
}
