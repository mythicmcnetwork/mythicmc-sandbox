package com.mythicmc.sandboxmc.build.tools.impl.shape.helix.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.rotation.ShapeRotationButton;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;


public class HelixToolMenu extends CreativeToolMenu<HelixTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<HelixToolSettings> RADIUS = NumberInput.consumerInt(
            Material.NAUTILUS_SHELL, HelixTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.radius.lore")),
            HelixTool.DEFAULT_RADIUS, 1, HelixTool.MAX_RADIUS,
            HelixToolSettings::getRadius, HelixToolSettings::setRadius);

    public static final NumberInput<HelixToolSettings> STRETCH = NumberInput.consumerInt(
            Material.SLIME_BALL, HelixTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.stretch.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.stretch.lore")),
            HelixTool.DEFAULT_STRETCH, 1, HelixTool.MAX_STRETCH,
            HelixToolSettings::getStretch, HelixToolSettings::setStretch);

    public static final NumberInput<HelixToolSettings> HEIGHT = NumberInput.consumerInt(
            Material.LADDER, HelixTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.height.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.height.lore")),
            HelixTool.DEFAULT_HEIGHT, 1, HelixTool.MAX_HEIGHT,
            HelixToolSettings::getHeight, HelixToolSettings::setHeight);

    public static final NumberInput<HelixToolSettings> THICKNESS = NumberInput.consumerInt(
            Material.STRING, HelixTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.thickness.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.thickness.lore")),
            HelixTool.DEFAULT_THICKNESS, 1, HelixTool.MAX_THICKNESS,
            HelixToolSettings::getThickness, HelixToolSettings::setThickness);

    public static final NumberInput<HelixToolSettings> CUSTOM_ANGLE = NumberInput.consumerInt(
            Material.CLOCK, HelixTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.custom-angle.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.helix.menu.helix-tool-menu.custom-angle.lore")),
            0, 0, 360,
            HelixToolSettings::getCustomAngle, HelixToolSettings::setCustomAngle);

    public HelixToolMenu(HelixTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, RADIUS).withCloseOnSet());
        reg(14, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, STRETCH).withCloseOnSet());
        reg(16, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, HEIGHT).withCloseOnSet());

        reg(20, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, THICKNESS).withCloseOnSet());
        reg(22, (Integer slot) -> ShapeRotationButton.create(slot, tool, getItemRef(), HelixToolSettings::getRotationMode, HelixToolSettings::setRotationMode));
        reg(24, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, CUSTOM_ANGLE).withCloseOnSet());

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
