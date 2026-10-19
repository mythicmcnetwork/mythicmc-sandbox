package com.mythicmc.sandboxmc.build.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class CloseButton implements ChestButton {
    @Override
    public void clickButton(Player player, ButtonClick click) {
        player.closeInventory();
    }

    @Override
    public ItemStack renderButton(Player player) {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("build.menu.close-button.title")), new Lore());
    }
}
