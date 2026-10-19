package com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DeselectCommand extends ToolOperationCommand<SelectionTool> {
    public DeselectCommand(SelectionTool tool) {
        super(tool, "deselect", "/desel", "/sel");
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                tool.deselect(player);
            }
        });
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return List.of(
                new ToolOperationUsage("", Strings.text("build.tools.impl.selection.regular.commands.deselect-command.usage-desc"))
        );
    }
}
