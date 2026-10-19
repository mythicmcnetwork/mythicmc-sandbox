package com.mythicmc.sandboxmc.build.tools.impl.replace.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.replace.ReplaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.minecraft.ArgumentBlockState;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;


public class ReplaceItemCommand extends ToolItemCommand<ReplaceTool> {
    public ReplaceItemCommand(ReplaceTool tool) {
        super(tool);

        ArgumentBlockState fromArg = ArgumentType.BlockState("from");
        ArgumentPattern toArg = ArgumentPattern.create("to");
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, ReplaceTool.Settings settings, ReplaceTool.Preferences pref, CommandContext context) {
                Block from = context.get(fromArg);
                CreativePattern to = context.get(toArg);

                boolean exact = TinkeredBlock.is(from);

                ReplacementConfig replacementConfig = settings.getReplacementSafe();
                replacementConfig.put(from, to, exact);
                settings.setReplacement(replacementConfig);
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, ReplaceTool.Settings settings, ReplaceTool.Preferences pref, CommandContext context) {
                Block from = context.get(fromArg);
                CreativePattern to = context.get(toArg);
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.replace.commands.replace-item-command.added", "from", String.valueOf(TinkeredBlock.getNameMM(from)), "to", String.valueOf(to.labelMM()))),
                        SoundEvent.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, Pitch.rng(1.2, 0.4)
                );
            }
        }, ArgumentType.Literal("add"), fromArg, toArg);
    }
}
