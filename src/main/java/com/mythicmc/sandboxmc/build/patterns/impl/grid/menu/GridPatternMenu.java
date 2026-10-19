package com.mythicmc.sandboxmc.build.patterns.impl.grid.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.PatternNumberButton;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridAxis;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridPattern;
import com.mythicmc.sandboxmc.build.patterns.menu.EditPatternMenu;
import com.mythicmc.sandboxmc.build.patterns.menu.PatternWithinPattern;
import com.mythicmc.sandboxmc.build.patterns.menu.SelectPatternWithinPatternButton;
import com.mythicmc.sandboxmc.build.patterns.menu.toggle.PatternToggleButton;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class GridPatternMenu extends EditPatternMenu<GridPattern> {
    public static final PatternWithinPattern<GridPattern> LINES = new PatternWithinPattern<>(
            Material.NETHER_BRICK_FENCE, Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.lines-title"),
            MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.lines-description")),
            GridPattern::getLines, GridPattern::withLines);

    public static final PatternWithinPattern<GridPattern> IN_BETWEEN = new PatternWithinPattern<>(
            Material.CHISELED_NETHER_BRICKS, Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.in-between-title"),
            MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.in-between-description")),
            GridPattern::getInBetween, GridPattern::withInBetween);

    public static final ToolToggle<GridPattern> OPEN = new ToolToggle<>(
            Material.IRON_TRAPDOOR, Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.open-title"),
            MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.open-description")),
            GridPattern::isOpen, GridPattern::withOpen);

    public GridPatternMenu(ChestMenu parent, GridPattern pattern, CreativeConsumer<CreativePattern> update) {
        super(parent, pattern, update);
    }

    @Override
    protected void registerButtons() {
        reg(10, new SelectPatternWithinPatternButton<>(this, LINES));
        reg(11, new SelectPatternWithinPatternButton<>(this, IN_BETWEEN));
        reg(12, new SwapGridPatternsButton(this));

        reg(29, new PatternToggleButton<>(this, OPEN));

        reg(14, new AxisToggleButton(this, Axis.X));
        if (pattern.getAxis(Axis.X).enabled()) {
            reg(15, (Integer slot) -> new PatternNumberButton<>(slot, this, axisSpacing(Axis.X)));
            reg(16, (Integer slot) -> new PatternNumberButton<>(slot, this, axisOffset(Axis.X)));
        }

        reg(23, new AxisToggleButton(this, Axis.Y));
        if (pattern.getAxis(Axis.Y).enabled()) {
            reg(24, (Integer slot) -> new PatternNumberButton<>(slot, this, axisSpacing(Axis.Y)));
            reg(25, (Integer slot) -> new PatternNumberButton<>(slot, this, axisOffset(Axis.Y)));
        }

        reg(32, new AxisToggleButton(this, Axis.Z));
        if (pattern.getAxis(Axis.Z).enabled()) {
            reg(33, (Integer slot) -> new PatternNumberButton<>(slot, this, axisSpacing(Axis.Z)));
            reg(34, (Integer slot) -> new PatternNumberButton<>(slot, this, axisOffset(Axis.Z)));
        }

        reg(42, new SetAllAxisSpacingButton(this));
    }

    private static NumberInput<GridPattern> axisSpacing(Axis axis) {
        return NumberInput.functionInt(
                Material.VINE, NamedTextColor.AQUA,
                Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.spacing-title", "axis", axis.name()),
                MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.spacing-description", "axis", axis.name())),
                GridAxis.DEFAULT_SPACING, 1, GridAxis.MAX_SPACING,
                pattern -> pattern.getAxis(axis).spacing(),
                (pattern, value) -> {
                    GridAxis gridAxis = pattern.getAxis(axis).withSpacing(value);
                    return pattern.withAxis(gridAxis);
                }
        );
    }

    private static NumberInput<GridPattern> axisOffset(Axis axis) {
        return NumberInput.functionInt(
                Material.BAMBOO, NamedTextColor.AQUA,
                Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.offset-title", "axis", axis.name()),
                MiniText.wrap(Strings.text("build.patterns.impl.grid.menu.grid-pattern-menu.offset-description", "axis", axis.name())),
                GridAxis.DEFAULT_OFFSET, 1, GridAxis.MAX_OFFSET,
                pattern -> pattern.getAxis(axis).offset(),
                (pattern, value) -> {
                    GridAxis gridAxis = pattern.getAxis(axis).withOffset(value);
                    return pattern.withAxis(gridAxis);
                }
        );
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
