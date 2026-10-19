package com.mythicmc.sandboxmc.build.tools.impl.selection.expander.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolPreferenceToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.item.Material;


public class SelectionExpanderMenu extends CreativeToolMenu<SelectionExpanderTool> {
    public static final ToolToggle<SelectionExpanderTool.Preferences> OPPOSITE_ON_SNEAK = new ToolToggle<>(
            Material.NETHERITE_LEGGINGS, Strings.text("build.tools.impl.selection.expander.menu.selection-expander-menu.opposite-on-sneak.name"),
            MiniText.wrap(Strings.text("build.tools.impl.selection.expander.menu.selection-expander-menu.opposite-on-sneak.lore")),
            SelectionExpanderTool.Preferences::isOppositeOnSneak, SelectionExpanderTool.Preferences::setOppositeOnSneak);

    public SelectionExpanderMenu(SelectionExpanderTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(21, new SelectionExpanderDistanceButton(21, this));
        reg(23, new ToolPreferenceToggleButton<>(23, tool, OPPOSITE_ON_SNEAK));

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
