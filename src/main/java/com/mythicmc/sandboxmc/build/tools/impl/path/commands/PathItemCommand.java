package com.mythicmc.sandboxmc.build.tools.impl.path.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolNumberExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.path.PathTool;
import com.mythicmc.sandboxmc.build.tools.impl.path.menu.PathToolMenu;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;

public class PathItemCommand extends ToolItemCommand<PathTool> {
    public PathItemCommand(PathTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        ArgumentDouble widthArg = ArgumentType.Double("width (blocks)");
        addSyntax(new ToolNumberExecutor<>(tool, PathToolMenu.WIDTH, widthArg),
                ArgumentType.Literal("width"), widthArg);

        ArgumentDouble heightArg = ArgumentType.Double("height (blocks)");
        addSyntax(new ToolNumberExecutor<>(tool, PathToolMenu.HEIGHT, heightArg),
                ArgumentType.Literal("height"), heightArg);
    }
}
