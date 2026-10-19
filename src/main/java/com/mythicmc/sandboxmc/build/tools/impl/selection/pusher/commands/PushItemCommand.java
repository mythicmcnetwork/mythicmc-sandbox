package com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.menu.SelectionPushDistanceButton;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.sound.SoundEvent;

import static com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool.*;

public class PushItemCommand extends ToolItemCommand<SelectionPusherTool> {
    public PushItemCommand(SelectionPusherTool tool) {
        super(tool);

        ArgumentNumber<Integer> rangeArg = ArgumentType.Integer("distance (blocks)")
                .min(SelectionPushDistanceButton.MIN)
                .max(SelectionPushDistanceButton.MAX);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                settings.blocks = context.get(rangeArg);
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.selection.pusher.commands.push-item-command.updated", "count", NumberFmt.NO_DECIMAL.format(settings.blocks))),
                        SoundEvent.BLOCK_NOTE_BLOCK_PLING, Pitch.range(settings.blocks, 1, 32)
                );
            }
        }, ArgumentType.Literal("distance"), rangeArg);
    }
}
