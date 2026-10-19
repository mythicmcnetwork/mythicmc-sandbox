package com.mythicmc.sandboxmc.build.tools.impl.shape.dome.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.DomeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.menu.DomeToolMenu;

public class DomeItemCommand extends ToolItemCommand<DomeTool> {
    public DomeItemCommand(DomeTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "dome radius", DomeToolMenu.DOME_RADIUS);
        addSyntaxToggleSetting("hollow", DomeToolMenu.HOLLOW);
        addSyntaxToggleSetting("centered", DomeToolMenu.CENTERED);
    }
}
