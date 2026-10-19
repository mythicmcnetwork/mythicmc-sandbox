package com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondToolSettings;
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


public class DiamondToolMenu extends CreativeToolMenu<DiamondTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<DiamondToolSettings> DIAMOND_RADIUS = NumberInput.consumer(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.radius.lore")),
            DiamondTool.DEFAULT_RADIUS, 1, 90,
            DiamondToolSettings::getRadius, (s, value) -> s.setRadius(value.intValue()));

    public static final ToolToggle<DiamondToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.hollow.lore")),
            DiamondToolSettings::isHollow, DiamondToolSettings::setHollow);

    public static final ToolToggle<DiamondToolSettings> CENTERED = new ToolToggle<>(
            Material.KELP, Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.centered.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.centered.lore")),
            DiamondToolSettings::isCentered, DiamondToolSettings::setCentered);

    public static final ToolToggle<DiamondTool.Preferences> ANIMATE = new ToolToggle<>(
            Material.LAPIS_BLOCK, Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.animate.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.diamond.menu.diamond-tool-menu.animate.lore")),
            DiamondTool.Preferences::isAnimatePreview, DiamondTool.Preferences::setAnimatePreview);

    public DiamondToolMenu(DiamondTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, DIAMOND_RADIUS).withCloseOnSet());
        regSettingToggle(14, HOLLOW);
        regSettingToggle(16, CENTERED);

        regPreferenceToggle(29, ANIMATE);
        reg(31, SnipeVisibilityButton::new);
        reg(33, new SnipeSettingsMenu(this));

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
