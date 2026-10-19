package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Left-click edits, right-click toggles NOT, shift-click reorders. List and mode live on the parent and are
 * read and written through accessors.
 */
public final class ConditionListEditor extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final List<ConditionInstance> list;
    private final Supplier<MatchMode> mode;
    private final Consumer<MatchMode> setMode;
    private final Consumer<Player> back;
    private final Runnable onChange;   // nullable: fired after any mutation, so a nested list writes back

    private final MenuList<ConditionInstance> menuList;

    public ConditionListEditor(Engine engine, House house, String title, List<ConditionInstance> list,
                               Supplier<MatchMode> mode, Consumer<MatchMode> setMode, int page,
                               Consumer<Player> back) {
        this(engine, house, title, list, mode, setMode, page, back, null);
    }

    public ConditionListEditor(Engine engine, House house, String title, List<ConditionInstance> list,
                               Supplier<MatchMode> mode, Consumer<MatchMode> setMode, int page,
                               Consumer<Player> back, Runnable onChange) {
        super(title);
        this.engine = engine;
        this.house = house;
        this.list = list;
        this.mode = mode;
        this.setMode = setMode;
        this.back = back;
        this.onChange = onChange;
        this.menuList = new MenuList<ConditionInstance>(this, ChestLayouts.INSIDE,
                instance -> new MenuButton(() -> render(instance), (p, c) -> onTileClick(p, instance, c)));
    }

    public void open(Player player) {
        display(player);
    }

    private void changed() {
        if (onChange != null) {
            onChange.run();
        }
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(list), this::reg);

        reg(size.bottomCenter() - 2, new MenuButton(this::renderAdd, (p, c) -> openPicker(p)));
        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
        reg(51, new MenuButton(this::renderMode, (p, c) -> toggleMode(p)));
    }

    private ItemStack render(ConditionInstance instance) {
        ConditionType type = engine.condition(instance.typeId);
        if (type == null) {
            Lore unknown = new Lore();
            unknown.add("<gray>" + instance.typeId);
            return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                    "engine.editor.condition-list-editor.unknown.name")), unknown);
        }
        int index = list.indexOf(instance);
        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        for (ParamSpec spec : type.params()) {
            lore.add(ParamEditor.display(spec, instance.params));
        }
        lore.addEmpty();
        lore.add(instance.invert
                ? Strings.text("engine.editor.condition-list-editor.lore.invert.on")
                : Strings.text("engine.editor.condition-list-editor.lore.invert.off"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.condition-list-editor.lore.click-edit"));
        lore.add(Strings.text("engine.editor.condition-list-editor.lore.click-toggle"));
        if (list.size() > 1) {
            lore.add(Strings.text("engine.editor.condition-list-editor.lore.shift-up"));
            lore.add(Strings.text("engine.editor.condition-list-editor.lore.shift-down"));
        }
        String name = (instance.invert ? Strings.text("engine.editor.condition-list-editor.name-prefix.not") : "<white>")
                + type.displayName();
        return MenuStack.of(type.icon(), MiniText.mm(name), lore);
    }

    private void onTileClick(Player player, ConditionInstance instance, ButtonClick click) {
        if (click.isSneakClick()) {
            move(player, list.indexOf(instance), click.isRightClick() ? 1 : -1);
            return;
        }
        if (click.isRightClick()) {
            instance.invert = !instance.invert;
            announce(player, instance.invert ? Msg.WARN : Msg.SUCCESS,
                    instance.invert ? "inverted" : "uninverted", "name", MiniText.escape(nameOf(instance)));
            reopen(player);
            return;
        }
        openItem(player, instance);
    }

    private void move(Player player, int index, int dir) {
        int target = index + dir;
        if (index < 0 || target < 0 || target >= list.size()) {
            Sounds.fail(player);
            return;
        }
        Collections.swap(list, index, target);
        changed();
        announce(player, Msg.SUCCESS, "moved", "name", MiniText.escape(nameOf(list.get(target))),
                "position", target + 1);
        reopen(player);
    }

    private ItemStack renderAdd() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("engine.editor.condition-list-editor.render-add.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.condition-list-editor.render-add.click"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(
                "engine.editor.condition-list-editor.render-add.name")), lore);
    }

    private ItemStack renderMode() {
        MatchMode current = mode.get();
        Lore lore = new Lore();
        lore.add(current == MatchMode.ALL
                ? Strings.text("engine.editor.condition-list-editor.render-mode.description.all")
                : Strings.text("engine.editor.condition-list-editor.render-mode.description.any"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.condition-list-editor.render-mode.click"));
        Component name = MiniText.mm(Strings.text("engine.editor.condition-list-editor.render-mode.name",
                "mode", current == MatchMode.ALL
                        ? Strings.text("engine.editor.condition-list-editor.match-mode.all")
                        : Strings.text("engine.editor.condition-list-editor.match-mode.any")));
        return MenuStack.of(Material.COMPARATOR, name, lore);
    }

    private void toggleMode(Player p) {
        MatchMode current = mode.get();
        MatchMode next = current == MatchMode.ALL ? MatchMode.ANY : MatchMode.ALL;
        setMode.accept(next);
        announce(p, Msg.SUCCESS, next == MatchMode.ALL ? "mode-all" : "mode-any");
        reopen(p);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.editor.condition-list-editor.render-back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                "engine.editor.condition-list-editor.render-close.name")), new Lore());
    }

    private void openPicker(Player player) {
        new PickerMenu<>(Strings.text("engine.editor.condition-list-editor.picker.title"),
                new ArrayList<>(engine.conditions()), 0,
                ConditionType::displayName, ConditionType::icon,
                Strings.text("engine.editor.condition-list-editor.picker.action"),
                Strings.text("engine.editor.condition-list-editor.picker.back"),
                (p, type) -> {
                    ConditionInstance instance = new ConditionInstance(type.id(), new com.google.gson.JsonObject(), false);
                    list.add(instance);
                    changed();
                    Sounds.success(p);
                    announce(p, Msg.SUCCESS, "added", "name", MiniText.escape(type.displayName()));
                    openItem(p, instance);
                },
                this::reopen).open(player);
    }

    private void openItem(Player player, ConditionInstance instance) {
        ConditionType type = engine.condition(instance.typeId);
        if (type == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        Runnable delete = () -> confirmRemove(player, instance);
        ParamListMenu.open(player, engine, house, type, instance.params,
                type.displayName(), delete, this::reopen, this::changed);
    }

    private void confirmRemove(Player player, ConditionInstance instance) {
        ConditionType type = engine.condition(instance.typeId);
        String name = type != null ? type.displayName() : instance.typeId;
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Strings.text("engine.editor.condition-list-editor.confirm.name", "name", name))
                .lore(Strings.lines("engine.editor.condition-list-editor.confirm.lore")).build();
        new ConfirmMenu(Strings.text("engine.editor.condition-list-editor.confirm.title"), question,
                p -> {
                    list.remove(instance);
                    Sounds.success(p);
                    announce(p, Msg.WARN, "removed", "name", MiniText.escape(name));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private String nameOf(ConditionInstance instance) {
        ConditionType type = engine.condition(instance.typeId);
        return type != null ? type.displayName() : instance.typeId;
    }

    /** The chat record of a saved change; key is a leaf under engine.editor.condition-list-editor.feedback. */
    private static void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, "engine.editor.condition-list-editor.feedback.subject",
                "engine.editor.condition-list-editor.feedback." + key, fills);
    }

    private void reopen(Player player) {
        // Flush on every return so a nested condition list keeps its edits when closed with Esc.
        changed();
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
