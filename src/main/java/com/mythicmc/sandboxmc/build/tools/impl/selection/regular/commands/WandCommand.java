package com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.GiveToolExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool;
import net.minestom.server.command.builder.Command;

/** WorldEdit's //wand: hands out the selection tool, same as /tool selection. */
public class WandCommand extends Command {
    public WandCommand(SelectionTool tool) {
        super("/wand");
        setDefaultExecutor(new GiveToolExecutor(tool));
    }
}
