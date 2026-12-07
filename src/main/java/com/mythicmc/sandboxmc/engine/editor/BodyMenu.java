package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The manage screen for one named action list (a function or a preset): edit, run, duplicate, rename, delete.
 * Every button re-resolves the body by name on click. All text sits under keys.
 */
public abstract class BodyMenu extends ChestMenu {

    protected static final String TEST = "#4ec9b0";   // teal - "run it and see"
    private static final String RENAME = "#fcca56"; // gold - relabel
    private static final String DUP = "#8ab4f8";    // periwinkle - copy

    protected final Engine engine;
    protected final House house;
    protected final String name;
    protected final Consumer<Player> back;
    private final String keys;

    protected BodyMenu(String keys, ChestSize size, Engine engine, House house, String name, Consumer<Player> back) {
        super(Strings.text(keys + ".title", "name", name), size);
        this.keys = keys;
        this.engine = engine;
        this.house = house;
        this.name = name;
        this.back = back;
    }

    /** The live body, or null once it is gone. */
    protected abstract List<ActionInstance> body();

    protected abstract boolean rename(String to);

    protected abstract boolean duplicate(String to);

    protected abstract void delete(Player player);

    /** This menu again under another name, after a rename or duplicate. */
    protected abstract BodyMenu named(String name);

    /** Runs when the editor's Back is clicked, before this menu reopens. */
    protected void edited() {
    }

    /** A last check before a test run; false has already told the player why. */
    protected boolean mayRun(Player player) {
        return true;
    }

    public void open(Player player) {
        display(player);
    }

    protected String text(String key, Object... fills) {
        return Strings.text(keys + "." + key, fills);
    }

    protected void button(int slot, Material icon, String color, String key, Consumer<Player> click) {
        reg(slot, new MenuButton(() -> MenuButton.card(icon, "<" + color + ">" + text(key + ".name"),
                keys + "." + key, "cta"), (p, c) -> click.accept(p)));
    }

    protected void editButton(int slot, Material icon, String color) {
        reg(slot, new MenuButton(() -> {
            int count = body() == null ? 0 : body().size();
            Lore head = new Lore().add(text(count == 1 ? "edit.count.one" : "edit.count.many", "count", count)).addEmpty();
            return MenuButton.card(icon, "<" + color + ">" + text("edit.name"), head, keys + ".edit", "cta");
        }, (p, c) -> openEditor(p)));
    }

    /** Duplicate, rename and delete at the given slots, plus Back and Close. */
    protected void registerCommon(int duplicate, int rename, int delete) {
        button(duplicate, Material.BOOK, DUP, "duplicate", p -> promptName(p, "duplicate", String::isEmpty, this::duplicate,
                to -> announce(p, Msg.SUCCESS, "duplicated", "name", MiniText.escape(name), "copy", MiniText.escape(to))));
        button(rename, Material.NAME_TAG, RENAME, "rename", p -> promptName(p, "rename",
                to -> to.isEmpty() || to.equals(name), this::rename,
                to -> announce(p, Msg.SUCCESS, "renamed", "old", MiniText.escape(name), "new", MiniText.escape(to))));
        reg(delete, new MenuButton(() -> MenuButton.card(Material.TNT, text("delete.name", "name", name),
                keys + ".delete", "cta"), (p, c) -> confirmDelete(p)));
        reg(size.bottomCenter() - 1, new MenuButton(() -> MenuButton.plain(Material.ARROW, keys + ".back"),
                (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(() -> MenuButton.plain(Material.BARRIER, keys + ".close"),
                (p, c) -> p.closeInventory()));
    }

    private void openEditor(Player player) {
        List<ActionInstance> body = body();
        if (body == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        new ActionListEditor(engine, house, text("editor-title", "name", name), body, 0, p -> {
            edited();
            reopen(p);
        }).open(player);
    }

    /** Runs a copy of the body, so a concurrent edit can't trip the run. key holds no-actions and success. */
    protected void run(Player player, String key) {
        List<ActionInstance> body = body();
        if (body == null || body.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, text(key + ".no-actions", "name", name));
            return;
        }
        if (!mayRun(player)) {
            return;
        }
        engine.run(new ArrayList<>(body), engine.context(player, player.getInstance()));
        Sounds.success(player);
        Msg.success(player, text(key + ".success", "name", name));
    }

    private void promptName(Player player, String key, Predicate<String> invalid, Predicate<String> apply,
                            Consumer<String> done) {
        SignUX.display(player, SignUX.inputLines(text(key + ".prompt")), inputs -> {
            String to = inputs[0].trim();
            if (invalid.test(to)) {
                Sounds.fail(player);
                reopen(player);
            } else if (apply.test(to)) {
                Sounds.success(player);
                done.accept(to);
                named(to).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, text("name-taken", "name", to));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.LAVA_BUCKET)
                .name(Style.DESTRUCTIVE + text("confirm-delete.name", "name", name))
                .lore(Strings.lines(keys + ".confirm-delete.lore").toArray(new String[0])).build();
        new ConfirmMenu(text("confirm-delete.title"), question, p -> {
            delete(p);
            Sounds.success(p);
            announce(p, Msg.WARN, "deleted", "name", MiniText.escape(name));
            back.accept(p);
        }, this::reopen).open(player);
    }

    /** The chat record of a saved change; key is a leaf under feedback. */
    private void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, keys + ".feedback.subject", keys + ".feedback." + key, fills);
    }

    protected void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
