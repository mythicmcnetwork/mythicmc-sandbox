package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.item.CustomItemStore;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class ItemsMenu extends ChestMenu {

    private final House house;
    private final MenuList<Integer> menuList;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.items-menu.open.not-own-sandbox"));
            return;
        }
        new ItemsMenu(house).open(player);
    }

    private ItemsMenu(House house) {
        super(Strings.text("menu.items-menu.title"));
        this.house = house;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("menu.items-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(house.customItems().ids(), this::reg);

        reg(size.minus(2), new TileButton(createTile(), this::create));
        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
            new HouseManageMenu().open(player);
        }));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(Integer id) {
        CustomItemStore store = house.customItems();
        ItemStack stored = store.get(id);
        Material material = stored != null ? stored.material() : Material.STONE;
        Component custom = stored != null ? stored.get(DataComponents.CUSTOM_NAME, null) : null;
        Component name = custom != null ? custom : MiniText.mm("<white>" + MaterialCatalog.prettyName(material));

        Lore lore = new Lore();
        lore.add(Strings.text("menu.items-menu.row.id", "id", id));
        lore.add(Strings.text("menu.items-menu.row.type", "type", MaterialCatalog.prettyName(material)));
        lore.addEmpty();
        lore.add(Strings.text("menu.items-menu.row.cta"));

        ItemStack item = MenuStack.of(material, name, lore);
        return new TileButton(item, player -> {
            openEditor(player, house, id);
        });
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("menu.items-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.items-menu.create.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.items-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.items-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void create(Player player) {
        int id = house.customItems().create();
        AuditLog.record(house, player, AuditAction.ITEM_CREATED, "#" + id, null);
        openEditor(player, house, id);
        Msg.changed(player, Msg.SUCCESS, "menu.items-menu.feedback.subject", "menu.items-menu.feedback.created",
                "id", id);
    }

    private static void openEditor(Player player, House house, int id) {
        CustomItemStore store = house.customItems();
        ItemDraft draft = ItemDraft.from(store.get(id))
                .id(id)
                .saver(stack -> store.save(id, stack))
                .deleter(() -> store.delete(id));
        draft.applyTo(player);
        new ItemEditMenu(draft).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
