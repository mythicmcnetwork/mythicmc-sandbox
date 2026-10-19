package com.mythicmc.sandboxmc.build.tools.impl.layer.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt.ToolNumberExecutor;
import com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool;
import com.mythicmc.sandboxmc.build.tools.impl.layer.menu.LayerToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerAxis;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerShape;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.sound.SoundEvent;

import static com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool.Preferences;
import static com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool.Settings;

public class LayerItemCommand extends ToolItemCommand<LayerTool> {
    public LayerItemCommand(LayerTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        ArgumentDouble radiusArg = ArgumentType.Double("radius (blocks)");
        addSyntax(new ToolNumberExecutor<>(tool, LayerToolMenu.RADIUS, radiusArg),
                ArgumentType.Literal("radius"), radiusArg);

        ArgumentEnum<LayerAxis> axisArg = ArgumentType.Enum("axis arg", LayerAxis.class);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                LayerAxis layerAxis = context.get(axisArg);
                settings.setAxis(layerAxis);
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                LayerAxis axis = settings.getAxis();
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.layer.commands.layer-item-command.axis-set", "axis", String.valueOf(axis.label()))),
                        SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_CLOSE, Pitch.base(0.65 + axis.ordinal() * 0.05)
                );
            }
        }, ArgumentType.Literal("axis"), axisArg);

        ArgumentEnum<LayerShape> shapeArg = ArgumentType.Enum("shape arg", LayerShape.class);
        addSyntax(new ToolItemExecutor<>(tool, ToolDataType.ITEM_BOUND) {
            @Override
            public void modifyToolData(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                LayerShape layerShape = context.get(shapeArg);
                settings.setShape(layerShape);
            }

            @Override
            public ToolEditFx createEditFx(BuildPlayer player, Settings settings, Preferences pref, CommandContext context) {
                LayerShape shape = settings.getShape();
                return new ToolEditFx(
                        MiniText.mm(Strings.text("build.tools.impl.layer.commands.layer-item-command.shape-set", "shape", String.valueOf(shape.label()))),
                        SoundEvent.ENTITY_MOOSHROOM_CONVERT, 1.8 + shape.ordinal() * 0.1
                );
            }
        }, ArgumentType.Literal("shape"), shapeArg);
    }
}
