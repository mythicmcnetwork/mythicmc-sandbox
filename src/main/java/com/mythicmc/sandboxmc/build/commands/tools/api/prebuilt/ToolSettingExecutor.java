package com.mythicmc.sandboxmc.build.commands.tools.api.prebuilt;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolEditFx;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemExecutor;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.sound.SoundEvent;


public class ToolSettingExecutor<ItemBound, PlayerBound> extends ToolItemExecutor<ItemBound, PlayerBound> {
    private final ToolToggle<ItemBound> toggle;

    public ToolSettingExecutor(CreativeTool<ItemBound, PlayerBound> tool, ToolToggle<ItemBound> toggle) {
        super(tool, ToolDataType.ITEM_BOUND);
        this.toggle = toggle;
    }

    @Override
    public void modifyToolData(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) {
        boolean enabled = toggle.isEnabled().apply(settings);
        enabled = !enabled;
        toggle.editEnabled().apply(settings, enabled);
    }

    @Override
    public ToolEditFx createEditFx(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) {
        boolean enabled = toggle.isEnabled().apply(settings);
        double pitch = enabled ? 1.9 : 1.5;

        Component msg = enabled
                ? MiniText.mm(Strings.text("build.commands.tools.api.prebuilt.tool-setting-executor.on", "name", toggle.name()))
                : MiniText.mm(Strings.text("build.commands.tools.api.prebuilt.tool-setting-executor.off", "name", toggle.name()));

        return new ToolEditFx(msg, SoundEvent.BLOCK_NOTE_BLOCK_PLING, Pitch.base(pitch));
    }
}
