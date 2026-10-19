package com.mythicmc.sandboxmc.core.gui.listing;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayout;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.core.gui.listing.filter.MenuFilter;
import com.mythicmc.sandboxmc.core.gui.listing.filter.MenuFilterGroup;
import com.mythicmc.sandboxmc.core.gui.listing.search.MenuSearch;
import com.mythicmc.sandboxmc.core.gui.listing.search.MenuSearchButton;
import com.mythicmc.sandboxmc.core.gui.listing.sort.MenuSort;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import net.kyori.adventure.text.Component;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;


public class MenuList<T> {
    private final ChestMenu menu;
    private final MenuPagination pagination;
    private final BiFunction<Integer, T, ChestButton> buttonFunction;

    private final List<MenuFilterGroup<T>> filterGroups = new ArrayList<>();
    private final Cycle<MenuSort<T>> sorts = new Cycle<>();
    private MenuSearch<T> search = null;

    private Consumer<CycleButton<MenuSort<T>>> sortButtonModifier = button ->
            button.withTitleKey("gui.sort").withIcon(Material.HOPPER);

    public MenuList(ChestMenu menu, ChestLayout layout, Function<T, ChestButton> buttonFunction) {
        this(menu, layout, (_, thing) -> buttonFunction.apply(thing));
    }

    public MenuList(ChestMenu menu, ChestLayout layout, BiFunction<Integer, T, ChestButton> buttonFunction) {
        this.menu = menu;
        this.pagination = new MenuPagination(menu, layout);
        this.buttonFunction = buttonFunction;
    }

    public Component titleWithPages(Component title) {
        return pagination.titleWithPages(title);
    }

    public MenuList<T> withFilterGroup(MenuFilterGroup<T> filterGroup) {
        filterGroups.add(filterGroup);
        return this;
    }

    public MenuList<T> withSort(MenuSort<T> sort) {
        this.sorts.add(sort);
        return this;
    }

    public MenuList<T> withSort(String label, Comparator<T> comparator) {
        return withSort(new MenuSort<>(label, comparator));
    }

    public MenuList<T> withSortButton(Consumer<CycleButton<MenuSort<T>>> modifier) {
        this.sortButtonModifier = modifier;
        return this;
    }

    public MenuList<T> withSearch(Function<T, String> stringFunction) {
        return withSearch(new MenuSearch<>(stringFunction));
    }

    public MenuList<T> withSearch(MenuSearch<T> search) {
        this.search = search;
        return this;
    }

    public void distribute(List<T> everything, BiConsumer<Integer, ChestButton> slotsConsumer) {
        List<T> things = new ArrayList<>(everything);

        int filterSlot = menu.size().bottomCenter() + 1;
        if (search != null) {
            things = search.apply(things);
            slotsConsumer.accept(filterSlot, new MenuSearchButton<>(search));
            ++filterSlot;
        }

        for (int i = 0; i < filterGroups.size(); i++) {
            MenuFilterGroup<T> group = filterGroups.get(i);
            things.removeIf(group.getPredicate().negate());
            CycleButton<MenuFilter<T>> filterButton = new CycleButton<>(group.getCycle());
            // Cycling IS the action: the selection moves and the menu redraws through the narrowed
            // predicate. Say so, or CycleButton reads the missing callback as an unwired button and
            // tells the player "Something should probably happen now!" over a filter that just worked.
            // Set before the caller's modifier, so a menu that does want a callback still overrides it.
            filterButton.withOnClick((_, _) -> {});
            group.modifyButton(filterButton);
            slotsConsumer.accept(filterSlot, filterButton);
            ++filterSlot;
        }

        if (things.isEmpty()) {
            slotsConsumer.accept(22, new ChestButton() {
                @Override public ItemStack renderButton(net.minestom.server.entity.Player player) {
                    return MenuStack.of(Material.BARRIER)
                            .name(MiniText.mm(CoreStrings.text(player, "gui.empty-name")))
                            .lore(MiniText.wrap(CoreStrings.text(player, "gui.empty-lore"))).build();
                }
            });
            return;
        }

        MenuSort<T> menuSort = sorts.getSelected();
        if (menuSort != null) {
            things.sort(menuSort.sort());
            int sortSlot = menu.size().minus(5);
            CycleButton<MenuSort<T>> sortButton = new CycleButton<>(sorts);
            sortButton.withOnClick((_, _) -> {});
            sortButtonModifier.accept(sortButton);
            slotsConsumer.accept(sortSlot, sortButton);
        }

        pagination.distribute(things, buttonFunction, slotsConsumer);
    }
}
