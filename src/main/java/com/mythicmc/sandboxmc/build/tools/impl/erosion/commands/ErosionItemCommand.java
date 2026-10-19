package com.mythicmc.sandboxmc.build.tools.impl.erosion.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.menu.ErosionToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionPreset;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.sound.SoundEvent;

import static com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool.*;

public class ErosionItemCommand extends ToolItemCommand<ErosionTool> {
    public ErosionItemCommand(ErosionTool tool) {
        super(tool);

        ArgumentEnum<ErosionPreset> presetArg = ArgumentType.Enum("preset", ErosionPreset.class);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, ErosionToolSettings settings, Preferences pref, CommandContext context) {
                ErosionPreset preset = context.get(presetArg);
                settings.setParams(preset.getErosionParams());
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, ErosionToolSettings settings, Preferences pref, CommandContext context) {
                ErosionPreset preset = context.get(presetArg);
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.erosion.commands.erosion-item-command.set-preset", "preset", preset.getName())),
                        SoundEvent.ENTITY_ILLUSIONER_MIRROR_MOVE, Pitch.base(1.3 + 0.1 * preset.ordinal())
                );
            }
        });

        addSyntaxNumber("radius", "erosion radius", ErosionToolMenu.RADIUS);
    }
}
