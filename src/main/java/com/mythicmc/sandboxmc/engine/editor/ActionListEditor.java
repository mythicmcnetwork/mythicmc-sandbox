package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.engine.preset.Presets;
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

/**
 * Left-click edits, right-click removes (ConfirmMenu), shift-click reorders. The list is mutated in place.
 */
public final class ActionListEditor extends ChestMenu {

    private static final String PRESET = "#d98cff"; // orchid - matches the preset theme

    private final Engine engine;
    private final House house;
    private final List<ActionInstance> list;
    private final Consumer<Player> back;
    private final Runnable onChange;   // nullable: fired after any mutation, so a nested list writes back

    private final MenuList<ActionInstance> menuList;

    public ActionListEditor(Engine engine, House house, String title, List<ActionInstance> list,
                            int page, Consumer<Player> back) {
        this(engine, house, title, list, page, back, null);
    }

    /**
     * onChange runs after every change. A nested list passes a callback that re-serialises it onto the
     * params object, so the edit survives Esc.
     */
    public ActionListEditor(Engine engine, House house, String title, List<ActionInstance> list,
                            int page, Consumer<Player> back, Runnable onChange) {
        super(title);
        this.engine = engine;
        this.house = house;
        this.list = list;
        this.back = back;
        this.onChange = onChange;
        this.menuList = new MenuList<ActionInstance>(this, ChestLayouts.INSIDE,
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

        reg(50, new MenuButton(this::renderInsertPreset, (p, c) -> openInsertPreset(p)));
        reg(51, new MenuButton(this::renderSaveAsPreset, (p, c) -> openSaveAsPreset(p)));
    }

    private ItemStack render(ActionInstance instance) {
        ActionType type = engine.action(instance.typeId);
        if (type == null) {
            Lore unknown = new Lore();
            unknown.add("<gray>" + instance.typeId);
            return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                    "engine.editor.action-list-editor.unknown.name")), unknown);
        }
        int index = list.indexOf(instance);
        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        for (ParamSpec spec : type.params()) {
            lore.add(ParamEditor.display(spec, instance.params));
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.action-list-editor.lore.click-edit"));
        lore.add(Strings.text("engine.editor.action-list-editor.lore.click-remove"));
        if (list.size() > 1) {
            lore.add(Strings.text("engine.editor.action-list-editor.lore.shift-up"));
            lore.add(Strings.text("engine.editor.action-list-editor.lore.shift-down"));
        }
        Component name = MiniText.mm("<white>" + type.displayName());
        return MenuStack.of(type.icon(), name, lore);
    }

    private void onTileClick(Player player, ActionInstance instance, ButtonClick click) {
        if (click.isSneakClick()) {
            move(player, list.indexOf(instance), click.isRightClick() ? 1 : -1);
            return;
        }
        if (click.isRightClick()) {
            confirmRemove(player, instance);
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
        lore.wrap(Strings.text("engine.editor.action-list-editor.render-add.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.action-list-editor.render-add.click"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(
                "engine.editor.action-list-editor.render-add.name")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.editor.action-list-editor.render-back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                "engine.editor.action-list-editor.render-close.name")), new Lore());
    }

    private ItemStack renderInsertPreset() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("engine.editor.action-list-editor.render-insert-preset.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.action-list-editor.render-insert-preset.click"));
        return MenuStack.of(Material.BUNDLE, MiniText.mm("<" + PRESET + ">" + Strings.text(
                "engine.editor.action-list-editor.render-insert-preset.name")), lore);
    }

    private ItemStack renderSaveAsPreset() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("engine.editor.action-list-editor.render-save-as-preset.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.action-list-editor.render-save-as-preset.click"));
        return MenuStack.of(Material.BUNDLE, MiniText.mm("<" + PRESET + ">" + Strings.text(
                "engine.editor.action-list-editor.render-save-as-preset.name")), lore);
    }

    private void openPicker(Player player) {
        new PickerMenu<>(Strings.text("engine.editor.action-list-editor.picker.add-action.title"),
                new ArrayList<>(engine.actions()), 0,
                ActionType::displayName, ActionType::icon,
                Strings.text("engine.editor.action-list-editor.picker.add-action.action"),
                Strings.text("engine.editor.action-list-editor.picker.back"),
                (p, type) -> {
                    ActionInstance instance = new ActionInstance(type.id(), new com.google.gson.JsonObject());
                    list.add(instance);
                    changed();
                    Sounds.success(p);
                    announce(p, Msg.SUCCESS, "added", "name", MiniText.escape(type.displayName()));
                    openItem(p, instance);
                },
                this::reopen).open(player);
    }

    private void openItem(Player player, ActionInstance instance) {
        ActionType type = engine.action(instance.typeId);
        if (type == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        Runnable delete = () -> confirmRemove(player, instance);
        ParamListMenu.open(player, engine, house, type, instance.params,
                type.displayName(), delete, this::reopen, this::changed);
    }

    private void confirmRemove(Player player, ActionInstance instance) {
        ActionType type = engine.action(instance.typeId);
        String name = type != null ? type.displayName() : instance.typeId;
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Strings.text("engine.editor.action-list-editor.confirm.name", "name", name))
                .lore(Strings.lines("engine.editor.action-list-editor.confirm.lore")).build();
        new ConfirmMenu(Strings.text("engine.editor.action-list-editor.confirm.title"), question,
                p -> {
                    list.remove(instance);
                    Sounds.success(p);
                    announce(p, Msg.WARN, "removed", "name", MiniText.escape(name));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void openInsertPreset(Player player) {
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        List<Presets.PresetRef> refs = new ArrayList<>();
        for (PresetLibrary lib : libs) {
            for (String name : lib.names()) {
                refs.add(new Presets.PresetRef(lib, name));
            }
        }
        if (refs.isEmpty()) {
            Sounds.fail(player);
            Msg.tip(player, Strings.text("engine.editor.action-list-editor.msg.no-presets"));
            reopen(player);
            return;
        }
        new PickerMenu<>(Strings.text("engine.editor.action-list-editor.picker.insert-preset.title"), refs, 0,
                ref -> ref.name() + " <dark_gray>[" + ref.library().label() + "]",
                ref -> ref.library().icon(),
                Strings.text("engine.editor.action-list-editor.picker.insert-preset.action"),
                Strings.text("engine.editor.action-list-editor.picker.back"),
                (p, ref) -> {
                    List<ActionInstance> body = ref.library().get(ref.name());
                    if (body == null || body.isEmpty()) {
                        Sounds.fail(p);
                        Msg.cant(p, Strings.text("engine.editor.action-list-editor.msg.preset-empty"));
                        reopen(p);
                        return;
                    }
                    list.addAll(Presets.deepCopy(body));
                    Sounds.success(p);
                    announce(p, Msg.SUCCESS, body.size() == 1 ? "pasted-one" : "pasted-many",
                            "count", body.size(), "name", MiniText.escape(ref.name()));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void openSaveAsPreset(Player player) {
        if (list.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("engine.editor.action-list-editor.msg.no-actions"));
            reopen(player);
            return;
        }
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        if (libs.size() == 1) {
            promptSaveName(player, libs.get(0));
            return;
        }
        new PickerMenu<>(Strings.text("engine.editor.action-list-editor.picker.save-to.title"), libs, 0,
                PresetLibrary::label, PresetLibrary::icon,
                Strings.text("engine.editor.action-list-editor.picker.save-to.action"),
                Strings.text("engine.editor.action-list-editor.picker.back"),
                this::promptSaveName, this::reopen).open(player);
    }

    private void promptSaveName(Player player, PresetLibrary library) {
        SignUX.display(player,
                SignUX.inputLines(Strings.text("engine.editor.action-list-editor.sign.preset-name")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (library.exists(trimmed)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.editor.action-list-editor.msg.duplicate",
                        "library", library.label(), "name", trimmed));
                reopen(player);
                return;
            }
            List<ActionInstance> body = library.create(trimmed);
            body.addAll(Presets.deepCopy(list));
            library.save();
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "engine.editor.action-list-editor.feedback.subject-preset",
                    list.size() == 1 ? "engine.editor.action-list-editor.feedback.stored-one"
                            : "engine.editor.action-list-editor.feedback.stored-many",
                    "count", list.size(), "library", MiniText.escape(library.label()),
                    "name", MiniText.escape(trimmed));
            reopen(player);
        });
    }

    private String nameOf(ActionInstance instance) {
        ActionType type = engine.action(instance.typeId);
        return type != null ? type.displayName() : instance.typeId;
    }

    /** The chat record of a saved change; key is a leaf under engine.editor.action-list-editor.feedback. */
    private static void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, "engine.editor.action-list-editor.feedback.subject",
                "engine.editor.action-list-editor.feedback." + key, fills);
    }

    private void reopen(Player player) {
        // Flush on every return so a nested list's latest param values reach the parent params object.
        changed();
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
