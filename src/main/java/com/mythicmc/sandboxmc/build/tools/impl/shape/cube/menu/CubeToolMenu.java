package com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeToolSettings;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;


public class CubeToolMenu extends CreativeToolMenu<CubeTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTON_SLOT = 11;

    public static final ToolToggle<CubeToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.cube.menu.cube-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cube.menu.cube-tool-menu.hollow.lore")),
            CubeToolSettings::isHollow, CubeToolSettings::setHollow);

    public CubeToolMenu(CubeTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTON_SLOT, tool, itemRef);
    }

    public CubeToolSettings getItemBound() {
        return tool.getItemBound(itemRef);
    }

    @Override
    protected void registerButtons() {
        CubeToolSettings settings = getItemBound();

        reg(PATTERN_SELECTON_SLOT, patternSelection);

        if (settings.hasCuboidButtons()) {
            reg(12, new CubeDimensionButton(this, Strings.text("build.tools.impl.shape.cube.menu.cube-tool-menu.dimension.width"), Axis.X));
            reg(13, new CubeDimensionButton(this, Strings.text("build.tools.impl.shape.cube.menu.cube-tool-menu.dimension.height"), Axis.Y));
            reg(14, new CubeDimensionButton(this, Strings.text("build.tools.impl.shape.cube.menu.cube-tool-menu.dimension.depth"), Axis.Z));
        } else {
            reg(13, new CubeSidesButton(this));
        }
        regSettingToggle(15, HOLLOW);

        reg(30, SnipeVisibilityButton::new);
        reg(32, new SnipeSettingsMenu(this));

    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        patternSelection.clickPlayerInventory(event);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
