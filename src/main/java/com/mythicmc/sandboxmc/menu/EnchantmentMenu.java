package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.item.EnchantmentCatalog;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponent;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.EnchantmentList;
import net.minestom.server.item.enchant.Enchantment;
import net.minestom.server.registry.RegistryKey;

import java.util.function.Consumer;

/**
 * The level shows in the lore, not the glint, which only renders on the item's own page. Left-click wraps off past max,
 * so it adds and removes.
 */
public final class EnchantmentMenu extends ChestMenu {

    private final ItemDraft draft;
    private final DataComponent<EnchantmentList> component;
    private final String label;
    private final String query;
    private final Consumer<Player> back;
    private final MenuList<RegistryKey<Enchantment>> menuList;

    public EnchantmentMenu(ItemDraft draft, DataComponent<EnchantmentList> component, String label,
                           int page, String query, Consumer<Player> back) {
        super(label);
        this.draft = draft;
        this.component = component;
        this.label = label;
        this.query = query;
        this.back = back;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(titleMM())));
    }

    public void open(Player player) {
        display(player);
    }

    private String titleMM() {
        if (query == null || query.isBlank()) {
            return label;
        }
        return Strings.text("menu.enchantment-menu.search-title", "query", query);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(EnchantmentCatalog.matching(query), this::reg);

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
            back.accept(player);
        }));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, new TileButton(searchTile(), this::openSearch));
    }

    private ChestButton row(RegistryKey<Enchantment> key) {
        int level = draft.enchantLevel(component, key);
        int max = EnchantmentCatalog.maxLevel(key);

        Component name = MiniText.mm("<#9B8BFD>" + EnchantmentCatalog.prettyName(key));
        Lore lore = new Lore();
        if (level > 0) {
            lore.add(Strings.text("menu.enchantment-menu.row.level", "level", level, "max", max));
            lore.addEmpty();
            lore.add(Strings.text("menu.enchantment-menu.row.raise"));
            lore.add(Strings.text("menu.enchantment-menu.row.remove"));
        } else {
            lore.add(Strings.text("menu.enchantment-menu.row.max-level", "max", max));
            lore.addEmpty();
            lore.add(Strings.text("menu.enchantment-menu.row.add"));
        }

        ItemStack item = MenuStack.of(Material.ENCHANTED_BOOK, name, lore);
        return new TileButton(item,
                player -> raise(player, key),
                player -> remove(player, key));
    }

    private void raise(Player player, RegistryKey<Enchantment> key) {
        int max = EnchantmentCatalog.maxLevel(key);
        int before = draft.enchantLevel(component, key);
        int next = before + 1;
        draft.setEnchant(component, key, next > max ? 0 : next);
        draft.applyTo(player);
        Sounds.confirm(player);
        String name = EnchantmentCatalog.prettyName(key);
        if (next > max) {
            Msg.changed(player, Msg.WARN, "menu.enchantment-menu.feedback.subject",
                    "menu.enchantment-menu.feedback.removed", "name", name);
        } else {
            Msg.changed(player, Msg.SUCCESS, "menu.enchantment-menu.feedback.subject",
                    before == 0 ? "menu.enchantment-menu.feedback.added" : "menu.enchantment-menu.feedback.level",
                    "name", name, "level", next);
        }
        reload().display(player);
    }

    private void remove(Player player, RegistryKey<Enchantment> key) {
        if (draft.enchantLevel(component, key) <= 0) {
            Sounds.fail(player);
            return;
        }
        draft.setEnchant(component, key, 0);
        draft.applyTo(player);
        Sounds.confirm(player);
        Msg.changed(player, Msg.WARN, "menu.enchantment-menu.feedback.subject",
                "menu.enchantment-menu.feedback.removed", "name", EnchantmentCatalog.prettyName(key));
        reload().display(player);
    }

    private ItemStack searchTile() {
        boolean filtering = query != null && !query.isBlank();
        Component name = MiniText.mm(Strings.text("menu.enchantment-menu.search-tile.name"));
        Lore lore = new Lore();
        if (filtering) {
            lore.add(MiniText.mm(Strings.text("menu.enchantment-menu.search-tile.filtering")).append(Component.text(query)));
            lore.addEmpty();
            lore.add(Strings.text("menu.enchantment-menu.search-tile.cta-change"));
        } else {
            lore.wrap(Strings.text("menu.enchantment-menu.search-tile.description"));
            lore.addEmpty();
            lore.add(Strings.text("menu.enchantment-menu.search-tile.cta-search"));
        }
        return MenuStack.of(Material.OAK_SIGN, name, lore);
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.enchantment-menu.back-tile.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void openSearch(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("menu.enchantment-menu.search.sign-label"),
                Strings.text("menu.enchantment-menu.search.sign-hint")), inputs -> {
            String text = inputs[0].trim();
            new EnchantmentMenu(draft, component, label, 0, text, back).open(player);
        });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
