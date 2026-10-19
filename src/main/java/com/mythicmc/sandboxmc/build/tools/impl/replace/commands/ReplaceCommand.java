package com.mythicmc.sandboxmc.build.tools.impl.replace.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.replace.ReplaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.minecraft.ArgumentBlockState;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReplaceCommand extends ToolOperationCommand<ReplaceTool> {
    public ReplaceCommand(ReplaceTool tool) {
        super(tool, "replace", "/re", "/rep");

        ArgumentBlockState fromArg = ArgumentType.BlockState("from");
        ArgumentPattern toArg = ArgumentPattern.create("to");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                Block from = context.get(fromArg);
                CreativePattern to = context.get(toArg);
                ReplacementConfig replacementConfig = commandToReplacementConfig(from, to);
                tool.replaceSelection(player, replacementConfig);
            }
        }, fromArg, toArg);
    }

    private ReplacementConfig commandToReplacementConfig(Block from, CreativePattern to) {
        Map<Block, CreativePattern> exact = new HashMap<>();
        Map<Block, CreativePattern> any = new HashMap<>();

        if (TinkeredBlock.is(from)) {
            exact.put(from, to);
        } else {
            any.put(from, to);
        }

        return new ReplacementConfig(exact, any);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return List.of(
                new ToolOperationUsage("<from> <to>", Strings.text("build.tools.impl.replace.commands.replace-command.usage.description"))
        );
    }
}
