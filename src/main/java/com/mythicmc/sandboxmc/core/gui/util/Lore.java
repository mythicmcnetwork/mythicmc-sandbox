package com.mythicmc.sandboxmc.core.gui.util;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Lore {
    private final List<Component> lines = new ArrayList<>();

    public Lore add(Component component) {
        lines.add(component);
        return this;
    }

    public Lore add(String mm) {
        return add(MiniText.mm(mm));
    }

    public Lore addEmpty() {
        return add(Component.empty());
    }

    public Lore wrap(String mm) {
        lines.addAll(MiniText.wrap(mm));
        return this;
    }

    public Lore addWrapped(String mm) {
        lines.addAll(MiniText.wrap(mm));
        return this;
    }

    public Lore add(Lore lore) {
        lines.addAll(lore.lines());
        return this;
    }

    public List<Component> lines() {
        return Collections.unmodifiableList(lines);
    }

    public List<Component> asList() {
        return lines();
    }
}
