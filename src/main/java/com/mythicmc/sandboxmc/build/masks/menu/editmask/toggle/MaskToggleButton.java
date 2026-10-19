package com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class MaskToggleButton<T> extends ToggleButton {
    private final int slot;
    private final EditMaskMenu<T> menu;
    private final MaskToggle<T> toggle;

    private static final ToolDataType DATA_TYPE = ToolDataType.MASK_BOUND;

    public MaskToggleButton(int slot, EditMaskMenu<T> menu, MaskToggle<T> toggle) {
        this.slot = slot;
        this.menu = menu;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        MaskWithData<T> mask = menu.getMask();
        return toggle.isEnabled().apply(mask.data());
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);
        MaskWithData<T> mask = menu.getMask();
        toggle.setEnabled().accept(mask.data(), enabled);
        menu.updateMaskAndDisplay(player, mask);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.masks.menu.editmask.toggle.mask-toggle-button.toggled-on", "name", getName()))
                : MiniText.mm(Strings.text("build.masks.menu.editmask.toggle.mask-toggle-button.toggled-off", "name", getName()));

        DATA_TYPE.sendPit(player, msg);

        double pitch = newValue ? 1.9 : 1.5;
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_DIDGERIDOO, pitch);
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
