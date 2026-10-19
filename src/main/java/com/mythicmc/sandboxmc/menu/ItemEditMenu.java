package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class ItemEditMenu extends ChestMenu {

    private final ItemDraft draft;
    private final MenuList<ItemProperty> menuList;

    public ItemEditMenu(ItemDraft draft) {
        this(draft, 0);
    }

    public ItemEditMenu(ItemDraft draft, int page) {
        super(Strings.text("menu.item-edit-menu.title"));
        this.draft = draft;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(titleMM())));
    }

    public void open(Player player) {
        display(player);
    }

    private String titleMM() {
        return draft.hasId()
                ? Strings.text("menu.item-edit-menu.title-with-id", "id", draft.id())
                : Strings.text("menu.item-edit-menu.title");
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(ItemProperties.forMaterial(draft.material()), this::reg);

        reg(size.minus(6), new StaticButton(draft.toItemStack()));

        // Only a stored item has an id, so only it gets behaviours, delete and back.
        if (draft.hasId()) {
            reg(size.minus(2), new TileButton(behavioursTile(), this::openBehaviours));
            reg(size.minus(1), new TileButton(deleteTile(), this::confirmDelete));
            reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
                ItemsMenu.openFor(player);
            }));
        }
        // Close is outside the hasId check: a throwaway draft still needs a way out besides Escape.
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(ItemProperty prop) {
        boolean set = prop.isSet(draft);
        Component name = MiniText.mm("<" + prop.color() + ">" + prop.label());

        Lore lore = new Lore();
        if (set) {
            String value = prop.valueText(draft);
            if (value == null || value.isEmpty()) {
                lore.add(Strings.text("menu.item-edit-menu.row.value-blank"));
            } else {
                lore.add(MiniText.mm(Strings.text("menu.item-edit-menu.row.value-prefix"))
                        .append(Component.text(value)));
            }
        } else {
            lore.add(Strings.text("menu.item-edit-menu.row.not-set"));
        }
        lore.addEmpty();
        lore.add(Strings.text("menu.item-edit-menu.row.edit-cta"));
        if (prop.optional() && set) {
            lore.add(Strings.text("menu.item-edit-menu.row.clear-cta"));
        }

        ItemStack item = MenuStack.of(prop.icon(), name, lore);
        return new TileButton(item,
                player -> prop.edit(player, draft, () -> reopen(player)),
                player -> {
                    if (prop.optional() && prop.isSet(draft)) {
                        prop.clear(player, draft, () -> reopen(player));
                    } else {
                        prop.edit(player, draft, () -> reopen(player));
                    }
                });
    }

    private ItemStack behavioursTile() {
        Component name = MiniText.mm(Strings.text("menu.item-edit-menu.behaviours.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.item-edit-menu.behaviours.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.item-edit-menu.behaviours.cta"));
        return MenuStack.of(Material.REDSTONE, name, lore);
    }

    private ItemStack deleteTile() {
        Component name = MiniText.mm(Strings.text("menu.item-edit-menu.delete.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.item-edit-menu.delete.description", "id", draft.id()));
        lore.addEmpty();
        lore.add(Strings.text("menu.item-edit-menu.delete.cta"));
        return MenuStack.of(Material.TNT, name, lore);
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.item-edit-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void openBehaviours(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        new ItemBehavioursMenu(draft, house, 0).open(player);
    }

    private void confirmDelete(Player player) {
        Component name = MiniText.mm(Strings.text("menu.item-edit-menu.confirm-delete.name", "id", draft.id()));
        Lore lore = new Lore();
        Strings.lines("menu.item-edit-menu.confirm-delete.lore").forEach(lore::add);
        ItemStack question = MenuStack.of(Material.TNT, name, lore);
        new ConfirmMenu(Strings.text("menu.item-edit-menu.confirm-delete.title"), question,
                confirmer -> {
                    House house = SandboxServices.editableHouse(confirmer, Capability.SCRIPTING);
                    if (house != null && SandboxServices.itemBehaviours() != null) {
                        SandboxServices.itemBehaviours().delete(house, draft.id());
                        AuditLog.record(house, confirmer, AuditAction.ITEM_DELETED, "#" + draft.id(), null);
                    }
                    draft.delete();
                    confirmer.closeInventory();
                    Sounds.confirm(confirmer);
                    Msg.changed(confirmer, Msg.WARN, "menu.item-edit-menu.feedback.subject",
                            "menu.item-edit-menu.feedback.deleted", "id", draft.id());
                },
                confirmer -> new ItemEditMenu(draft).open(confirmer)).open(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
