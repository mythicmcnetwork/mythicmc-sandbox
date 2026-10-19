package com.mythicmc.sandboxmc.build.tools.impl.shape.disc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscToolSettings;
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


public class DiscToolMenu extends CreativeToolMenu<DiscTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<DiscToolSettings> DISC_RADIUS = NumberInput.consumer(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.radius.lore")),
            DiscTool.DEFAULT_RADIUS, 1, 90,
            DiscToolSettings::getRadius, (s, value) -> s.setRadius(value.intValue()));

    public static final ToolToggle<DiscToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.ring.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.ring.lore")),
            DiscToolSettings::isHollow, DiscToolSettings::setHollow);

    public static final ToolToggle<DiscTool.Preferences> ANIMATE = new ToolToggle<>(
            Material.LAPIS_BLOCK, Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.animate.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.disc.menu.disc-tool-menu.animate.lore")),
            DiscTool.Preferences::isAnimatePreview, DiscTool.Preferences::setAnimatePreview);

    public DiscToolMenu(DiscTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, DISC_RADIUS).withCloseOnSet());
        regSettingToggle(14, HOLLOW);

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
