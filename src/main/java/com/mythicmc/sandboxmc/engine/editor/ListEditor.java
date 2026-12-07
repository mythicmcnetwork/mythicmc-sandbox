package com.mythicmc.sandboxmc.engine.editor;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.EngineType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.ParamSpec;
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
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * The shared action/condition list screen: left-click edits, shift-click reorders, right-click is the subclass's
 * (remove an action, toggle NOT on a condition). The list is mutated in place; onChange (nullable) runs after every
 * change so a nested list re-serialises onto its parent's params and survives Esc.
 */
abstract sealed class ListEditor<I, T extends EngineType> extends ChestMenu permits ActionListEditor, ConditionListEditor {

    final Engine engine;
    final House house;
    final List<I> list;
    /** The strings prefix, e.g. engine.editor.action-list-editor. */
    private final String keys;
    private final String pickerKeys;
    private final String rightClickHint;
    private final Consumer<Player> back;
    private final Runnable onChange;
    private final MenuList<I> menuList;

    ListEditor(String keys, String pickerKeys, String rightClickHint, Engine engine, House house, String title,
               List<I> list, Consumer<Player> back, Runnable onChange) {
        super(title);
        this.keys = keys;
        this.pickerKeys = pickerKeys;
        this.rightClickHint = rightClickHint;
        this.engine = engine;
        this.house = house;
        this.list = list;
        this.back = back;
        this.onChange = onChange;
        this.menuList = new MenuList<I>(this, ChestLayouts.INSIDE,
                instance -> new MenuButton(() -> render(instance), (p, c) -> onTileClick(p, instance, c)));
    }

    abstract String typeId(I instance);

    abstract JsonObject params(I instance);

    abstract T type(String typeId);

    abstract Collection<T> types();

    abstract I create(T type);

    abstract void rightClick(Player player, I instance);

    abstract void registerExtras();

    /** Lore between the params and the click hints. */
    void decorate(I instance, Lore lore) {
    }

    String namePrefix(I instance) {
        return "<white>";
    }

    public void open(Player player) {
        display(player);
    }

    void changed() {
        if (onChange != null) {
            onChange.run();
        }
    }

    String text(String key, Object... fills) {
        return Strings.text(keys + "." + key, fills);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(list), this::reg);
        reg(size.bottomCenter() - 2, new MenuButton(() -> button(Material.LIME_DYE, "render-add"),
                (p, c) -> openPicker(p)));
        reg(size.bottomCenter() - 1, new MenuButton(() -> plain(Material.ARROW, "render-back"),
                (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(() -> plain(Material.BARRIER, "render-close"),
                (p, c) -> p.closeInventory()));
        registerExtras();
    }

    /** A control tile: name, wrapped description, blank line, click hint, all under key. */
    ItemStack button(Material icon, String key) {
        return button(icon, "", key);
    }

    ItemStack button(Material icon, String namePrefix, String key) {
        Lore lore = new Lore();
        lore.wrap(text(key + ".description"));
        lore.addEmpty();
        lore.add(text(key + ".click"));
        return MenuStack.of(icon, MiniText.mm(namePrefix + text(key + ".name")), lore);
    }

    private ItemStack plain(Material icon, String key) {
        return MenuStack.of(icon, MiniText.mm(text(key + ".name")), new Lore());
    }

    private ItemStack render(I instance) {
        T type = type(typeId(instance));
        if (type == null) {
            Lore unknown = new Lore();
            unknown.add("<gray>" + typeId(instance));
            return MenuStack.of(Material.BARRIER, MiniText.mm(text("unknown.name")), unknown);
        }
        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (list.indexOf(instance) + 1));
        for (ParamSpec spec : type.params()) {
            lore.add(ParamEditor.display(spec, params(instance)));
        }
        lore.addEmpty();
        decorate(instance, lore);
        lore.add(text("lore.click-edit"));
        lore.add(text("lore." + rightClickHint));
        if (list.size() > 1) {
            lore.add(text("lore.shift-up"));
            lore.add(text("lore.shift-down"));
        }
        return MenuStack.of(type.icon(), MiniText.mm(namePrefix(instance) + type.displayName()), lore);
    }

    private void onTileClick(Player player, I instance, ButtonClick click) {
        if (click.isSneakClick()) {
            move(player, list.indexOf(instance), click.isRightClick() ? 1 : -1);
        } else if (click.isRightClick()) {
            rightClick(player, instance);
        } else {
            openItem(player, instance);
        }
    }

    private void move(Player player, int index, int dir) {
        int target = index + dir;
        if (index < 0 || target < 0 || target >= list.size()) {
            Sounds.fail(player);
            return;
        }
        Collections.swap(list, index, target);
        changed();
        announce(player, Msg.SUCCESS, "moved", "name", MiniText.escape(nameOf(list.get(target))), "position", target + 1);
        reopen(player);
    }

    private void openPicker(Player player) {
        new PickerMenu<>(text(pickerKeys + ".title"), new ArrayList<>(types()), 0, T::displayName, T::icon,
                text(pickerKeys + ".action"), text("picker.back"), (p, type) -> {
            I instance = create(type);
            list.add(instance);
            changed();
            Sounds.success(p);
            announce(p, Msg.SUCCESS, "added", "name", MiniText.escape(type.displayName()));
            openItem(p, instance);
        }, this::reopen).open(player);
    }

    private void openItem(Player player, I instance) {
        T type = type(typeId(instance));
        if (type == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        ParamListMenu.open(player, engine, house, type, params(instance), type.displayName(),
                () -> confirmRemove(player, instance), this::reopen, this::changed);
    }

    void confirmRemove(Player player, I instance) {
        String name = nameOf(instance);
        ItemStack question = new ItemBuilder(Material.LAVA_BUCKET)
                .name(Style.DESTRUCTIVE + text("confirm.name", "name", name))
                .lore(Strings.lines(keys + ".confirm.lore")).build();
        new ConfirmMenu(text("confirm.title"), question, p -> {
            list.remove(instance);
            Sounds.success(p);
            announce(p, Msg.WARN, "removed", "name", MiniText.escape(name));
            reopen(p);
        }, this::reopen).open(player);
    }

    String nameOf(I instance) {
        T type = type(typeId(instance));
        return type != null ? type.displayName() : typeId(instance);
    }

    /** The chat record of a saved change; key is a leaf under the feedback strings. */
    void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, keys + ".feedback.subject", keys + ".feedback." + key, fills);
    }

    /** Flushes on every return so a nested list's latest values reach the parent params object. */
    void reopen(Player player) {
        changed();
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
