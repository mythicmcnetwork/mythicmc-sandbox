package com.mythicmc.sandboxmc.build.tools.impl.shape.disc.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.menu.DiscToolMenu;

public class DiscItemCommand extends ToolItemCommand<DiscTool> {
    public DiscItemCommand(DiscTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "disc radius", DiscToolMenu.DISC_RADIUS);
        addSyntaxToggleSetting("ring", DiscToolMenu.HOLLOW);
    }
}
