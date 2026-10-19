package com.mythicmc.sandboxmc.build.tools.impl.shape.walls.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsToolSettings;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;


public class WallsToolMenu extends CreativeToolMenu<WallsTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTON_SLOT = 11;

    public static final ToolToggle<WallsToolSettings> FLOOR = new ToolToggle<>(
            Material.SMOOTH_STONE_SLAB, Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.floor.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.floor.lore")),
            WallsToolSettings::isFloor, WallsToolSettings::setFloor);

    public static final ToolToggle<WallsToolSettings> ROOF = new ToolToggle<>(
            Material.SMOOTH_STONE, Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.roof.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.roof.lore")),
            WallsToolSettings::isRoof, WallsToolSettings::setRoof);

    public WallsToolMenu(WallsTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTON_SLOT, tool, itemRef);
    }

    public WallsToolSettings getItemBound() {
        return tool.getItemBound(itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTON_SLOT, patternSelection);

        reg(12, new WallsDimensionButton(this, Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.dimension.width"), Axis.X));
        reg(13, new WallsDimensionButton(this, Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.dimension.height"), Axis.Y));
        reg(14, new WallsDimensionButton(this, Strings.text("build.tools.impl.shape.walls.menu.walls-tool-menu.dimension.depth"), Axis.Z));

        regSettingToggle(15, FLOOR);
        regSettingToggle(16, ROOF);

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
