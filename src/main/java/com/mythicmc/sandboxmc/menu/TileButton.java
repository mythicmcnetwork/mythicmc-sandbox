package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** A menu tile: what it shows, rendered on every draw, and what a click does. */
public record TileButton(Function<Player, ItemStack> render, BiConsumer<Player, ButtonClick> click)
        implements ChestButton {

    /** Left click runs {@code onLeft}; right click does nothing. */
    public TileButton(ItemStack item, @Nullable Consumer<Player> onLeft) {
        this(item, onLeft, null);
    }

    public TileButton(ItemStack item, @Nullable Consumer<Player> onLeft, @Nullable Consumer<Player> onRight) {
        this(p -> item, (p, click) -> {
            Consumer<Player> handler = click.isRightClick() ? onRight : onLeft;
            if (handler != null) {
                handler.accept(p);
            }
        });
    }

    /** Any click runs {@code onClick}. */
    static TileButton any(ItemStack item, Consumer<Player> onClick) {
        return new TileButton(p -> item, (p, click) -> onClick.accept(p));
    }

    /** Any click runs {@code onClick}; the item is rebuilt on every draw. */
    static TileButton any(Supplier<ItemStack> render, Consumer<Player> onClick) {
        return new TileButton(p -> render.get(), (p, click) -> onClick.accept(p));
    }

    static TileButton live(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) {
        return new TileButton(p -> render.get(), click);
    }

    @Override
    public ItemStack renderButton(Player player) {
        return render.apply(player);
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        this.click.accept(player, click);
    }
}
