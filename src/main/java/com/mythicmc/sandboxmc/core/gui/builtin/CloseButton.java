package com.mythicmc.sandboxmc.core.gui.builtin;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Words;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

/**
 * The tile that shuts the menu: a {@code BARRIER} labelled exactly {@code <red>Close}, and no lore.
 * The "and close the menu!" line it once carried came from Kloon's Cancel, where it meant a second
 * thing; under Close it only said the name again. The same tile {@code Menu.placeClose()} draws for
 * the {@link com.mythicmc.sandboxmc.core.gui.BuiltMenu} path, so a player sees one Close across every menu path.
 *
 * <p>It is never an arrow: an arrow means "go somewhere", and Close goes nowhere. It sits in the
 * bottom-middle with Go Back directly to its left, never the other way round.</p>
 */
public class CloseButton extends StaticButton {
    public CloseButton() {
        super(MenuStack.of(Material.BARRIER).hideFlags()
                .name("<red>" + Words.text("core.menu.close", "Close")));
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        player.closeInventory();
    }
}
