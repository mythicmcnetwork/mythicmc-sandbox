package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class GuisMenu extends ChestMenu {

    public static final String ICON = "🗂";

    private final Engine engine;
    private final HouseManager houses;
    private final GuiStore guis;
    private final ComponentStore components;
    private final House house;

    private final MenuList<CustomGui> menuList;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("gui.guis-menu.not-your-sandbox"));
            return;
        }
        new GuisMenu(SandboxServices.engine(), SandboxServices.houses(), SandboxServices.guiStore(),
                SandboxServices.componentStore(), house, 0).display(player);
    }

    public GuisMenu(Engine engine, HouseManager houses, GuiStore guis, ComponentStore components,
                    House house, int page) {
        super(Strings.text("gui.guis-menu.title"));
        this.engine = engine;
        this.houses = houses;
        this.guis = guis;
        this.components = components;
        this.house = house;
        this.menuList = new MenuList<CustomGui>(this, ChestLayouts.INSIDE, this::row)
                .withSearch(gui -> gui.id);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("gui.guis-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        List<CustomGui> list = new ArrayList<>(guis.guis(house).values());
        menuList.distribute(list, this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(48, new BackToHubButton());
        reg(49, new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ChestButton row(CustomGui gui) {
        Component name = MiniText.mm("<#FCCA56>" + ICON + " <title>" + gui.id);

        Lore lore = new Lore();
        lore.add(Strings.text("gui.guis-menu.row.rows", "count", gui.rows()));
        lore.add(Strings.text("gui.guis-menu.row.slots", "count", gui.slots().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.row.edit"));
        lore.add(Strings.text("gui.guis-menu.row.delete"));

        ItemStack item = MenuStack.of(Material.CHEST, name, lore);
        return new TileButton(item, p -> edit(p, gui), p -> confirmDelete(p, gui));
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("gui.guis-menu.create-tile.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.guis-menu.create-tile.lore"));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.create-tile.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private void edit(Player player, CustomGui gui) {
        new GuiEditMenu(engine, houses, house, guis, components, gui).display(player);
    }

    private void confirmDelete(Player player, CustomGui gui) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Strings.text("gui.guis-menu.confirm-delete.name", "id", gui.id))
                .lore(Strings.lines("gui.guis-menu.confirm-delete.lore")).build();
        new ConfirmMenu(Strings.text("gui.guis-menu.confirm-delete.title"), question,
                p -> {
                    guis.delete(house, gui.id);
                    AuditLog.record(house, p, AuditAction.GUI_DELETED, gui.id, null);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "gui.guis-menu.feedback.subject", "gui.guis-menu.feedback.deleted",
                            "id", MiniText.escape(gui.id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void create(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("gui.guis-menu.create.sign-label")), inputs -> {
            String id = GuiIds.sanitize(inputs[0]);
            if (id.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (guis.guis(house).containsKey(id)) {
                Msg.fail(player, Strings.text("gui.guis-menu.create.already-exists", "id", id));
                Sounds.fail(player);
                reopen(player);
                return;
            }
            CustomGui gui = guis.create(house, id);
            AuditLog.record(house, player, AuditAction.GUI_CREATED, id, null);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "gui.guis-menu.feedback.subject", "gui.guis-menu.feedback.created",
                    "id", MiniText.escape(id));
            new GuiEditMenu(engine, houses, house, guis, components, gui).display(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<#FCCA56>" + ICON + " " + Strings.text("gui.guis-menu.hub-tile.name"));
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("gui.guis-menu.hub-tile.lore"));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.hub-tile.cta"));
        return MenuStack.of(Material.CHEST, name, lore);
    }

    private static final class BackToHubButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            new HouseManageMenu().open(player);
        }

        @Override
        public ItemStack renderButton(Player player) {
            Lore lore = new Lore();
            lore.add(Strings.text("gui.guis-menu.back-to-hub.lore"));
            return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.guis-menu.back-to-hub.name")), lore);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
