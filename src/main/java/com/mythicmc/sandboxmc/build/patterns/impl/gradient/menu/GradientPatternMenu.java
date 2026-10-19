package com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.menu.patterns.CopyPatternToInventoryButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.PatternNumberButton;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.patterns.menu.EditPatternMenu;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.item.Material;

public class GradientPatternMenu extends EditPatternMenu<GradientPattern> {
    private static final int ROW_FIRST_SLOT = 18;

    public static final NumberInput<GradientPattern> DITHER = NumberInput.functionInt(
            Material.GUNPOWDER, NamedTextColor.AQUA, Strings.text("build.patterns.impl.gradient.menu.gradient-pattern-menu.dithering-title"),
            MiniText.wrap(Strings.text("build.patterns.impl.gradient.menu.gradient-pattern-menu.dithering-description")),
            GradientPattern.DEFAULT_DITHER, GradientPattern.MIN_DITHER, GradientPattern.MAX_DITHER,
            GradientPattern::getDither, GradientPattern::withDither);

    public GradientPatternMenu(ChestMenu parent, GradientPattern pattern, CreativeConsumer<CreativePattern> update) {
        super(parent, pattern, update);
        setBreadcrumbs(parent, Strings.text("build.patterns.impl.gradient.menu.gradient-pattern-menu.breadcrumb-title"),
                Strings.text("build.patterns.impl.gradient.menu.gradient-pattern-menu.breadcrumb-subtitle"));
    }

    @Override
    protected void registerButtons() {
        int steps = pattern.stepCount();
        int centred = (GradientPattern.MAX_STEPS - steps) / 2;
        for (int slot = 0; slot < GradientPattern.MAX_STEPS; ++slot) {
            int step = slot - centred;
            reg(ROW_FIRST_SLOT + slot, step >= 0 && step < steps
                    ? new GradientStepButton(this, step)
                    : new AddGradientBlockButton(this));
        }

        reg(38, new GradientDirectionButton(this));
        reg(42, (Integer slot) -> new PatternNumberButton<>(slot, this, DITHER)
                .withShortHand(Strings.text("build.patterns.impl.gradient.menu.gradient-pattern-menu.dithering-title")));

        reg().goBack(parent);
        reg().breadcrumbs();
        reg(size.bottomCenter() - 1, new SaveGradientButton(this));
        reg(size.bottomCenter() + 1, new CopyPatternToInventoryButton(pattern));
    }

    /** Keeps the fallback range on the selection: a flood fill or laser has no shape to measure. */
    @Override
    public void updateAndDisplay(BuildPlayer player, GradientPattern updated) {
        super.updateAndDisplay(player, fittedToSelection(player, updated));
    }

    private static GradientPattern fittedToSelection(BuildPlayer player, GradientPattern gradient) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            return gradient;
        }

        BoundingBox cuboid = selection.getCuboid();
        Axis axis = gradient.getAxis();
        Point start = cuboid.relativeStart();

        int from = (int) Math.round(axis.get(start));
        int length = (int) Math.round(switch (axis) {
            case X -> cuboid.width();
            case Y -> cuboid.height();
            case Z -> cuboid.depth();
        });
        return gradient.withSpan(from, from + Math.max(0, length - 1));
    }
}
