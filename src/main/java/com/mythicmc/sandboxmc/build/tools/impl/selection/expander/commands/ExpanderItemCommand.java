package com.mythicmc.sandboxmc.build.tools.impl.selection.expander.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.menu.SelectionExpanderDistanceButton;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.sound.SoundEvent;


public class ExpanderItemCommand extends ToolItemCommand<SelectionExpanderTool> {
    public ExpanderItemCommand(SelectionExpanderTool tool) {
        super(tool);

        ArgumentNumber<Integer> rangeArg = ArgumentType.Integer("distance (blocks)")
                .min(SelectionExpanderDistanceButton.MIN)
                .max(SelectionExpanderDistanceButton.MAX);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, SelectionExpanderTool.Settings settings, SelectionExpanderTool.Preferences pref, CommandContext context) {
                settings.setDistance(context.get(rangeArg));
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, SelectionExpanderTool.Settings settings, SelectionExpanderTool.Preferences pref, CommandContext context) {
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.selection.expander.commands.expander-item-command.updated", "count", NumberFmt.NO_DECIMAL.format(settings.getDistance()))),
                        SoundEvent.BLOCK_NOTE_BLOCK_PLING, Pitch.range(settings.getDistance(), 1, 32)
                );
            }
        }, ArgumentType.Literal("distance"), rangeArg);
    }
}
