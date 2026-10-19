package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * An imperative {@link Menu} for complex screens that don't fit the subclass model: pass a
 * builder that populates slots, and it runs on every open and refresh. Routing still goes
 * through {@link Menus}, so a menu built this way needs no bespoke listener of its own.
 *
 * <p>Use it for a screen with lots of one-off controls whose layout is easier to express
 * procedurally than as {@code entries()}/{@code header()} overrides. For a plain list, prefer {@link PaginatedMenu}; for a yes/no,
 * {@link ConfirmMenu}.</p>
 *
 * <pre>{@code
 * new BuiltMenu(player, "<dark_gray>" + Text.smallCaps("Warps"), 6, m -> {
 *     m.put(20, icon, click -> warp(player));
 *     m.close();            // shared Close in the bottom-middle
 * }).open();
 * }</pre>
 */
public final class BuiltMenu extends Menu {

    /** What a build runs inside, so a timed refresh reads in the viewer's language like the first draw. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override void close();
    }

    private static volatile Function<Player, Scope> scope = viewer -> () -> { };

    /** Set once at boot when strings resolve per viewer. Nothing sets it today, so the scope is a no-op. */
    public static void renderScope(Function<Player, Scope> scope) {
        BuiltMenu.scope = scope;
    }

    private final Consumer<BuiltMenu> builder;

    public BuiltMenu(Player viewer, String title, int rows, Consumer<BuiltMenu> builder) {
        super(viewer, title, rows);
        this.builder = builder;
    }

    @Override
    protected void build() {
        try (Scope ignored = scope.apply(viewer)) {
            builder.accept(this);
        }
    }

    /** Place an item with a click handler. Exposes the protected {@link Menu#set}. */
    public void put(int slot, ItemStack item, Consumer<ClickType> onClick) {
        set(slot, item, onClick);
    }

    /** Place a display-only item (no click handler). */
    public void put(int slot, ItemStack item) {
        set(slot, item);
    }

    /** Place the shared Close button in the bottom-middle. */
    public void close() {
        placeClose();
    }

    /** Place the shared Back button (left of Close), named for its destination. */
    public void back(String destinationName, Runnable onBack) {
        placeBack(destinationName, onBack);
    }
}
