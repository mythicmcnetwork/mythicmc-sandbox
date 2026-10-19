package com.mythicmc.sandboxmc.build.tools.impl.fill.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;

public class FillItemCommand extends ToolItemCommand<FillTool> {
    public FillItemCommand(FillTool tool) {
        super(tool);
        addSyntaxBlockToFillWith();
    }
}
