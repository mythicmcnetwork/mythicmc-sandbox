package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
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
 * Create goes into whichever library tab is active. Reached via /presets (root, no Back) and openFor (Back
 * returns to the hub).
 */
public final class PresetsMenu extends ChestMenu {

    private static final String NAME = "#d98cff"; // orchid - the preset theme
    private static final int SLOT_TAB = 4;

    private final List<PresetLibrary> libraries;
    private final int activeLib;
    private final Consumer<Player> back; // nullable - null means root (no Back button)

    private final MenuList<String> list;

    public PresetsMenu(List<PresetLibrary> libraries, int activeLib, int page, Consumer<Player> back) {
        super(Strings.text("engine.preset.presets-menu.title"));
        this.libraries = libraries;
        this.activeLib = clamp(libraries, activeLib);
        this.back = back;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new MenuButton(() -> render(name), (p, c) -> onPresetClick(p, name)))
                .withSearch(name -> name);
    }

    public void open(Player player) {
        display(player);
    }

    public static void open(Player player, Consumer<Player> back) {
        // The house library needs scripting rights here; anyone else gets null and sees only their personal
        // library.
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        new PresetsMenu(libs, 0, 0, back).open(player);
    }

    public static void openFor(Player player) {
        open(player, p -> new HouseManageMenu().open(p));
    }

    private PresetLibrary active() {
        return libraries.get(activeLib);
    }

    private static int clamp(List<PresetLibrary> libs, int idx) {
        return libs.isEmpty() ? 0 : Math.floorMod(idx, libs.size());
    }

    @Override
    protected void registerButtons() {
        List<String> names = libraries.isEmpty() ? List.of() : new ArrayList<>(active().names());
        list.distribute(new ArrayList<>(names), this::reg);

        reg(size.bottomCenter() - 2, new MenuButton(this::renderCreate, (p, c) -> promptCreate(p)));

        // With both libraries this switches between them; with one it is a plain badge.
        if (libraries.size() > 1) {
            reg(SLOT_TAB, new MenuButton(() -> tabItem(true), (p, c) -> cycleTab(p)));
        } else if (!libraries.isEmpty()) {
            reg(SLOT_TAB, new MenuButton(() -> tabItem(false), (p, c) -> {}));
        }

        if (back != null) {
            reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
                back.accept(p);
            }));
        }
        reg(size.bottomCenter(), new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ItemStack render(String name) {
        List<ActionInstance> body = active().get(name);
        int count = body == null ? 0 : body.size();
        Lore lore = new Lore();
        lore.add(Strings.text(count == 1 ? "engine.preset.presets-menu.entry.count.one"
                : "engine.preset.presets-menu.entry.count.many", "count", count));
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.presets-menu.entry.cta"));
        return MenuStack.of(Material.BUNDLE, MiniText.mm("<" + NAME + ">" + name), lore);
    }

    private void onPresetClick(Player player, String name) {
        if (!active().exists(name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        new PresetMenu(SandboxServices.engine(), active(), currentHouse(player), name, this::reopen).open(player);
    }

    private ItemStack renderCreate() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.preset.presets-menu.create.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.preset.presets-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("engine.preset.presets-menu.create.name")), lore);
    }

    private ItemStack tabItem(boolean switchable) {
        Lore lore = new Lore();
        lore.add(Strings.text("engine.preset.presets-menu.tab.label", "library", active().label()));
        lore.addEmpty();
        if (switchable) {
            lore.add(Strings.text("engine.preset.presets-menu.tab.cta"));
        }
        return MenuStack.of(active().icon(), MiniText.mm("<" + NAME + ">"
                + Strings.text("engine.preset.presets-menu.tab.name", "library", capitalize(active().label()))), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("engine.preset.presets-menu.back.name")), new Lore());
    }

    private void cycleTab(Player player) {
        new PresetsMenu(libraries, activeLib + 1, 0, back).open(player);
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("engine.preset.presets-menu.create.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (active().exists(trimmed)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("engine.preset.presets-menu.create.name-taken", "name", trimmed));
                reopen(player);
                return;
            }
            active().create(trimmed);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "engine.preset.presets-menu.feedback.subject",
                    "engine.preset.presets-menu.feedback.created", "name", MiniText.escape(trimmed),
                    "library", MiniText.escape(active().label()));
            new PresetMenu(SandboxServices.engine(), active(), currentHouse(player), trimmed, this::reopen).open(player);
        });
    }

    private static House currentHouse(Player player) {
        return SandboxServices.houses() == null ? null : SandboxServices.houses().byInstance(player.getInstance());
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s == null ? "" : s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
