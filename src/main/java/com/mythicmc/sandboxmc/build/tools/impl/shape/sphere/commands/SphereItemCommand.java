package com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.SphereTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.menu.SphereToolMenu;

public class SphereItemCommand extends ToolItemCommand<SphereTool> {
    public SphereItemCommand(SphereTool tool) {
        super(tool, "/sphere");

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "sphere radius", SphereToolMenu.SPHERE_RADIUS);
        addSyntaxToggleSetting("hollow", SphereToolMenu.HOLLOW);
        addSyntaxToggleSetting("centered", SphereToolMenu.CENTERED);
    }
}
