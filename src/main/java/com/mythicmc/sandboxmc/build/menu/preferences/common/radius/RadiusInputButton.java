package com.mythicmc.sandboxmc.build.menu.preferences.common.radius;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class RadiusInputButton extends NumberInputButton {
    public RadiusInputButton(int slot, CreativeTool<? extends RadiusSettings, ?> tool, ItemRef itemRef, int def, int max) {
        super(slot, createInput(tool, itemRef, def, max));
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.menu.preferences.common.radius.radius-input-button.your-line", "value", formatValue(playerValue)));
    }

    private static NumberInput createInput(CreativeTool<? extends RadiusSettings, ?> tool, ItemRef itemRef, int def, int max) {
        return new NumberInput(Material.NAUTILUS_SHELL, NamedTextColor.AQUA, null,
                Strings.text("build.menu.preferences.common.radius.radius-input-button.name"),
                MiniText.wrap(Strings.text("build.menu.preferences.common.radius.radius-input-button.description")),
                null, ToolDataType.ITEM_BOUND,
                def, 1, max,
                p -> (double) tool.getItemBound(itemRef).getRadius(),
                (p, value) -> tool.editItemBound(p, itemRef, s -> s.setRadius(value.intValue())));
    }
}
