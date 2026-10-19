package com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

public class GradientDirectionButton implements ChestButton {
    private static final List<Direction> DIRECTIONS = List.of(
            new Direction(Axis.Y, true),
            new Direction(Axis.Y, false),
            new Direction(Axis.X, false),
            new Direction(Axis.X, true),
            new Direction(Axis.Z, false),
            new Direction(Axis.Z, true));

    private record Direction(Axis axis, boolean reversed) {
    }

    private final GradientPatternMenu menu;

    public GradientDirectionButton(GradientPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        GradientPattern gradient = menu.getPattern();

        int current = indexOf(gradient);
        int step = click.isRightClick() ? -1 : 1;
        int next = Math.floorMod(current + step, DIRECTIONS.size());
        Direction direction = DIRECTIONS.get(next);

        GradientPattern updated = gradient.withDirection(direction.axis(), direction.reversed());
        menu.updateAndDisplay(player, updated);

        ToolDataType.PATTERN_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.runs-now",
                "direction", updated.directionLabel().toLowerCase())));
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_PLING, Pitch.range(next, 0, DIRECTIONS.size()), 0.7);
    }

    private int indexOf(GradientPattern gradient) {
        for (int i = 0; i < DIRECTIONS.size(); ++i) {
            Direction direction = DIRECTIONS.get(i);
            if (direction.axis() == gradient.getAxis() && direction.reversed() == gradient.isReversed()) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public ItemStack renderButton(Player player) {
        GradientPattern gradient = menu.getPattern();
        int current = indexOf(gradient);

        Component name = MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.subtitle")));
        lore.addEmpty();
        lore.wrap(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.description"));
        lore.addEmpty();
        for (int i = 0; i < DIRECTIONS.size(); ++i) {
            Direction direction = DIRECTIONS.get(i);
            String label = label(direction);
            lore.add(MiniText.mm(i == current
                    ? Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.option-selected", "label", label)
                    : Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.option-unselected", "label", label)));
        }
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.click-cycle"));
        lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.click-cycle-back"));

        return MenuStack.of(Material.COMPASS).name(name).lore(lore).hideFlags().build();
    }

    private static String label(Direction direction) {
        return switch (direction.axis()) {
            case X -> direction.reversed() ? Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.x-reversed")
                    : Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.x-forward");
            case Y -> direction.reversed() ? Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.y-reversed")
                    : Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.y-forward");
            case Z -> direction.reversed() ? Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.z-reversed")
                    : Strings.text("build.patterns.impl.gradient.menu.gradient-direction-button.label.z-forward");
        };
    }
}
