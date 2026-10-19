package com.mythicmc.sandboxmc.engine.function;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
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

public final class FunctionMenu extends ChestMenu {

    private static final String EDIT = "#c792ea";   // amethyst - matches the function theme
    private static final String TEST = "#4ec9b0";   // teal - "run it and see"
    private static final String SCHED = "#f5a05c";  // amber - "run it on a timer"
    private static final String RENAME = "#fcca56"; // gold - relabel
    private static final String DUP = "#8ab4f8";    // periwinkle - copy

    private final Engine engine;
    private final FunctionStore store;
    private final House house;
    private final String name;
    private final Consumer<Player> back;

    public FunctionMenu(Engine engine, FunctionStore store, House house, String name, Consumer<Player> back) {
        super(Strings.text("engine.function.function-menu.title", "name", name), ChestSize.FIVE);
        this.engine = engine;
        this.store = store;
        this.house = house;
        this.name = name;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(12, new MenuButton(this::renderEdit, (p, c) -> openEditor(p)));
        reg(13, new MenuButton(this::renderTest, (p, c) -> testRun(p)));
        reg(14, new MenuButton(this::renderSchedules, (p, c) -> openSchedules(p)));
        reg(21, new MenuButton(this::renderDuplicate, (p, c) -> promptDuplicate(p)));
        reg(22, new MenuButton(this::renderRename, (p, c) -> promptRename(p)));
        reg(23, new MenuButton(this::renderDelete, (p, c) -> confirmDelete(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private int count() {
        List<ActionInstance> body = store.get(house, name);
        return body == null ? 0 : body.size();
    }

    private ItemStack renderEdit() {
        int count = count();
        Lore lore = new Lore();
        lore.add(Strings.text(count == 1 ? "engine.function.function-menu.edit.count.one"
                : "engine.function.function-menu.edit.count.many", "count", count));
        lore.addEmpty();
        for (String line : Strings.lines("engine.function.function-menu.edit.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.edit.cta"));
        return MenuStack.of(Material.WRITABLE_BOOK,
                MiniText.mm("<" + EDIT + ">" + Strings.text("engine.function.function-menu.edit.name")), lore);
    }

    private ItemStack renderTest() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.function.function-menu.test.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.test.cta"));
        return MenuStack.of(Material.FIREWORK_ROCKET,
                MiniText.mm("<" + TEST + ">" + Strings.text("engine.function.function-menu.test.name")), lore);
    }

    private ItemStack renderSchedules() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.function.function-menu.schedules.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.schedules.cta"));
        return MenuStack.of(Material.CLOCK,
                MiniText.mm("<" + SCHED + ">" + Strings.text("engine.function.function-menu.schedules.name")), lore);
    }

    private ItemStack renderDuplicate() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.function.function-menu.duplicate.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.duplicate.cta"));
        return MenuStack.of(Material.BOOK,
                MiniText.mm("<" + DUP + ">" + Strings.text("engine.function.function-menu.duplicate.name")), lore);
    }

    private ItemStack renderRename() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.function.function-menu.rename.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.rename.cta"));
        return MenuStack.of(Material.NAME_TAG,
                MiniText.mm("<" + RENAME + ">" + Strings.text("engine.function.function-menu.rename.name")), lore);
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.function.function-menu.delete.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.function.function-menu.delete.cta"));
        return MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("engine.function.function-menu.delete.name", "name", name)), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("engine.function.function-menu.back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("engine.function.function-menu.close.name")), new Lore());
    }

    private void openEditor(Player player) {
        List<ActionInstance> body = store.get(house, name);
        if (body == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        new ActionListEditor(engine, house, Strings.text("engine.function.function-menu.editor-title", "name", name),
                body, 0, this::reopen).open(player);
    }

    private void openSchedules(Player player) {
        com.mythicmc.sandboxmc.schedule.ScheduleStore schedules =
                com.mythicmc.sandboxmc.SandboxServices.schedules();
        if (schedules == null) {
            Sounds.fail(player);
            return;
        }
        new com.mythicmc.sandboxmc.schedule.SchedulesMenu(engine, house, schedules, name, this::reopen).open(player);
    }

    private void testRun(Player player) {
        List<ActionInstance> body = store.get(house, name);
        if (body == null || body.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("engine.function.function-menu.test-run.no-actions", "name", name));
            return;
        }
        ActionContext ctx = engine.context(player, player.getInstance());
        // Copy the body so a concurrent edit can't trip the run.
        engine.run(new ArrayList<>(body), ctx);
        Sounds.success(player);
        Msg.success(player, Strings.text("engine.function.function-menu.test-run.success", "name", name));
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.function.function-menu.rename.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || trimmed.equals(name)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.rename(house, name, trimmed)) {
                Sounds.success(player);
                announce(player, Msg.SUCCESS, "renamed", "old", MiniText.escape(name), "new", MiniText.escape(trimmed));
                new FunctionMenu(engine, store, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.function.function-menu.name-taken", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void promptDuplicate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.function.function-menu.duplicate.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.duplicate(house, name, trimmed)) {
                Sounds.success(player);
                announce(player, Msg.SUCCESS, "duplicated", "name", MiniText.escape(name),
                        "copy", MiniText.escape(trimmed));
                new FunctionMenu(engine, store, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.function.function-menu.name-taken", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Strings.text("engine.function.function-menu.confirm-delete.name", "name", name))
                .lore(Strings.lines("engine.function.function-menu.confirm-delete.lore").toArray(new String[0])).build();
        new ConfirmMenu(Strings.text("engine.function.function-menu.confirm-delete.title"), question,
                p -> {
                    store.delete(house, name);
                    AuditLog.record(house, p, AuditAction.FUNCTION_DELETED, name, null);
                    Sounds.success(p);
                    announce(p, Msg.WARN, "deleted", "name", MiniText.escape(name));
                    back.accept(p);
                },
                this::reopen).open(player);
    }

    /** The chat record of a saved change; key is a leaf under engine.function.function-menu.feedback. */
    private static void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, "engine.function.function-menu.feedback.subject",
                "engine.function.function-menu.feedback." + key, fills);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
