package com.mythicmc.sandboxmc.core.gui.breadcrumb;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class BreadcrumbButton implements ChestButton {
    private final Material icon;
    private final List<MenuBreadcrumb> breadcrumbs;

    public BreadcrumbButton(Material icon) {
        this.icon = icon;
        this.breadcrumbs = new ArrayList<>();
    }

    private BreadcrumbButton(Material icon, List<MenuBreadcrumb> breadcrumbs) {
        this.icon = icon;
        this.breadcrumbs = breadcrumbs;
    }

    public BreadcrumbButton with(String title, String actionMM) {
        List<MenuBreadcrumb> copy = new ArrayList<>(breadcrumbs);
        copy.add(new MenuBreadcrumb(title, actionMM));
        return new BreadcrumbButton(icon, copy);
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player player) {
        if (breadcrumbs.isEmpty()) {
            return ItemStack.AIR;
        }

        MenuBreadcrumb last = breadcrumbs.getLast();
        Component name = MiniText.mm("<title>" + String.valueOf(last.inventoryTitle()));

        Lore lore = new Lore();

        StringBuilder indentSb = new StringBuilder();
        for (int i = 0; i < breadcrumbs.size() - 1; ++i) {
            MenuBreadcrumb breadcrumb = breadcrumbs.get(i);
            String indent = indentSb.toString();
            lore.add(MiniText.mm("<dark_gray>" + String.valueOf(indent) + "\u2937 <gray>" + String.valueOf(breadcrumb.inventoryTitle())));
            lore.add(MiniText.mm(String.valueOf(indent) + "  <dark_gray>" + String.valueOf(breadcrumb.actionMM())));
            indentSb.append(" ");
        }

        lore.add(MiniText.mm("<dark_gray>" + String.valueOf(indentSb.toString()) + "\u2937 "
                + CoreStrings.text(player, "gui.breadcrumb-here")));
        lore.add(MiniText.mm(String.valueOf(indentSb.toString()) + "  <dark_gray>" + String.valueOf(last.actionMM())));

        return MenuStack.of(icon, name, lore);
    }

    public Component generateTitle(Player player) {
        if (breadcrumbs.isEmpty()) {
            return MiniText.mm(CoreStrings.text(player, "gui.breadcrumb-empty"));
        } else if (breadcrumbs.size() == 1) {
            return MiniText.mm(String.valueOf(breadcrumbs.getFirst().inventoryTitle()));
        }

        MenuBreadcrumb first = breadcrumbs.getFirst();
        MenuBreadcrumb last = breadcrumbs.getLast();

        return MiniText.mm(String.valueOf(first.inventoryTitle()) + " \u279c " + String.valueOf(last.inventoryTitle()));
    }
}
