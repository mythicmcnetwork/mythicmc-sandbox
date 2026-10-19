package com.mythicmc.sandboxmc.build.tools.menus.toggles;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

public class ToolPreferenceToggleButton<T> extends ToggleButton {
    private final int slot;
    private final CreativeTool<?, T> tool;
    private final ToolToggle<T> toggle;

    private static final ToolDataType dataType = ToolDataType.PLAYER_BOUND;

    public ToolPreferenceToggleButton(int slot, CreativeTool<?, T> tool, ToolToggle<T> toggle) {
        this.slot = slot;
        this.tool = tool;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        BuildPlayer cp = BuildPlayer.of(player);
        T playerBound = tool.getPlayerBound(cp);
        return toggle.isEnabled().apply(playerBound);
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);

        T playerBound = tool.getPlayerBound(player);
        toggle.editEnabled().apply(playerBound, enabled);
        player.getToolsStorage().set(tool.getType(), playerBound);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.tools.menus.toggles.tool-preference-toggle-button.toggled-on", "name", getName()))
                : MiniText.mm(Strings.text("build.tools.menus.toggles.tool-preference-toggle-button.toggled-off", "name", getName()));

        double pitch = newValue ? 1.9 : 1.5;
        dataType.sendMsg(player, msg, SoundEvent.BLOCK_NOTE_BLOCK_PLING, pitch);

        ChestMenuInv.rerenderButton(slot, p);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return toggle.icon();
    }

    @Override
    public String getName() {
        return toggle.name();
    }

    @Override
    public final List<Component> getDescription() {
        List<Component> lore = dataType.lore();
        lore.addAll(toggle.lore());
        return lore;
    }
}
