package com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentLiteral;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.sound.SoundEvent;


class ItemFlipAxisExecutor extends ToolItemExecutor<CopyPasteSettings, CopyPasteTool.Preferences> {
    private final Axis axis;

    public ItemFlipAxisExecutor(CreativeTool<CopyPasteSettings, CopyPasteTool.Preferences> tool, Axis axis) {
        super(tool, ToolDataType.ITEM_BOUND);
        this.axis = axis;
    }

    public ArgumentLiteral getArg() {
        return ArgumentType.Literal(axis.name().toLowerCase());
    }

    @Override
    public void modifyToolData(BuildPlayer player, CopyPasteSettings settings, CopyPasteTool.Preferences pref, CommandContext context) {
        boolean flipped = switch (axis) {
            case X -> settings.isFlipX();
            case Z -> settings.isFlipZ();
            default -> throw new IllegalStateException();
        };

        flipped = !flipped;
        switch (axis) {
            case X -> settings.setFlipX(flipped);
            case Z -> settings.setFlipZ(flipped);
        }
    }

    @Override
    public ToolEditFx createEditFx(BuildPlayer player, CopyPasteSettings settings, CopyPasteTool.Preferences pref, CommandContext context) {
        boolean flipped = axis == Axis.X ? settings.isFlipX() : settings.isFlipZ();
        Component details = flipped
                ? MiniText.mm(Strings.text("build.tools.impl.copypaste.commands.item-flip-axis-executor.flipped", "axis", axis.name()))
                : MiniText.mm(Strings.text("build.tools.impl.copypaste.commands.item-flip-axis-executor.unflipped", "axis", axis.name()));
        return new ToolEditFx(details, SoundEvent.ENTITY_BREEZE_JUMP, Pitch.rng(1.6, 0.2));
    }
}
