package com.mythicmc.sandboxmc.core.gui.builtin;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

/** A BARRIER labelled exactly {@code <red>Close}, never an arrow: an arrow means "go somewhere". */
public class CloseButton extends StaticButton {
    public CloseButton() {
        super(MenuStack.of(Material.BARRIER).hideFlags().name(CoreStrings.text("gui.close")));
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        player.closeInventory();
    }
}
