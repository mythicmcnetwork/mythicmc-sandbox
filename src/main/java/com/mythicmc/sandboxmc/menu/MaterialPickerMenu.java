package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class MaterialPickerMenu extends PaginatedMenu<Material> {

    private static final int ROWS = 6;

    private final String query;
    private final Predicate<Material> filter;
    private final BiConsumer<Player, Material> onPick;
    private final Consumer<Player> back;

    public MaterialPickerMenu(int page, String query,
                              BiConsumer<Player, Material> onPick, Consumer<Player> back) {
        this(page, query, m -> true, onPick, back);
    }

    /**
     * As above, restricted to materials passing {@code filter}; the filter is carried through search and pagination.
     */
    public MaterialPickerMenu(int page, String query, Predicate<Material> filter,
                              BiConsumer<Player, Material> onPick, Consumer<Player> back) {
        super(ROWS, title(query), MaterialCatalog.matching(query).stream().filter(filter).toList(), page);
        this.query = query;
        this.filter = filter;
        this.onPick = onPick;
        this.back = back;
    }

    private static String title(String query) {
        if (query == null || query.isBlank()) {
            return Style.TITLE + Style.smallCaps(Strings.text("menu.material-picker-menu.title.choose"));
        }
        return Style.TITLE + Style.smallCaps(Strings.text("menu.material-picker-menu.title.search-prefix"))
                + "\"" + query + "\"";
    }

    @Override
    protected ItemStack render(Material material, int globalIndex) {
        return new ItemBuilder(material)
                .name("&f" + Style.smallCaps(MaterialCatalog.prettyName(material)))
                .lore(Style.CTA + Style.smallCaps(Strings.text("menu.material-picker-menu.select-cta")))
                .build();
    }

    @Override
    protected void onClick(Player player, Material material, int globalIndex) {
        onPick.accept(player, material);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new MaterialPickerMenu(targetPage, query, filter, onPick, back).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        boolean filtering = query != null && !query.isBlank();

        ItemBuilder search = new ItemBuilder(Material.fromKey("minecraft:oak_sign"))
                .name(Style.NAV + Style.smallCaps(Strings.text("menu.material-picker-menu.search.name")));
        if (filtering) {
            search.lore(Strings.text("menu.material-picker-menu.search.filtering", "query", query), "",
                    Style.CTA + Style.smallCaps(Strings.text("menu.material-picker-menu.search.change-cta")));
        } else {
            search.lore(Strings.text("menu.material-picker-menu.search.description"), "",
                    Style.CTA + Style.smallCaps(Strings.text("menu.material-picker-menu.search.search-cta")));
        }
        setButton(getInventory().getSize() - 4, search.build(),
                player -> SignInput.open(player, text -> new MaterialPickerMenu(0, text, filter, onPick, back).open(player)));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                .name(Style.NAV + Style.smallCaps(Strings.text("menu.material-picker-menu.back.name"))).build(),
                player -> { Sounds.click(player); back.accept(player); });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
