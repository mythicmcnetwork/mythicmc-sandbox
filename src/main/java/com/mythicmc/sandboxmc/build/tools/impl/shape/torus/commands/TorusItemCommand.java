package com.mythicmc.sandboxmc.build.tools.impl.shape.torus.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.menu.TorusToolMenu;

public class TorusItemCommand extends ToolItemCommand<TorusTool> {
    public TorusItemCommand(TorusTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "torus radius", TorusToolMenu.TORUS_RADIUS);
        addSyntaxNumber("tube", "torus tube", TorusToolMenu.TORUS_TUBE);
        addSyntaxToggleSetting("hollow", TorusToolMenu.HOLLOW);
    }
}
