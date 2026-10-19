package com.mythicmc.sandboxmc.build.tools.impl.stack.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.stack.StackTool;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class StackCommand extends ToolOperationCommand<StackTool> {
    public StackCommand(StackTool tool) {
        super(tool);

        ArgumentInteger stacksArg = ArgumentType.Integer("stack");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                int stacks = context.get(stacksArg);
                CardinalDirection dir = player.getLookDir();
                tool.stackSelection(player, dir.reverse(), true, stacks, 0);
            }
        }, stacksArg);

        ArgumentInteger offsetArg = ArgumentType.Integer("offset");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                int stacks = context.get(stacksArg);
                int offset = context.get(offsetArg);
                CardinalDirection dir = player.getLookDir();
                tool.stackSelection(player, dir.reverse(), true, stacks, offset);
            }
        }, stacksArg, offsetArg);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return List.of(
                new ToolOperationUsage(Strings.text("build.tools.impl.stack.commands.stack-command.usage.label"),
                        Strings.text("build.tools.impl.stack.commands.stack-command.usage.description"))
        );
    }
}
