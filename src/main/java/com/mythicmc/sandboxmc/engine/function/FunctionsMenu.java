package com.mythicmc.sandboxmc.engine.function;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetsMenu;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Reached via /functions (root, no Back) and the sandbox-menu hub through openFor (Back returns to the
 * hub).
 */
public final class FunctionsMenu extends ChestMenu {

    private static final String NAME = "#c792ea";

    private final Engine engine;
    private final FunctionStore store;
    private final House house;
    private final Consumer<Player> back; // nullable - null means root (no Back button)

    private final MenuList<String> list;

    public FunctionsMenu(Engine engine, FunctionStore store, House house, int page) {
        this(engine, store, house, page, null);
    }

    public FunctionsMenu(Engine engine, FunctionStore store, House house, int page, Consumer<Player> back) {
        super(Strings.text("engine.function.functions-menu.title"));
        this.engine = engine;
        this.store = store;
        this.house = house;
        this.back = back;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new MenuButton(() -> render(name), (p, c) -> onFunctionClick(p, name)))
                .withSearch(name -> name);
    }

    public void open(Player player) {
        display(player);
    }

    /** Hub entry: a guest with no house gets a fail sound and nothing opens. */
    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("engine.function.functions-menu.no-house"));
            return;
        }
        new FunctionsMenu(SandboxServices.engine(), SandboxServices.functionStore(), house, 0,
                p -> new HouseManageMenu().open(p)).open(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(store.names(house)), this::reg);

        reg(size.bottomCenter() - 2, new MenuButton(this::renderCreate, this::onCreateClick));

        reg(52, new MenuButton(this::renderPresetLibrary, (p, c) -> PresetsMenu.open(p, this::reopen)));

        if (back != null) {
            reg(size.bottomCenter() - 1, new MenuButton(() -> MenuButton.plain(Material.ARROW, "engine.function.functions-menu.back"),
                    (p, c) -> back.accept(p)));
        }
        reg(size.bottomCenter(), new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ItemStack render(String name) {
        List<ActionInstance> body = store.get(house, name);
        int count = body == null ? 0 : body.size();
        Lore lore = new Lore();
        lore.add(Strings.text(count == 1 ? "engine.function.functions-menu.entry.count.one"
                : "engine.function.functions-menu.entry.count.many", "count", count));
        lore.addEmpty();
        lore.add(Strings.text("engine.function.functions-menu.entry.cta"));
        return MenuStack.of(Material.WRITABLE_BOOK, MiniText.mm("<" + NAME + ">" + name), lore);
    }

    private void onFunctionClick(Player player, String name) {
        if (!store.exists(house, name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        new FunctionMenu(engine, store, house, name, this::reopen).open(player);
    }

    private ItemStack renderCreate() {
        return MenuButton.card(Material.LIME_DYE, Strings.text("engine.function.functions-menu.create.name"),
                "engine.function.functions-menu.create", "cta", "cta-template");
    }

    private void onCreateClick(Player player, ButtonClick click) {
        if (click.isRightClick()) {
            openTemplates(player);
        } else {
            promptCreate(player);
        }
    }

    private ItemStack renderPresetLibrary() {
        return MenuButton.card(Material.BUNDLE, Strings.text("engine.function.functions-menu.preset-library.name"),
                "engine.function.functions-menu.preset-library", "cta");
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.function.functions-menu.create.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.exists(house, trimmed)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.function.functions-menu.create.name-taken", "name", trimmed));
                reopen(player);
                return;
            }
            store.create(house, trimmed);
            created(player, trimmed, Strings.text("engine.function.functions-menu.audit.created"), "created");
        });
    }

    private void openTemplates(Player player) {
        new com.mythicmc.sandboxmc.engine.editor.PickerMenu<>(
                Strings.text("engine.function.functions-menu.templates.title"),
                java.util.Arrays.asList(FunctionTemplates.values()), 0,
                FunctionTemplates::displayName, FunctionTemplates::icon,
                Strings.text("engine.function.functions-menu.templates.cta"),
                Strings.text("engine.function.functions-menu.templates.back"),
                this::promptCreateFromTemplate,
                this::reopen).open(player);
    }

    private void promptCreateFromTemplate(Player player, FunctionTemplates template) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.function.functions-menu.create.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || store.exists(house, trimmed)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            store.create(house, trimmed).addAll(template.body());
            created(player, trimmed, Strings.text("engine.function.functions-menu.audit.created-from-template",
                    "template", template.displayName()), "created-template",
                    "template", MiniText.escape(template.displayName()));
        });
    }

    private void created(Player player, String name, String audit, String feedback, Object... fills) {
        AuditLog.record(house, player, AuditAction.FUNCTION_SAVED, name, audit);
        Sounds.success(player);
        Object[] all = new Object[fills.length + 2];
        all[0] = "name";
        all[1] = MiniText.escape(name);
        System.arraycopy(fills, 0, all, 2, fills.length);
        Msg.changed(player, Msg.SUCCESS, "engine.function.functions-menu.feedback.subject",
                "engine.function.functions-menu.feedback." + feedback, all);
        new FunctionMenu(engine, store, house, name, this::reopen).open(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
