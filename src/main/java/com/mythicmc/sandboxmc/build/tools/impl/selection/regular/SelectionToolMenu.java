package com.mythicmc.sandboxmc.build.tools.impl.selection.regular;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.item.Material;

import static com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool.Preferences;

public class SelectionToolMenu extends CreativeToolMenu<SelectionTool> {
    public static final ToolToggle<Preferences> AUTO_DESELECT = new ToolToggle<>(
            Material.STONECUTTER, Strings.text("build.tools.impl.selection.regular.selection-tool-menu.auto-deselect.name"),
            MiniText.wrap(Strings.text("build.tools.impl.selection.regular.selection-tool-menu.auto-deselect.lore")),
            Preferences::isAutoDeselect, Preferences::setAutoDeselect);

    public static final ToolToggle<Preferences> USING_RESIZE_ANCHORS = new ToolToggle<>(
            CornerGrabPreview.MATERIAL, Strings.text("build.tools.impl.selection.regular.selection-tool-menu.resize-anchors.name"),
            MiniText.wrap(Strings.text("build.tools.impl.selection.regular.selection-tool-menu.resize-anchors.lore")),
            Preferences::isUsingResizeAnchors, Preferences::setUsingResizeAnchors);

    public SelectionToolMenu(SelectionTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        regPreferenceToggle(12, AUTO_DESELECT);
        regPreferenceToggle(14, USING_RESIZE_ANCHORS);

        reg(31, new SnipeSettingsMenu(this));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
