package com.mythicmc.sandboxmc.build.tools.impl.move.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MoveXCommand extends ToolOperationCommand<MoveTool> {
    public MoveXCommand(MoveTool tool) {
        super(tool, "movex");

        ArgumentInteger multiplesArg = ArgumentType.Integer("multiples");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
                    ToolMessages.sendRequireSelection(player);
                    return;
                }

                int multiples = context.get(multiplesArg);

                CardinalDirection dir = player.getLookDir();
                Axis axis = dir.axis();

                BoundingBox selectionCuboid = selection.getCuboid();
                double size = switch (axis) {
                    case X -> selectionCuboid.width();
                    case Y -> selectionCuboid.height();
                    case Z -> selectionCuboid.depth();
                };
                int distance = (int) (multiples * size);

                tool.moveSelection(player, dir, distance, true);
            }
        }, multiplesArg);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return List.of(
                new ToolOperationUsage("<multiples>", Strings.text("build.tools.impl.move.commands.move-x-command.usage.description"))
        );
    }
}
