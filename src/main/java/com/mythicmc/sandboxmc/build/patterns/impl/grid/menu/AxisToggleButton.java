package com.mythicmc.sandboxmc.build.patterns.impl.grid.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridAxis;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu.CubeDimensionButton;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class AxisToggleButton extends ToggleButton {
    private final GridPatternMenu menu;
    private final Axis axis;

    private static final ToolDataType DATA_TYPE = ToolDataType.PATTERN_BOUND;

    public AxisToggleButton(GridPatternMenu menu, Axis axis) {
        this.menu = menu;
        this.axis = axis;
    }

    @Override
    public boolean isEnabled(Player player) {
        return menu.getPattern().getAxis(axis).enabled();
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);
        GridPattern pattern = menu.getPattern();
        GridAxis gridAxis = pattern.getAxis(axis).withEnabled(enabled);
        pattern = pattern.withAxis(gridAxis);
        menu.updateAndDisplay(player, pattern);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.patterns.impl.grid.menu.axis-toggle-button.toggled-on", "name", getName()))
                : MiniText.mm(Strings.text("build.patterns.impl.grid.menu.axis-toggle-button.toggled-off", "name", getName()));

        double pitch = newValue ? 1.9 : 1.5;
        DATA_TYPE.sendMsg(player, msg, SoundEvent.BLOCK_NOTE_BLOCK_PLING, pitch);

        menu.reload().display(player.getPlayer());
    }

    @Override
    public ItemBuilder2 getIcon(boolean enabled) {
        ResolvableProfile headProfile = CubeDimensionButton.getHead(axis);
        return MenuStack.ofHead(headProfile);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return Material.WOODEN_AXE;
    }

    @Override
    public String getName() {
        return Strings.text("build.patterns.impl.grid.menu.axis-toggle-button.axis-name", "axis", axis.name());
    }

    @Override
    public List<Component> getDescription() {
        return MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.axis-toggle-button.description"));
    }
}
