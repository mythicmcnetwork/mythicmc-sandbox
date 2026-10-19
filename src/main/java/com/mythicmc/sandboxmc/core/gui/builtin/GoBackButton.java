package com.mythicmc.sandboxmc.core.gui.builtin;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

public class GoBackButton implements ChestButton {
    private final ChestMenu parent;

    private boolean reloadOnClick = false;

    public GoBackButton(@Nullable ChestMenu parent) {
        this.parent = parent;
    }

    public GoBackButton withReloadOnClick(boolean reloadOnClick) {
        this.reloadOnClick = reloadOnClick;
        return this;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (parent == null) {
            return;
        }
        if (reloadOnClick) {
            parent.reload();
        }
        parent.display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        // No parent means there is nowhere to go back to (e.g. the Tinker menu opened straight from the
        // tool), so render nothing at all, matching Kloon rather than showing a dead "Back" button.
        if (parent == null) {
            return ItemStack.AIR;
        }
        // Kloon's back button names itself after the menu it returns to: the back-arrow glyph in the title
        // colour, then the parent's own title in grey, never italic.
        Component name = MiniText.mm("<title>🔙 ")
                .append(parent.generateTitle(player).color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        return MenuStack.of(Material.ARROW).hideFlags().name(name).build();
    }
}
