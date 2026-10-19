package com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.menu.DiamondToolMenu;

public class DiamondItemCommand extends ToolItemCommand<DiamondTool> {
    public DiamondItemCommand(DiamondTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "diamond radius", DiamondToolMenu.DIAMOND_RADIUS);
        addSyntaxToggleSetting("hollow", DiamondToolMenu.HOLLOW);
        addSyntaxToggleSetting("centered", DiamondToolMenu.CENTERED);
    }
}
