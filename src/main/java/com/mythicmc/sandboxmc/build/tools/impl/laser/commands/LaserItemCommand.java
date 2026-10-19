package com.mythicmc.sandboxmc.build.tools.impl.laser.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolNumberExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserTool;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.laser.menu.LaserToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.LaserModeType;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.sound.SoundEvent;

import static com.mythicmc.sandboxmc.build.tools.impl.laser.LaserTool.Preferences;

public class LaserItemCommand extends ToolItemCommand<LaserTool> {
    public LaserItemCommand(LaserTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        ArgumentEnum<LaserModeType> modeArg = ArgumentType.Enum("laser mode", LaserModeType.class);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, LaserToolSettings settings, Preferences pref, CommandContext context) {
                LaserModeType laserMode = context.get(modeArg);
                settings.setMode(laserMode);
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, LaserToolSettings settings, Preferences pref, CommandContext context) {
                LaserModeType mode = settings.getMode();
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.laser.commands.laser-item-command.mode-switched", "mode", String.valueOf(mode.label()))),
                        SoundEvent.ENTITY_MOOSHROOM_CONVERT, Pitch.rng(1.85, 0.15));
            }
        }, ArgumentType.Literal("mode"), modeArg);

        ArgumentDouble radiusArg = ArgumentType.Double("blocks radius");
        addSyntax(new ToolNumberExecutor<>(tool, LaserToolMenu.LASER_RADIUS, radiusArg),
                ArgumentType.Literal("radius"), radiusArg);

        ArgumentDouble offsetArg = ArgumentType.Double("blocks in front of you");
        addSyntax(new ToolNumberExecutor<>(tool, LaserToolMenu.LASER_OFFSET, offsetArg),
                ArgumentType.Literal("offset"), offsetArg);
    }
}
