package com.mythicmc.sandboxmc.core.gui.pagination;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class PreviousPageButton implements ChestButton {
    private final MenuPagination pagination;

    public PreviousPageButton(MenuPagination pagination) {
        this.pagination = pagination;
    }

    private int getPreviousIndex() {
        return pagination.getPageIndex() - 1;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        pagination.setPageIndexAndRefresh(player, getPreviousIndex());
    }

    @Override
    public ItemStack renderButton(Player player) {
        return MenuStack.of(Material.FLOWER_BANNER_PATTERN)
                .name(MiniText.mm(CoreStrings.text(player, "gui.previous-page")))
                .lore(MiniText.mm(CoreStrings.text(player, "gui.page-target", "page", getPreviousIndex() + 1,
                        "pages", pagination.getTotalPages())))
                .build();
    }
}
