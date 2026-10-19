package com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.sound.SoundEvent;


public class ToolNumberExecutor<ItemBound, PlayerBound> extends ToolItemExecutor<ItemBound, PlayerBound> {
    private final NumberInput<ItemBound> number;
    private final ArgumentNumber<? extends Number> arg;

    public ToolNumberExecutor(CreativeTool<ItemBound, PlayerBound> tool, NumberInput<ItemBound> number, ArgumentNumber<? extends Number> arg) {
        super(tool, ToolDataType.ITEM_BOUND);
        this.number = number;
        this.arg = arg;
    }

    @Override
    public void modifyToolData(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) {
        Number input = context.get(arg);
        double value = Math.clamp(input.doubleValue(), number.min(), number.max());
        number.editValue().apply(settings, value);
    }

    @Override
    public ToolEditFx createEditFx(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) {
        double value = number.getValue().apply(settings);
        Component msg = MiniText.mm(Strings.text("build.commands.tools.api.prebuilt.tool-number-executor.adjusted", "name", number.name().toLowerCase(), "value", NumberFmt.NO_DECIMAL.format(value)));
        return new ToolEditFx(msg, SoundEvent.BLOCK_NOTE_BLOCK_BELL, Pitch.rng(1.1, 0.1));
    }
}
