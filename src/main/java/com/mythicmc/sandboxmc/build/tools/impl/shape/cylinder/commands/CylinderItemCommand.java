package com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.menu.CylinderToolMenu;

public class CylinderItemCommand extends ToolItemCommand<CylinderTool> {
    public CylinderItemCommand(CylinderTool tool) {
        super(tool, "/cyl");

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "cylinder radius", CylinderToolMenu.RADIUS);
        addSyntaxNumber("thickness", "cylinder height", CylinderToolMenu.THICKNESS);
        addSyntaxToggleSetting("centered", CylinderToolMenu.EVEN);
        addSyntaxToggleSetting("hollow", CylinderToolMenu.HOLLOW);
    }
}
