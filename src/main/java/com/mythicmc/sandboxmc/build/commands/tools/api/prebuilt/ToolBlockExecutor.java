package com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternParseException;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.sound.SoundEvent;


public class ToolBlockExecutor<ItemBound extends ItemBoundPattern, PlayerBound> extends ToolItemExecutor<ItemBound, PlayerBound> {
    private final ArgumentPattern patternArg;

    public ToolBlockExecutor(CreativeTool<ItemBound, PlayerBound> tool, ArgumentPattern blockArg) {
        super(tool, ToolDataType.ITEM_BOUND);
        this.patternArg = blockArg;
    }

    @Override
    public void modifyToolData(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) throws PatternParseException {
        CreativePattern pattern = context.get(patternArg);
        settings.setPattern(pattern);
    }

    @Override
    public ToolEditFx createEditFx(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) {
        CreativePattern pattern = settings.getPattern();
        Component msg = pattern instanceof SingleBlockPattern
                ? MiniText.mm(Strings.text("build.commands.tools.api.prebuilt.tool-block-executor.fill-block", "pattern", pattern.labelMM()))
                : MiniText.mm(Strings.text("build.commands.tools.api.prebuilt.tool-block-executor.fill-pattern", "pattern", pattern.labelMM()));
        return new ToolEditFx(msg, SoundEvent.ENTITY_AXOLOTL_SPLASH, Pitch.base(0.7));
    }
}
