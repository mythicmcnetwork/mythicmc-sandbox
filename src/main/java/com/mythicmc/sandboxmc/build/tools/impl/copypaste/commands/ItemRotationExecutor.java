package com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.sound.SoundEvent;


public class ItemRotationExecutor extends ToolItemExecutor<CopyPasteSettings, CopyPasteTool.Preferences> {
    private final boolean clockwise;

    public ItemRotationExecutor(CreativeTool<CopyPasteSettings, CopyPasteTool.Preferences> tool, boolean clockwise) {
        super(tool, ToolDataType.ITEM_BOUND);
        this.clockwise = clockwise;
    }

    @Override
    public void modifyToolData(BuildPlayer player, CopyPasteSettings settings, CopyPasteTool.Preferences pref, CommandContext context) {
        ClipRotation rotation = settings.getRotation();
        rotation = clockwise ? rotation.clockwise() : rotation.counterwise();
        settings.setRotation(rotation);
    }

    @Override
    public ToolEditFx createEditFx(BuildPlayer player, CopyPasteSettings settings, CopyPasteTool.Preferences pref, CommandContext context) {
        ClipRotation rotation = settings.getRotation();
        Component msg = clockwise
                ? MiniText.mm(Strings.text("build.tools.impl.copypaste.commands.item-rotation-executor.clockwise", "rotation", rotation.label().toLowerCase()))
                : MiniText.mm(Strings.text("build.tools.impl.copypaste.commands.item-rotation-executor.counter-clockwise", "rotation", rotation.label().toLowerCase()));
        return new ToolEditFx(msg, SoundEvent.ENTITY_BREEZE_SLIDE, Pitch.rng(1.5, 0.2));
    }
}
