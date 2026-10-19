package com.mythicmc.sandboxmc.build.tools.impl.selection.expander.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class SelectionExpanderDistanceButton extends NumberInputButton {
    public static final int MIN = 1;
    public static final int MAX = 256;

    public SelectionExpanderDistanceButton(int slot, SelectionExpanderMenu menu) {
        super(slot, createInput(menu));
    }

    @Override
    public Component getYourLine(BuildPlayer player, double blocks) {
        return blocks == 1
                ? MiniText.mm(Strings.text("build.tools.impl.selection.expander.menu.selection-expander-distance-button.line.one", "count", NumberFmt.NO_DECIMAL.format(blocks)))
                : MiniText.mm(Strings.text("build.tools.impl.selection.expander.menu.selection-expander-distance-button.line.many", "count", NumberFmt.NO_DECIMAL.format(blocks)));
    }

    private static NumberInput createInput(SelectionExpanderMenu menu) {
        SelectionExpanderTool tool = menu.getTool();
        ItemRef itemRef = menu.getItemRef();

        return new NumberInput(
                Material.TRIDENT, NamedTextColor.DARK_AQUA, null,
                Strings.text("build.tools.impl.selection.expander.menu.selection-expander-distance-button.title"),
                new Lore().wrap(Strings.text("build.tools.impl.selection.expander.menu.selection-expander-distance-button.lore")).asList(),
                null, ToolDataType.ITEM_BOUND,
                1, MIN, MAX,
                _ -> (double) tool.getItemBound(itemRef).getDistance(),
                (player, value) -> tool.editItemBound(player, itemRef, s -> s.setDistance(value.intValue()))
        );
    }
}
