package com.mythicmc.sandboxmc.core.gui;

import net.kyori.adventure.text.Component;
import net.minestom.server.inventory.InventoryType;

import java.util.function.BiFunction;

/**
 * One place every menu title passes through on its way into a window, so a decorator can dress all
 * of them the same way, such as a resource pack frame drawn into the title. Nothing installs one
 * today. Both menu paths ({@link ChestMenu#windowTitle} and {@link Menu})
 * call {@link #decorate} where a title goes into a window, on open and on every re-title, and nowhere
 * else, so a title reused as text (a Back button's label) stays plain. Without a decorator a title is
 * sent as it is.
 */
public final class MenuTitles {

    private static volatile BiFunction<InventoryType, Component, Component> decorator = (type, title) -> title;

    private MenuTitles() {
    }

    public static void setDecorator(BiFunction<InventoryType, Component, Component> decorator) {
        MenuTitles.decorator = decorator;
    }

    public static Component decorate(InventoryType type, Component title) {
        return decorator.apply(type, title);
    }
}
