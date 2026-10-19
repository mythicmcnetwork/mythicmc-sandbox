package com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands;

import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;

/** WorldEdit's //rotate: turns the held copy-paste tool's clip, like /copy_paste rotate. */
public class RotateCommand extends Command {
    public RotateCommand(CopyPasteTool tool) {
        super("/rotate");
        setDefaultExecutor(new ItemRotationExecutor(tool, true));
        addSyntax(new ItemRotationExecutor(tool, true), ArgumentType.Literal("clockwise"));
        addSyntax(new ItemRotationExecutor(tool, false), ArgumentType.Literal("counter_clockwise"));
    }
}
