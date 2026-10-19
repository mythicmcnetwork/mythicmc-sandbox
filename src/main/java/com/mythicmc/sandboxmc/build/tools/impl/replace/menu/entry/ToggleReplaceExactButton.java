package com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplacementEntryMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.List;

public class ToggleReplaceExactButton extends ToggleButton {
    private final ReplacementEntryMenu menu;
    private final int slot;

    public ToggleReplaceExactButton(ReplacementEntryMenu menu, int slot) {
        this.menu = menu;
        this.slot = slot;
    }

    @Override
    public boolean isEnabled(Player player) {
        return menu.isReplaceOnExactState();
    }

    @Override
    public void setEnabled(Player player, boolean enabled) {
        menu.setReplaceOnExactState(enabled);
    }

    @Override
    public void onValueChange(Player player, boolean newValue) {
        ChestMenuInv.rerenderButton(slot, player);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return enabled ? Material.PURPLE_DYE : Material.GRAY_DYE;
    }

    @Override
    public String getName() {
        return Strings.text("build.tools.impl.replace.menu.entry.toggle-replace-exact-button.name");
    }

    @Override
    public boolean canSeeButton(Player player) {
        Block replacing = menu.getReplacing();
        return replacing != null && !replacing.properties().keySet().isEmpty();
    }

    @Override
    public List<Component> getDescription() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.replace.menu.entry.toggle-replace-exact-button.description"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.tools.impl.replace.menu.entry.toggle-replace-exact-button.example"));
        return lore.asList();
    }
}
