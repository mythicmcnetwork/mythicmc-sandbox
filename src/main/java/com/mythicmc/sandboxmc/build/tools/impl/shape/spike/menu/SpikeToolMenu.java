package com.mythicmc.sandboxmc.build.tools.impl.shape.spike.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.shape.rotation.ShapeRotationButton;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work.SpikeGenSettings;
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


public class SpikeToolMenu extends CreativeToolMenu<SpikeTool> {
    private final ToolPatternSelectionButton patternSelection;

    private static final int PATTERN_SELECTION_SLOT = 10;

    public static final NumberInput<SpikeToolSettings> RADIUS = NumberInput.consumer(
            Material.NAUTILUS_SHELL, SpikeTool.TEXT_COLOR,
            Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.radius.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.radius.lore")),
            SpikeGenSettings.DEFAULT_RADIUS, 1, SpikeGenSettings.MAX_RADIUS,
            SpikeToolSettings::getRadius, (s, value) -> s.setRadius(value.intValue()));

    public static final NumberInput<SpikeToolSettings> HEIGHT = NumberInput.consumer(
            Material.BAMBOO, NamedTextColor.GREEN,
            Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.height.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.height.lore")),
            SpikeGenSettings.DEFAULT_HEIGHT, 1, SpikeGenSettings.MAX_HEIGHT,
            SpikeToolSettings::getHeight, (s, value) -> s.setHeight(value.intValue()));

    public static final NumberInput<SpikeToolSettings> CHUNKINESS = NumberInput.consumer(
            Material.DRIPSTONE_BLOCK, NamedTextColor.GOLD,
            Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.chunkiness.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.chunkiness.lore")),
            SpikeGenSettings.DEFAULT_CHUNKINESS, 1, SpikeGenSettings.MAX_CHUNKINESS,
            SpikeToolSettings::getChunkiness, (s, value) -> s.setChunkiness(value.intValue()));

    public static final NumberInput<SpikeToolSettings> CUSTOM_ANGLE = NumberInput.consumer(
            Material.CLOCK, NamedTextColor.YELLOW,
            Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.custom-angle.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.custom-angle.lore")),
            0, 0, 360,
            SpikeToolSettings::getCustomAngle, (s, value) -> s.setCustomAngle(value.intValue()));

    public static final ToolToggle<SpikeToolSettings> HOLLOW = new ToolToggle<>(
            Material.GLASS, Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.hollow.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.hollow.lore")),
            SpikeToolSettings::isHollow, SpikeToolSettings::setHollow);

    public static final ToolToggle<SpikeToolSettings> CENTERED = new ToolToggle<>(
            Material.KELP, Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.centered.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.centered.lore")),
            SpikeToolSettings::isCentered, SpikeToolSettings::setCentered);

    public static final ToolToggle<SpikeTool.Preferences> ANIMATE = new ToolToggle<>(
            Material.LAPIS_BLOCK, Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.animate.name"),
            MiniText.wrap(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.animate.lore")),
            SpikeTool.Preferences::isAnimatePreview, SpikeTool.Preferences::setAnimatePreview);

    public SpikeToolMenu(SpikeTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelection = new ToolPatternSelectionButton(this, PATTERN_SELECTION_SLOT, tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECTION_SLOT, patternSelection);
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, RADIUS).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.shorthand.radius")));
        reg(14, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, HEIGHT).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.shorthand.height")));
        reg(16, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, CHUNKINESS).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.shorthand.chunkiness")));

        reg(21, (Integer slot) -> ShapeRotationButton.create(slot, tool, getItemRef(), SpikeToolSettings::getRotationMode, SpikeToolSettings::setRotationMode));
        reg(23, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, CUSTOM_ANGLE).withCloseOnSet().withShortHand(Strings.text("build.tools.impl.shape.spike.menu.spike-tool-menu.shorthand.angle")));

        regSettingToggle(28, HOLLOW);
        regSettingToggle(30, CENTERED);
        regPreferenceToggle(32, ANIMATE);
        reg(34, SnipeVisibilityButton::new);
        reg(size.bottomCenter(), new SnipeSettingsMenu(this));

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
