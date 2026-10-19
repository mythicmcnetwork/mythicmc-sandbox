package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class GuiEditMenu extends ChestMenu {

    private static final int MAX_ROWS = 6;

    private final Engine engine;
    private final HouseManager houses;
    private final House house;
    private final GuiStore guis;
    private final ComponentStore components;
    private final CustomGui gui;

    public GuiEditMenu(Engine engine, House house, GuiStore guis, ComponentStore components, CustomGui gui) {
        this(engine, null, house, guis, components, gui);
    }

    public GuiEditMenu(Engine engine, HouseManager houses, House house, GuiStore guis,
                       ComponentStore components, CustomGui gui) {
        super(Strings.text("gui.gui-edit-menu.title", "id", gui.id), ChestSize.FOUR);
        this.engine = engine;
        this.houses = houses;
        this.house = house;
        this.guis = guis;
        this.components = components;
        this.gui = gui;
    }

    @Override
    protected void registerButtons() {
        reg(11, new TileButton(titleTile(), this::editTitle));
        reg(12, new TileButton(rowsTile(), this::editRows));
        reg(13, new TileButton(fillTile(), this::fillEmpty));
        reg(14, new TileButton(layoutTile(), this::editLayout));
        reg(15, new TileButton(previewTile(), this::preview));

        reg(size.bottomCenter() - 1, new TileButton(backTile(), p -> {
            new GuisMenu(engine, houses, guis, components, house, 0).display(p);
        }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack titleTile() {
        Component name = MiniText.mm(Strings.text("gui.gui-edit-menu.title-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-edit-menu.title-tile.lore.shown"));
        lore.add(Strings.text("gui.gui-edit-menu.title-tile.lore.current", "value",
                gui.title == null || gui.title.isBlank()
                        ? Strings.text("gui.gui-edit-menu.title-tile.lore.unset") : gui.title));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-edit-menu.title-tile.lore.cta"));
        return MenuStack.of(Material.NAME_TAG, name, lore);
    }

    private ItemStack rowsTile() {
        Component name = MiniText.mm(Strings.text("gui.gui-edit-menu.rows-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-edit-menu.rows-tile.lore.height", "max", MAX_ROWS));
        lore.add(Strings.text("gui.gui-edit-menu.rows-tile.lore.current", "rows", gui.rows()));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-edit-menu.rows-tile.lore.cta"));
        return MenuStack.of(Material.LADDER, name, lore);
    }

    private ItemStack fillTile() {
        int empty = emptySlots().size();
        Component name = MiniText.mm(Strings.text("gui.gui-edit-menu.fill-tile.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.gui-edit-menu.fill-tile.lore.description"));
        lore.add(Strings.text("gui.gui-edit-menu.fill-tile.lore.empty", "count", empty));
        lore.addEmpty();
        lore.add(empty == 0 ? Strings.text("gui.gui-edit-menu.fill-tile.lore.none")
                : Strings.text("gui.gui-edit-menu.fill-tile.lore.cta"));
        return MenuStack.of(Material.GRAY_STAINED_GLASS_PANE, name, lore);
    }

    private java.util.List<Integer> emptySlots() {
        java.util.List<Integer> empty = new java.util.ArrayList<>();
        for (int i = 0; i < gui.rows() * 9; i++) {
            GuiSlot slot = gui.slots().get(i);
            if (slot == null || slot.componentId == null) {
                empty.add(i);
            }
        }
        return empty;
    }

    private void fillEmpty(Player player) {
        if (emptySlots().isEmpty()) {
            Sounds.fail(player);
            return;
        }
        new ComponentPickerMenu(engine, house, components, 0,
                (p, component) -> {
                    for (int i : emptySlots()) {
                        gui.slots().put(i, new GuiSlot(component.id));
                    }
                    guis.save(house);
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, "gui.gui-edit-menu.feedback.subject", "gui.gui-edit-menu.feedback.filled",
                            "id", MiniText.escape(gui.id), "component", MiniText.escape(component.id));
                    reopen(p);
                },
                this::reopen).display(player);
    }

    private ItemStack layoutTile() {
        Component name = MiniText.mm(Strings.text("gui.gui-edit-menu.layout-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-edit-menu.layout-tile.lore.description"));
        lore.add(Strings.text("gui.gui-edit-menu.layout-tile.lore.filled", "count", gui.slots().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-edit-menu.layout-tile.lore.cta"));
        return MenuStack.of(Material.CHEST, name, lore);
    }

    private ItemStack previewTile() {
        Component name = MiniText.mm(Strings.text("gui.gui-edit-menu.preview-tile.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.gui-edit-menu.preview-tile.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-edit-menu.preview-tile.lore.cta"));
        return MenuStack.of(Material.ENDER_EYE, name, lore);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-edit-menu.back-tile.lore"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.gui-edit-menu.back-tile.name")), lore);
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("gui.gui-edit-menu.close-tile.name")), new Lore());
    }

    private void editTitle(Player player) {
        ChatInput.open(player, Strings.text("gui.gui-edit-menu.edit-title.prompt"),
                gui.title == null ? "" : gui.title, raw -> {
                    if (raw != null) {
                        gui.title = raw;
                        guis.save(house);
                        Sounds.success(player);
                        if (raw.isBlank()) {
                            Msg.changed(player, Msg.WARN, "gui.gui-edit-menu.feedback.subject",
                                    "gui.gui-edit-menu.feedback.title-cleared", "id", MiniText.escape(gui.id));
                        } else {
                            Msg.changed(player, Msg.SUCCESS, "gui.gui-edit-menu.feedback.subject",
                                    "gui.gui-edit-menu.feedback.title", "id", MiniText.escape(gui.id),
                                    "title", MiniText.escape(raw));
                        }
                    }
                    reopen(player);
                });
    }

    private void editRows(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("gui.gui-edit-menu.edit-rows.sign.label"),
                Strings.text("gui.gui-edit-menu.edit-rows.sign.hint", "max", MAX_ROWS)), inputs -> {
            try {
                int rows = Integer.parseInt(inputs[0].trim());
                if (rows < 1 || rows > MAX_ROWS) {
                    Msg.fail(player, Strings.text("gui.gui-edit-menu.edit-rows.error.range", "max", MAX_ROWS));
                    Sounds.fail(player);
                } else {
                    gui.rows = rows;
                    guis.save(house);
                    Sounds.success(player);
                    Msg.changed(player, Msg.SUCCESS, "gui.gui-edit-menu.feedback.subject",
                            "gui.gui-edit-menu.feedback.rows", "id", MiniText.escape(gui.id), "rows", rows);
                    long hidden = gui.slots().entrySet().stream()
                            .filter(e -> e.getKey() >= rows * 9 && e.getValue().componentId != null).count();
                    if (hidden > 0) {
                        Msg.warn(player, Strings.text(hidden == 1
                                ? "gui.gui-edit-menu.edit-rows.hidden.one"
                                : "gui.gui-edit-menu.edit-rows.hidden.many", "count", hidden));
                    }
                }
            } catch (NumberFormatException e) {
                Msg.fail(player, Strings.text("gui.gui-edit-menu.edit-rows.error.invalid", "max", MAX_ROWS));
                Sounds.fail(player);
            }
            reopen(player);
        });
    }

    private void editLayout(Player player) {
        new GuiLayoutMenu(engine, house, guis, components, gui).display(player);
    }

    private void preview(Player player) {
        new CustomGuiMenu(engine, house, gui, components).display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
