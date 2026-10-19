package com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.work.CylinderGenSettings;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;


public class CylinderToolMenu extends CreativeToolMenu<CylinderTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<CylinderToolSettings> RADIUS = NumberInput.consumer(
            Material.NAUTILUS_SHELL, CylinderTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.radius.lore")),
            CylinderGenSettings.DEFAULT_RADIUS, 1, CylinderGenSettings.MAX_RADIUS,
            CylinderToolSettings::getRadius, CylinderToolSettings::setRadius);

    public static final NumberInput<CylinderToolSettings> THICKNESS = NumberInput.consumer(
            Material.BARREL, NamedTextColor.LIGHT_PURPLE,
            Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.thickness.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.thickness.lore")),
            CylinderGenSettings.DEFAULT_THICKNESS, 1, CylinderGenSettings.MAX_THICKNESS,
            CylinderToolSettings::getThickness, CylinderToolSettings::setThickness);

    public static final ToolToggle<CylinderToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.hollow.lore")),
            CylinderToolSettings::isHollow, CylinderToolSettings::setHollow);

    public static final ToolToggle<CylinderToolSettings> EVEN = new ToolToggle<>(
            Material.KELP, Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.centered.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.centered.lore")),
            CylinderToolSettings::isEven, CylinderToolSettings::setEven);

    public static final ToolToggle<CylinderTool.Preferences> ANIMATE = new ToolToggle<>(
            Material.EMERALD_BLOCK, Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.animate.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.animate.lore")),
            CylinderTool.Preferences::isAnimatePreview, CylinderTool.Preferences::setAnimatePreview);

    public CylinderToolMenu(CylinderTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    public CylinderToolSettings getItemBound() {
        return tool.getItemBound(itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, RADIUS).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.shorthand.radius")));
        reg(14, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, THICKNESS).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.cylinder.menu.cylinder-tool-menu.shorthand.thickness")));
        regSettingToggle(16, EVEN);

        regSettingToggle(28, HOLLOW);
        regPreferenceToggle(30, ANIMATE);
        reg(32, SnipeVisibilityButton::new);
        reg(34, new SnipeSettingsMenu(this));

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
