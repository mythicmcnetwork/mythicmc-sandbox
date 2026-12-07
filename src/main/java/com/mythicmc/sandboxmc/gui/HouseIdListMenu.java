package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * A house's id-keyed list editor (GUIs, components, dialogues), gated on SCRIPTING: one tile per entry (left edits,
 * right deletes after a confirm), a create tile that asks for an id on a sign, back to the hub and close. Strings
 * live under {@code <keys>.title} and {@code <keys>.confirm-delete.name|lore|title}.
 */
public abstract class HouseIdListMenu<T> extends ChestMenu {

    protected final House house;
    private final String keys;
    private final String signPromptKey;
    private final String takenKey;
    private final Function<T, String> idOf;
    private final MenuList<T> menuList;

    protected HouseIdListMenu(String keys, String signPromptKey, String takenKey, House house, Function<T, String> idOf) {
        super(Strings.text(keys + ".title"));
        this.keys = keys;
        this.signPromptKey = signPromptKey;
        this.takenKey = takenKey;
        this.house = house;
        this.idOf = idOf;
        this.menuList = new MenuList<T>(this, ChestLayouts.INSIDE, this::row).withSearch(idOf);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text(keys + ".title"))));
    }

    /** Ids are lowercase, spaces become underscores, word characters and dashes only. */
    public static String sanitizeId(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replaceAll("[^a-z0-9_\\-]", "");
    }

    protected abstract Map<String, T> entries();

    protected abstract ItemStack tile(T entry);

    protected abstract ItemStack createTile();

    /** The back-to-hub arrow's name and lore keys. */
    protected abstract String[] backKeys();

    protected abstract void edit(Player player, T entry);

    /** Removes the entry, audits it and tells the player; the list reopens afterwards. */
    protected abstract void delete(Player player, String id);

    /** Creates the entry under a free, sanitised id, audits it, tells the player and opens the next screen. */
    protected abstract void create(Player player, String id);

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(entries().values()), this::reg);
        reg(47, new TileButton(createTile(), this::askId));
        reg(48, new TileButton(backTile(), p -> new HouseManageMenu().open(p)));
        reg(49, new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text(backKeys()[1]));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(backKeys()[0])), lore);
    }

    private ChestButton row(T entry) {
        return new TileButton(tile(entry), p -> edit(p, entry), p -> confirmDelete(p, idOf.apply(entry)));
    }

    private void confirmDelete(Player player, String id) {
        ItemStack question = new ItemBuilder(Material.LAVA_BUCKET)
                .name(Strings.text(keys + ".confirm-delete.name", "id", id))
                .lore(Strings.lines(keys + ".confirm-delete.lore")).build();
        new ConfirmMenu(Strings.text(keys + ".confirm-delete.title"), question, p -> {
            delete(p, id);
            reopen(p);
        }, this::reopen).open(player);
    }

    private void askId(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text(signPromptKey)), inputs -> {
            String id = sanitizeId(inputs[0]);
            if (id.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (entries().containsKey(id)) {
                Msg.fail(player, Strings.text(takenKey, "id", id));
                Sounds.fail(player);
                reopen(player);
                return;
            }
            create(player, id);
        });
    }

    protected void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
