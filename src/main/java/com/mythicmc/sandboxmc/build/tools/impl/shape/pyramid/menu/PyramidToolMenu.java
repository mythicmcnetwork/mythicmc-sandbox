package com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.PyramidTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.PyramidToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.work.PyramidGenSettings;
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


public class PyramidToolMenu extends CreativeToolMenu<PyramidTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 11;

    public static final ToolToggle<PyramidToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.hollow.lore")),
            PyramidToolSettings::isHollow, PyramidToolSettings::setHollow);

    public static final ToolToggle<PyramidToolSettings> UPSIDE_DOWN = new ToolToggle<>(
            Material.HOPPER, Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.upside-down.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.upside-down.lore")),
            PyramidToolSettings::isUpsideDown, PyramidToolSettings::setUpsideDown);

    public static final NumberInput<PyramidToolSettings> STEPS = NumberInput.consumerInt(
            Material.SANDSTONE_STAIRS, NamedTextColor.YELLOW,
            Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps.lore")),
            PyramidGenSettings.DEFAULT_STEP, 1, PyramidGenSettings.MAX_STEPS,
            PyramidToolSettings::getSteps, PyramidToolSettings::setSteps);

    public static final NumberInput<PyramidToolSettings> STEPS_HEIGHT = NumberInput.consumerInt(
            Material.SANDSTONE, NamedTextColor.YELLOW,
            Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps-height.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps-height.lore")),
            PyramidGenSettings.DEFAULT_STEP_HEIGHT, 1, PyramidGenSettings.MAX_STEP_HEIGHT,
            PyramidToolSettings::getStepHeight, PyramidToolSettings::setStepHeight);

    public static final NumberInput<PyramidToolSettings> STEPS_LENGTH = NumberInput.consumerInt(
            Material.SANDSTONE_SLAB, NamedTextColor.YELLOW,
            Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps-length.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-tool-menu.steps-length.lore")),
            PyramidGenSettings.DEFAULT_STEP_LENGTH, 1, PyramidGenSettings.MAX_STEP_LENGTH,
            PyramidToolSettings::getStepLength, PyramidToolSettings::setStepLength);

    public PyramidToolMenu(PyramidTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    public PyramidToolSettings getItemBound() {
        return tool.getItemBound(itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);

        reg(13, (Integer slot) -> new PyramidStepsButton(slot, this, STEPS));
        reg(15, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, STEPS_HEIGHT));
        reg(16, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, STEPS_LENGTH));

        regSettingToggle(28, HOLLOW);
        regSettingToggle(30, UPSIDE_DOWN);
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
