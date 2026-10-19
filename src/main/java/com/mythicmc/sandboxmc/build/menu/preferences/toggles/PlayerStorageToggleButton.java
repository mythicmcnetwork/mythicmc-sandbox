package com.mythicmc.sandboxmc.build.menu.preferences.toggles;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;


public class PlayerStorageToggleButton extends ToggleButton {
    private final int slot;
    private final PlayerStorageToggle toggle;

    private static final ToolDataType dataType = ToolDataType.PLAYER_BOUND;

    public PlayerStorageToggleButton(int slot, PlayerStorageToggle toggle) {
        this.slot = slot;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        BuildPlayer cp = BuildPlayer.of(player);
        CreativePlayerStorage storage = cp.getCreativeStorage();
        return toggle.isEnabled().apply(storage);
    }

    @Override
    public void setEnabled(Player player, boolean enabled) {
        BuildPlayer cp = BuildPlayer.of(player);
        CreativePlayerStorage storage = cp.getCreativeStorage();
        toggle.setEnabled().accept(storage, enabled);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        sendToggleChangeFx(player, toggle, newValue);
        ChestMenuInv.rerenderButton(slot, p);
    }

    public static void sendToggleChangeFx(BuildPlayer player, PlayerStorageToggle toggle, boolean newValue) {
        String name = toggle.name();
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.menu.preferences.toggles.player-storage-toggle-button.toggle-on", "name", name))
                : MiniText.mm(Strings.text("build.menu.preferences.toggles.player-storage-toggle-button.toggle-off", "name", name));

        dataType.sendPit(player, msg);

        double pitch = newValue ? 1.9 : 1.5;
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_PLING, pitch);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return toggle.iconMat();
    }

    @Override
    public String getTextIcon() {
        return toggle.iconText();
    }

    @Override
    public String getName() {
        return toggle.name();
    }

    @Override
    public List<Component> getDescription() {
        List<Component> lore = new ArrayList<>();
        lore.add(dataType.getLoreSubtitle());
        if (toggle.commandLabel() != null) {
            lore.add(MiniText.mm("<cmd>" + String.valueOf(toggle.commandLabel())));
        }
        lore.add(Component.empty());
        lore.addAll(toggle.lore());
        return lore;
    }
}
