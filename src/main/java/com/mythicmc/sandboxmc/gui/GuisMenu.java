package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Map;

public final class GuisMenu extends HouseIdListMenu<CustomGui> {

    public static final String ICON = "🗂";

    private final Engine engine;
    private final HouseManager houses;
    private final GuiStore guis;
    private final ComponentStore components;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("gui.guis-menu.not-your-sandbox"));
            return;
        }
        new GuisMenu(SandboxServices.engine(), SandboxServices.houses(), SandboxServices.guiStore(),
                SandboxServices.componentStore(), house).display(player);
    }

    public GuisMenu(Engine engine, HouseManager houses, GuiStore guis, ComponentStore components, House house) {
        super("gui.guis-menu", "gui.guis-menu.create.sign-label", "gui.guis-menu.create.already-exists", house, gui -> gui.id);
        this.engine = engine;
        this.houses = houses;
        this.guis = guis;
        this.components = components;
    }

    @Override
    protected Map<String, CustomGui> entries() {
        return guis.guis(house);
    }

    @Override
    protected ItemStack tile(CustomGui gui) {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.guis-menu.row.rows", "count", gui.rows()));
        lore.add(Strings.text("gui.guis-menu.row.slots", "count", gui.slots().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.row.edit"));
        lore.add(Strings.text("gui.guis-menu.row.delete"));
        return MenuStack.of(Material.CHEST, MiniText.mm("<#FCCA56>" + ICON + " <title>" + gui.id), lore);
    }

    @Override
    protected ItemStack createTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.guis-menu.create-tile.lore"));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.create-tile.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("gui.guis-menu.create-tile.name")), lore);
    }

    @Override
    protected String[] backKeys() {
        return new String[] {"gui.guis-menu.back-to-hub.name", "gui.guis-menu.back-to-hub.lore"};
    }

    @Override
    protected void edit(Player player, CustomGui gui) {
        new GuiEditMenu(engine, houses, house, guis, components, gui).display(player);
    }

    @Override
    protected void delete(Player player, String id) {
        guis.delete(house, id);
        AuditLog.record(house, player, AuditAction.GUI_DELETED, id, null);
        Sounds.success(player);
        Msg.changed(player, Msg.WARN, "gui.guis-menu.feedback.subject", "gui.guis-menu.feedback.deleted", "id", MiniText.escape(id));
    }

    @Override
    protected void create(Player player, String id) {
        CustomGui gui = guis.create(house, id);
        AuditLog.record(house, player, AuditAction.GUI_CREATED, id, null);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "gui.guis-menu.feedback.subject", "gui.guis-menu.feedback.created", "id", MiniText.escape(id));
        edit(player, gui);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("gui.guis-menu.hub-tile.lore"));
        lore.addEmpty();
        lore.add(Strings.text("gui.guis-menu.hub-tile.cta"));
        return MenuStack.of(Material.CHEST, MiniText.mm("<#FCCA56>" + ICON + " " + Strings.text("gui.guis-menu.hub-tile.name")), lore);
    }
}
