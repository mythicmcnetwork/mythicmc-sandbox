package com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class PosCommand extends ToolOperationCommand<SelectionTool> {
    private final boolean first;

    public PosCommand(SelectionTool tool, String name, boolean first) {
        super(tool, name);
        this.first = first;

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                if (first) {
                    tool.setPos1(player);
                } else {
                    tool.setPos2(player);
                }
            }
        });
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return Arrays.asList(
                new ToolOperationUsage("",
                        first ? Strings.text("build.tools.impl.selection.regular.commands.pos-command.usage-desc.first")
                                : Strings.text("build.tools.impl.selection.regular.commands.pos-command.usage-desc.second"))
        );
    }
}
