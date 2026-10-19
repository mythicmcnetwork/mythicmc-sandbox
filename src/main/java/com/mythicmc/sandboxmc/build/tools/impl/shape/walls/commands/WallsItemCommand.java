package com.mythicmc.sandboxmc.build.tools.impl.shape.walls.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.menu.WallsToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiConsumer;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool.*;

public class WallsItemCommand extends ToolItemCommand<WallsTool> {
    public WallsItemCommand(WallsTool tool) {
        super(tool, "/walls");

        addSyntaxBlockToFillWith();

        ArgumentInteger valueArg = ArgumentType.Integer("blocks");
        addSyntax(new WallsDimensionExecutor(tool, valueArg, Strings.text("build.tools.impl.shape.walls.commands.walls-item-command.dimension.width"), WallsToolSettings::setWidth),
                ArgumentType.Literal("width"), valueArg);
        addSyntax(new WallsDimensionExecutor(tool, valueArg, Strings.text("build.tools.impl.shape.walls.commands.walls-item-command.dimension.height"), WallsToolSettings::setHeight),
                ArgumentType.Literal("height"), valueArg);
        addSyntax(new WallsDimensionExecutor(tool, valueArg, Strings.text("build.tools.impl.shape.walls.commands.walls-item-command.dimension.depth"), WallsToolSettings::setDepth),
                ArgumentType.Literal("depth"), valueArg);

        addSyntaxToggleSetting("floor", WallsToolMenu.FLOOR);
        addSyntaxToggleSetting("roof", WallsToolMenu.ROOF);
    }

    private static class WallsDimensionExecutor extends ToolItemExecutor<WallsToolSettings, WallsTool.Preferences> {
        private final ArgumentInteger arg;
        private final String label;
        private final BiConsumer<WallsToolSettings, Integer> set;

        public WallsDimensionExecutor(CreativeTool<WallsToolSettings, Preferences> tool, ArgumentInteger arg, String label, BiConsumer<WallsToolSettings, Integer> set) {
            super(tool, ToolDataType.ITEM_BOUND);
            this.arg = arg;
            this.label = label;
            this.set = set;
        }

        @Override
        public void modifyToolData(BuildPlayer player, WallsToolSettings settings, Preferences pref, CommandContext context) {
            int value = context.get(arg);
            set.accept(settings, value);
        }

        @Override
        public ToolEditFx createEditFx(BuildPlayer player, WallsToolSettings settings, Preferences pref, CommandContext context) {
            int value = context.get(arg);
            return new ToolEditFx(
                    MiniText.mm(Strings.text("build.tools.impl.shape.walls.commands.walls-item-command.msg.set", "label", label, "value", value)),
                    SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_OPEN, 0.65);
        }
    }
}
