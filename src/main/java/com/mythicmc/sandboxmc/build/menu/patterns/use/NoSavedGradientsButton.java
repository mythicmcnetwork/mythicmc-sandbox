package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class NoSavedGradientsButton implements ChestButton {
    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.use.no-saved-gradients-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.patterns.use.no-saved-gradients-button.lore.body"));

        return MenuStack.of(Material.BARRIER, name, lore);
    }
}
