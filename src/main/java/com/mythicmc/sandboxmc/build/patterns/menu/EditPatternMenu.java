package com.mythicmc.sandboxmc.build.patterns.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;

public abstract class EditPatternMenu<T extends CreativePattern> extends ChestMenu {
    protected final ChestMenu parent;
    private final CreativeConsumer<CreativePattern> update;

    protected T pattern;

    public EditPatternMenu(ChestMenu parent, T pattern, CreativeConsumer<CreativePattern> update) {
        super(Strings.text("build.patterns.menu.edit-pattern-menu.title", "name", pattern.getType().getName()));
        this.parent = parent;
        this.pattern = pattern;
        this.update = update;
    }

    public T getPattern() {
        return pattern;
    }

    public void updateAndDisplay(BuildPlayer player, T updatedPattern) {
        this.pattern = updatedPattern;
        update.accept(player, updatedPattern);
        reload().display(player.getPlayer());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
