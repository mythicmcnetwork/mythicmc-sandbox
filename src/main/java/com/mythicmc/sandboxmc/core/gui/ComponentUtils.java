package com.mythicmc.sandboxmc.core.gui;

import net.kyori.adventure.text.Component;

public final class ComponentUtils {
    private ComponentUtils() {
    }

    public static Component append(Component base, Component suffix) {
        return base.append(suffix);
    }
}
