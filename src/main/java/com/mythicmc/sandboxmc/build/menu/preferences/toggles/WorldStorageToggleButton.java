package com.mythicmc.sandboxmc.build.menu.preferences.toggles;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.storage.world.WorldOwnerStorage;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;


public class WorldStorageToggleButton extends ToggleButton {
    private final int slot;
    private final WorldStorageToggle toggle;

    public WorldStorageToggleButton(int slot, WorldStorageToggle toggle) {
        this.slot = slot;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        BuildPlayer cp = BuildPlayer.of(player);
        CreativeWorldStorage storage = cp.getInstance().getWorldStorage();
        return toggle.isEnabled().apply(storage);
    }

    @Override
    public void setEnabled(Player player, boolean enabled) {
        BuildPlayer cp = BuildPlayer.of(player);

        WorldOwnerStorage ownership = cp.getInstance().getWorldDef().ownership();
        if (!ownership.isOwner(cp)) {
            cp.sendPit(NamedTextColor.RED, Strings.text("build.menu.preferences.toggles.world-storage-toggle-button.not-owner.title"),
                    MiniText.mm(Strings.text("build.menu.preferences.toggles.world-storage-toggle-button.not-owner.message")));
            return;
        }

        CreativeWorldStorage storage = cp.getInstance().getWorldStorage();
        toggle.setEnabled().accept(storage, enabled);
    }

    @Override
    public void onValueChange(Player player, boolean newValue) {
        BuildPlayer cp = BuildPlayer.of(player);
        sendToggleChangeFx(cp, toggle, newValue);
        ChestMenuInv.rerenderButton(slot, cp.getPlayer());
    }

    public static void sendToggleChangeFx(BuildPlayer player, WorldStorageToggle toggle, boolean newValue) {
        String name = toggle.name();
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.menu.preferences.toggles.world-storage-toggle-button.toggle-on", "name", name))
                : MiniText.mm(Strings.text("build.menu.preferences.toggles.world-storage-toggle-button.toggle-off", "name", name));

        player.broadcast().send(MsgCat.WORLD, TextColor.color(59, 247, 103), Strings.text("build.menu.preferences.toggles.world-storage-toggle-button.broadcast-title"), msg);

        double pitch = newValue ? 1.7 : 1.4;
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_CHIME, pitch);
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
        //lore.add(MiniText.mm("<dark_gray>World Setting"));
        if (toggle.commandLabel() != null) {
            lore.add(MiniText.mm("<cmd>" + String.valueOf(toggle.commandLabel())));
            lore.add(Component.empty());
        }
        lore.addAll(toggle.lore());
        return lore;
    }
}
