package com.mythicmc.sandboxmc.build.tools.menus.toggles;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

public class ToolSettingToggleButton<T> extends ToggleButton {
    private final int slot;
    private final CreativeTool<T, ?> tool;
    private final ItemRef itemRef;
    private final ToolToggle<T> toggle;

    private static final ToolDataType DATA_TYPE = ToolDataType.ITEM_BOUND;

    public ToolSettingToggleButton(int slot, CreativeTool<T, ?> tool, ItemRef itemRef, ToolToggle<T> toggle) {
        this.slot = slot;
        this.tool = tool;
        this.itemRef = itemRef;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        T itemBound = tool.getItemBound(itemRef);
        return toggle.isEnabled().apply(itemBound);
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);
        tool.editItemBound(player, itemRef, settings -> toggle.editEnabled().apply(settings, enabled));
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.tools.menus.toggles.tool-setting-toggle-button.toggled-on", "name", getName()))
                : MiniText.mm(Strings.text("build.tools.menus.toggles.tool-setting-toggle-button.toggled-off", "name", getName()));

        double pitch = newValue ? 1.9 : 1.5;
        DATA_TYPE.sendMsg(player, msg, SoundEvent.BLOCK_NOTE_BLOCK_PLING, pitch);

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
    public List<Component> getDescription() {
        List<Component> lore = DATA_TYPE.lore();
        lore.addAll(toggle.lore());
        return lore;
    }
}
