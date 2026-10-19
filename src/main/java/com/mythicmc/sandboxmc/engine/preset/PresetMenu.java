package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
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

/**
 * Like FunctionMenu but over a PresetLibrary. Every button re-resolves the body by name on click; the
 * editor's Back persists the library before returning here.
 */
public final class PresetMenu extends ChestMenu {

    private static final String EDIT = "#d98cff";   // orchid - the preset theme
    private static final String TEST = "#4ec9b0";   // teal - "run it and see"
    private static final String RENAME = "#fcca56"; // gold - relabel
    private static final String DUP = "#8ab4f8";    // periwinkle - copy

    private final Engine engine;
    private final PresetLibrary library;
    private final House house;         // current house context for the editor/preview (nullable)
    private final String name;
    private final Consumer<Player> back;

    public PresetMenu(Engine engine, PresetLibrary library, House house, String name, Consumer<Player> back) {
        super(Strings.text("engine.preset.preset-menu.title", "name", name), ChestSize.FOUR);
        this.engine = engine;
        this.library = library;
        this.house = house;
        this.name = name;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(11, new MenuButton(this::renderEdit, (p, c) -> openEditor(p)));
        reg(12, new MenuButton(this::renderDuplicate, (p, c) -> promptDuplicate(p)));
        reg(13, new MenuButton(this::renderPreview, (p, c) -> testRun(p)));
        reg(14, new MenuButton(this::renderDelete, (p, c) -> confirmDelete(p)));
        reg(15, new MenuButton(this::renderRename, (p, c) -> promptRename(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private int count() {
        List<ActionInstance> body = library.get(name);
        return body == null ? 0 : body.size();
    }

    private ItemStack renderEdit() {
        int count = count();
        Lore lore = new Lore();
        lore.add(Strings.text(count == 1 ? "engine.preset.preset-menu.edit.count.one"
                : "engine.preset.preset-menu.edit.count.many", "count", count));
        lore.addEmpty();
        for (String line : Strings.lines("engine.preset.preset-menu.edit.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.preset-menu.edit.cta"));
        return MenuStack.of(Material.BUNDLE,
                MiniText.mm("<" + EDIT + ">" + Strings.text("engine.preset.preset-menu.edit.name")), lore);
    }

    private ItemStack renderPreview() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.preset.preset-menu.preview.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.preset-menu.preview.cta"));
        return MenuStack.of(Material.FIREWORK_ROCKET,
                MiniText.mm("<" + TEST + ">" + Strings.text("engine.preset.preset-menu.preview.name")), lore);
    }

    private ItemStack renderRename() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.preset.preset-menu.rename.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.preset-menu.rename.cta"));
        return MenuStack.of(Material.NAME_TAG,
                MiniText.mm("<" + RENAME + ">" + Strings.text("engine.preset.preset-menu.rename.name")), lore);
    }

    private ItemStack renderDuplicate() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.preset.preset-menu.duplicate.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.preset-menu.duplicate.cta"));
        return MenuStack.of(Material.BOOK,
                MiniText.mm("<" + DUP + ">" + Strings.text("engine.preset.preset-menu.duplicate.name")), lore);
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.preset.preset-menu.delete.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.preset-menu.delete.cta"));
        return MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("engine.preset.preset-menu.delete.name", "name", name)), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("engine.preset.preset-menu.back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("engine.preset.preset-menu.close.name")), new Lore());
    }

    private void openEditor(Player player) {
        List<ActionInstance> body = library.get(name);
        if (body == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        new ActionListEditor(engine, house, Strings.text("engine.preset.preset-menu.editor-title", "name", name), body, 0, p -> {
            library.save();
            reopen(p);
        }).open(player);
    }

    private void testRun(Player player) {
        List<ActionInstance> body = library.get(name);
        if (body == null || body.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("engine.preset.preset-menu.preview.no-actions", "name", name));
            return;
        }
        // Re-check here, not only in the menu gate: a preset body is engine code run against the house the
        // player stands in (set_block writes there, call_function runs that owner's functions), and a
        // personal preset can be authored by anyone.
        if (!Access.can(player, Capability.SCRIPTING)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("engine.preset.preset-menu.preview.forbidden"));
            return;
        }
        engine.run(new ArrayList<>(body), engine.context(player, player.getInstance()));
        Sounds.success(player);
        Msg.success(player, Strings.text("engine.preset.preset-menu.preview.success", "name", name));
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.preset.preset-menu.rename.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || trimmed.equals(name)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (library.rename(name, trimmed)) {
                Sounds.success(player);
                announce(player, Msg.SUCCESS, "renamed", "old", MiniText.escape(name), "new", MiniText.escape(trimmed));
                new PresetMenu(engine, library, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.preset.preset-menu.name-taken", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void promptDuplicate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.preset.preset-menu.duplicate.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (library.duplicate(name, trimmed)) {
                Sounds.success(player);
                announce(player, Msg.SUCCESS, "duplicated", "name", MiniText.escape(name),
                        "copy", MiniText.escape(trimmed));
                new PresetMenu(engine, library, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.preset.preset-menu.name-taken", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Strings.text("engine.preset.preset-menu.confirm-delete.name", "name", name))
                .lore(Strings.lines("engine.preset.preset-menu.confirm-delete.lore").toArray(new String[0])).build();
        new ConfirmMenu(Strings.text("engine.preset.preset-menu.confirm-delete.title"), question,
                p -> {
                    library.delete(name);
                    Sounds.success(p);
                    announce(p, Msg.WARN, "deleted", "name", MiniText.escape(name));
                    back.accept(p);
                },
                this::reopen).open(player);
    }

    /** The chat record of a saved change; key is a leaf under engine.preset.preset-menu.feedback. */
    private static void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, "engine.preset.preset-menu.feedback.subject",
                "engine.preset.preset-menu.feedback." + key, fills);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
