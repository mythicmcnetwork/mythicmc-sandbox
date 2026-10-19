package com.mythicmc.sandboxmc.core.gui.listing.search;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;


public class MenuSearchButton<T> implements ChestButton {
    private final MenuSearch<T> menuSearch;
    // A query filters the list in front of the player and is thrown away; nobody else ever reads it,
    // so it is filtered but not scored. A menu whose search doubles as a way to address other
    // players by name can opt in. See PlayerInput.
    private boolean playerField = false;

    public MenuSearchButton(MenuSearch<T> menuSearch) {
        this.menuSearch = menuSearch;
    }

    /** Mark this search box's queries as player prose for the {@code PlayerInput} gate. Off by default. */
    public MenuSearchButton<T> isPlayerField(boolean playerField) {
        this.playerField = playerField;
        return this;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (click.isSneakClick()) {
            menuSearch.fuzzy(!menuSearch.isFuzzy());
            ChestMenuInv.rerender(player);
            return;
        }

        if (click.isRightClick()) {
            menuSearch.setQuery(null);
            ChestMenuInv.rerender(player);
            return;
        }

        String query = menuSearch.getQuery();
        String[] inputLines = new String[] {
                query == null ? "" : query,
                SignUX.UNDERLINE,
                CoreStrings.text(player, "gui.search-sign-one"),
                CoreStrings.text(player, "gui.search-sign-two")
        };
        SignUX.builder()
                .lines(inputLines)
                .isPlayerField(playerField)
                .display(player, inputArray -> {
                    String input = inputArray[0];
                    menuSearch.setQuery(input);
                    ChestMenuInv.rerender(player);
                });
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(CoreStrings.text(player, "gui.search-name"));

        boolean fuzzy = menuSearch.isFuzzy();

        List<Component> lore;
        String query = menuSearch.getQuery();
        if (query == null) {
            lore = MiniText.wrap(CoreStrings.text(player, "gui.search-description"));
            lore.add(Component.empty());
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.search-cta")));
        } else {
            lore = MiniText.wrap(CoreStrings.text(player, "gui.search-description-active"));
            lore.add(Component.empty());
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.search-query", "query", MiniText.escape(query))));
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.search-mode", "mode",
                    CoreStrings.text(player, fuzzy ? "gui.fuzzy" : "gui.strict"))));
            lore.add(Component.empty());
            Component fuzzyInstruction = fuzzy
                    ? MiniText.mm(CoreStrings.text(player, "gui.search-toggle-fuzzy", "sneak", InputFmt.SNEAK_CLICK))
                    : MiniText.mm(CoreStrings.text(player, "gui.search-toggle-strict", "sneak", InputFmt.SNEAK_CLICK));
            lore.add(fuzzyInstruction);
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.search-reset")));
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.search-edit")));
        }
        return MenuStack.of(Material.OAK_HANGING_SIGN).name(name).lore(lore).build();
    }
}
