package com.mythicmc.sandboxmc.build.tools.impl.fill.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class FillCommand extends ToolOperationCommand<FillTool> {
    public static final String LABEL = "fill";

    public FillCommand(FillTool tool) {
        super(tool, "fill", "/set");

        ArgumentPattern patternArg = ArgumentPattern.create("block");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativePattern pattern = context.get(patternArg);
                tool.fillSelection(player, pattern);
            }
        }, patternArg);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return Arrays.asList(
                new ToolOperationUsage(
                        "<block>",
                        Strings.text("build.tools.impl.fill.commands.fill-command.usage.description")
                )
        );
    }
}
