package com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class PushOrPullCommand extends ToolOperationCommand<SelectionPusherTool> {
    private final boolean pushing;

    public PushOrPullCommand(SelectionPusherTool tool, String name, boolean pushing, String... aliases) {
        super(tool, name, aliases);
        this.pushing = pushing;

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CardinalDirection dir = CardinalDirection.closestDir(player.getLookVec());
                tool.pushSelection(player, dir, 1, pushing);
            }
        });

        ArgumentInteger blocksArg = ArgumentType.Integer("blocks");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CardinalDirection dir = CardinalDirection.closestDir(player.getLookVec());
                int distance = context.get(blocksArg);
                tool.pushSelection(player, dir, distance, pushing);
            }
        }, blocksArg);

        if (pushing) {
            ArgumentEnum<CardinalDirection> directionArg = ArgumentType.Enum("direction", CardinalDirection.class);
            addSyntax(new CreativeExecutor() {
                @Override
                public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                    CardinalDirection dir = context.get(directionArg);
                    tool.pushSelection(player, dir, 1, true);
                }
            }, directionArg);
            addSyntax(new CreativeExecutor() {
                @Override
                public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                    CardinalDirection dir = context.get(directionArg);
                    int distance = context.get(blocksArg);
                    tool.pushSelection(player, dir, distance, true);
                }
            }, directionArg, blocksArg);
            // WorldEdit's //shift order: blocks first, then direction.
            addSyntax(new CreativeExecutor() {
                @Override
                public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                    tool.pushSelection(player, context.get(directionArg), context.get(blocksArg), true);
                }
            }, blocksArg, directionArg);

            ArgumentInteger xArg = ArgumentType.Integer("x");
            ArgumentInteger yArg = ArgumentType.Integer("y");
            ArgumentInteger zArg = ArgumentType.Integer("z");
            addSyntax(new CreativeExecutor() {
                @Override
                public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                    Vec moving = new Vec(
                            context.get(xArg),
                            context.get(yArg),
                            context.get(zArg));
                    tool.moveSelection(player, moving);
                }
            }, xArg, yArg, zArg);
        }
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        List<ToolOperationUsage> usages = new ArrayList<>();
        usages.add(new ToolOperationUsage(Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.blocks-label"),
                pushing ? Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.blocks-desc.push")
                        : Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.blocks-desc.pull")));

        if (pushing) {
            usages.add(new ToolOperationUsage(Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.direction-label"),
                    Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.direction-desc")));

            usages.add(new ToolOperationUsage(Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.xyz-label"),
                    Strings.text("build.tools.impl.selection.pusher.commands.push-or-pull-command.usage.xyz-desc")));
        }

        return usages;
    }
}
