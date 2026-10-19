package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class EnumPickerMenu<E> extends PaginatedMenu<E> {

    private static final int ROWS = 6;

    private final String baseTitle;
    private final List<E> values;
    private final E current;
    private final Function<E, String> namer;
    private final Function<E, Material> iconer;
    private final BiConsumer<Player, E> onPick;
    private final Consumer<Player> back;

    public EnumPickerMenu(String baseTitle, List<E> values, int page, E current,
                          Function<E, String> namer, Function<E, Material> iconer,
                          BiConsumer<Player, E> onPick, Consumer<Player> back) {
        super(ROWS, Style.TITLE + Style.smallCaps(baseTitle), values, page);
        this.baseTitle = baseTitle;
        this.values = values;
        this.current = current;
        this.namer = namer;
        this.iconer = iconer;
        this.onPick = onPick;
        this.back = back;
    }

    @Override
    protected ItemStack render(E value, int globalIndex) {
        ItemBuilder tile = new ItemBuilder(iconer.apply(value))
                .name("&f" + Style.smallCaps(namer.apply(value)));
        if (value.equals(current)) {
            tile.lore(Strings.text("menu.enum-picker-menu.current-value"));
        } else {
            tile.lore(Style.CTA + Style.smallCaps(Strings.text("menu.enum-picker-menu.click-to-select")));
        }
        return tile.build();
    }

    @Override
    protected void onClick(Player player, E value, int globalIndex) {
        if (value.equals(current)) {
            Sounds.fail(player);
            return;
        }
        onPick.accept(player, value);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new EnumPickerMenu<>(baseTitle, values, targetPage, current, namer, iconer, onPick, back).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                .name(Style.NAV + Style.smallCaps(Strings.text("menu.enum-picker-menu.back"))).build(),
                player -> { Sounds.click(player); back.accept(player); });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
