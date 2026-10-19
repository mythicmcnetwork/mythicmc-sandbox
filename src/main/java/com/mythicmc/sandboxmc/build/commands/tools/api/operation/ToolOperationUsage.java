package com.mythicmc.sandboxmc.build.commands.tools.api.operation;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.util.Lore;


public record ToolOperationUsage(
        String labelMM,
        Lore description
) {
    public ToolOperationUsage(String labelMM, String descriptionMM) {
        this(labelMM, new Lore().wrap("<gray>" + descriptionMM));
    }

    public Lore lore(String commandName) {
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.commands.tools.api.operation.tool-operation-usage.line", "command", commandName, "label", labelMM)));
        lore.add(description);
        return lore;
    }
}
