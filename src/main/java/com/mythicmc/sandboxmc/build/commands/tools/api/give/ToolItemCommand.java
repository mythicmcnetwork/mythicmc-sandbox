package com.mythicmc.sandboxmc.build.commands.tools.api.give;


import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolBlockExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolNumberExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolPreferenceExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolSettingExecutor;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;


public abstract class ToolItemCommand<T extends CreativeTool> extends Command {
    protected final T tool;

    public ToolItemCommand(T tool, String... aliases) {
        super(tool.getType().getCommandLabel(), aliases);
        this.tool = tool;

        setDefaultExecutor(new GiveToolExecutor(tool));
    }

    protected final void addSyntaxBlockToFillWith() {
        ArgumentPattern patternArg = ArgumentPattern.create("block to fill with");
        addSyntax(new ToolBlockExecutor<>(tool, patternArg), ArgumentType.Literal("block"), patternArg);

//        ArgumentPattern stringArg = ArgumentPattern.create("pattern to fill with").string();
//        addSyntax(new ToolBlockExecutor<>(tool, stringArg), ArgumentType.Literal("block"), stringArg);
    }

    protected final void addSyntaxNumber(String label, String argName, NumberInput number) {
        ArgumentNumber<Double> arg = ArgumentType.Double(argName).min(number.min()).max(number.max());
        addSyntax(new ToolNumberExecutor<>(tool, number, arg),
                ArgumentType.Literal(label), arg);
    }

    protected final void addSyntaxToggleSetting(String label, ToolToggle toggle) {
        addSyntax(new ToolSettingExecutor<>(tool, toggle),
                ArgumentType.Literal(label));
    }

    protected final void addSyntaxTogglePreference(String label, ToolToggle toggle) {
        addSyntax(new ToolPreferenceExecutor<>(tool, toggle),
                ArgumentType.Literal(label));
    }
}
