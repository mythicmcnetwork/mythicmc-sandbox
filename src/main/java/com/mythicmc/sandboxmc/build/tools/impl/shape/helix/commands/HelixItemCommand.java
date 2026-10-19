package com.mythicmc.sandboxmc.build.tools.impl.shape.helix.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.menu.HelixToolMenu;

public class HelixItemCommand extends ToolItemCommand<HelixTool> {
    public HelixItemCommand(HelixTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "helix radius", HelixToolMenu.RADIUS);
        addSyntaxNumber("stretch", "helix stretch", HelixToolMenu.STRETCH);
        addSyntaxNumber("height", "helix height", HelixToolMenu.HEIGHT);
        addSyntaxNumber("thickness", "helix thickness", HelixToolMenu.THICKNESS);
    }
}
