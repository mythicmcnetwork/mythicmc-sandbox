package com.mythicmc.sandboxmc.build.tools.impl.shape.torus.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusToolSettings;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;


public class TorusToolMenu extends CreativeToolMenu<TorusTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<TorusToolSettings> TORUS_RADIUS = NumberInput.consumer(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.radius.lore")),
            TorusTool.DEFAULT_RADIUS, 1, 90,
            TorusToolSettings::getRadius, (s, value) -> s.setRadius(value.intValue()));

    public static final NumberInput<TorusToolSettings> TORUS_TUBE = NumberInput.consumer(
            Material.HONEYCOMB, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.tube.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.tube.lore")),
            TorusTool.DEFAULT_TUBE, 1, 45,
            TorusToolSettings::getTube, (s, value) -> s.setTube(value.intValue()));

    public static final ToolToggle<TorusToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.hollow.lore")),
            TorusToolSettings::isHollow, TorusToolSettings::setHollow);

    public static final ToolToggle<TorusTool.Preferences> ANIMATE = new ToolToggle<>(
            Material.LAPIS_BLOCK, Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.animate.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.torus.menu.torus-tool-menu.animate.lore")),
            TorusTool.Preferences::isAnimatePreview, TorusTool.Preferences::setAnimatePreview);

    public TorusToolMenu(TorusTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, TORUS_RADIUS).withCloseOnSet());
        reg(14, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, TORUS_TUBE).withCloseOnSet());
        regSettingToggle(16, HOLLOW);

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
