package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.build.menu.patterns.CopyPatternToInventoryButton;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry.AddWeightedEntryButton;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry.WeightedEntryMenu;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.List;
import java.util.stream.Collectors;

public class WeightedPatternMenu extends ChestMenu {
    private final ChestMenu parent;

    private WeightedPattern pattern;
    private final CreativeConsumer<CreativePattern> update;

    public WeightedPatternMenu(ChestMenu parent, WeightedPattern pattern, CreativeConsumer<CreativePattern> update) {
        super(Strings.text("build.patterns.impl.weighted.menu.weighted-pattern-menu.title"));
        this.parent = parent;
        this.pattern = pattern;
        this.update = update;

        setBreadcrumbs(parent, Strings.text("build.patterns.impl.weighted.menu.weighted-pattern-menu.title"),
                Strings.text("build.patterns.impl.weighted.menu.weighted-pattern-menu.breadcrumb"));
    }

    public WeightedPattern getPattern() {
        return pattern;
    }

    public void update(BuildPlayer player, WeightedPattern updated) {
        this.pattern = updated;
        update.accept(player, updated);
    }

    public void updateAndDisplay(BuildPlayer player, WeightedPattern updated) {
        update(player, updated);
        reload().display(player.getPlayer());
    }

    @Override
    protected void registerButtons() {
        List<WeightedEntry<CreativePattern>> entries = pattern.getChildrenAndWeights();

        List<ChestButton> buttons = entries.stream()
                .map(entry -> new WeightedEntryMenu(this, entry))
                .collect(Collectors.toList());

        if (entries.size() < WeightedPattern.MAX_ENTRIES) {
            buttons.add(new AddWeightedEntryButton(this));
        }

        ChestLayouts.INSIDE.distribute(buttons, this::reg);

        reg().breadcrumbs();
        reg(size.bottomCenter(), new GoBackButton(parent));
        reg(size.bottomCenter() + 1, new CopyPatternToInventoryButton(pattern));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
