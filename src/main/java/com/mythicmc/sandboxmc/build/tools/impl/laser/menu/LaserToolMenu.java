package com.mythicmc.sandboxmc.build.tools.impl.laser.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserTool;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.LaserModeType;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class LaserToolMenu extends CreativeToolMenu<LaserTool> {
    private final ToolPatternSelectionButton patternSelect;

    private static final int PATTERN_SELECT_SLOT = 10;

    public static final NumberInput<LaserToolSettings> LASER_RADIUS = NumberInput.consumerInt(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.laser.menu.laser-tool-menu.radius.title"),
            MiniText.wrap(Strings.text("build.tools.impl.laser.menu.laser-tool-menu.radius.description")),
            1, 1, 7,
            LaserToolSettings::getRadius, LaserToolSettings::setRadius);

    public static final NumberInput<LaserToolSettings> LASER_OFFSET = NumberInput.consumer(
            Material.VAULT, NamedTextColor.GREEN,
            Strings.text("build.tools.impl.laser.menu.laser-tool-menu.offset.title"),
            MiniText.wrap(Strings.text("build.tools.impl.laser.menu.laser-tool-menu.offset.description")),
            2, 1, 9,
            LaserToolSettings::getOffset, LaserToolSettings::setOffset);

    public LaserToolMenu(LaserTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.patternSelect = new ToolPatternSelectionButton(this, PATTERN_SELECT_SLOT);
    }

    @Override
    protected void registerButtons() {
        reg(PATTERN_SELECT_SLOT, (Integer slot) -> new ToolPatternSelectionButton(this, slot));

        LaserToolSettings settings = tool.getItemBound(itemRef);

        Cycle<LaserModeType> cycle = new Cycle<>(LaserModeType.values());
        cycle.select(settings.getMode());
        reg(12, (Integer slot) -> new CycleButton<>(cycle, slot)
                .withIcon(Material.WARPED_FUNGUS)
                .withTitle(MiniText.mm(Strings.text("build.tools.impl.laser.menu.laser-tool-menu.mode.title")))
                .withDescription(MiniText.wrap(Strings.text("build.tools.impl.laser.menu.laser-tool-menu.mode.description")))
                .withOnClick((p, mode) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    tool.editItemBound(player, itemRef, s -> s.setMode(mode));

                    player.msg().send(MsgCat.TOOL, NamedTextColor.RED,
                            Strings.text("build.tools.impl.laser.menu.laser-tool-menu.mode.switched-title"), MiniText.mm(Strings.text("build.tools.impl.laser.menu.laser-tool-menu.mode.switched", "mode", String.valueOf(mode.label()))),
                            SoundEvent.ENTITY_MOOSHROOM_CONVERT, Pitch.rng(1.85, 0.15), 0.4);
                }));

        reg(14, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, LASER_RADIUS).withCloseOnSet());
        reg(16, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, LASER_OFFSET));

        reg(31, new SnipeSettingsMenu(this));

    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        patternSelect.clickPlayerInventory(event);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
