package com.mythicmc.sandboxmc.build.tools.impl.move.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MoveCommand extends ToolOperationCommand<MoveTool> {
    public MoveCommand(MoveTool tool) {
        super(tool);

        ArgumentInteger blocksArg = ArgumentType.Integer("blocks");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                int blocks = context.get(blocksArg);
                CardinalDirection dir = player.getLookDir();
                tool.moveSelection(player, dir, blocks, true);
            }
        }, blocksArg);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return List.of(
                new ToolOperationUsage("<blocks>", Strings.text("build.tools.impl.move.commands.move-command.usage.description"))
        );
    }
}
