package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Map;

public final class ComponentsMenu extends HouseIdListMenu<GuiComponent> {

    public static final String ICON = "🧩";

    private final Engine engine;
    private final ComponentStore store;

    public ComponentsMenu(Engine engine, ComponentStore store, House house) {
        super("gui.components-menu", "gui.components-menu.create.prompt", "gui.components-menu.create.name-taken",
                house, component -> component.id);
        this.engine = engine;
        this.store = store;
    }

    @Override
    protected Map<String, GuiComponent> entries() {
        return store.components(house);
    }

    @Override
    protected ItemStack tile(GuiComponent component) {
        boolean head = component.material() == Material.PLAYER_HEAD
                && component.headTexture != null && !component.headTexture.isBlank();
        ItemBuilder2 builder = head ? MenuStack.ofHead(component.headTexture) : MenuStack.of(component.material());
        Lore lore = new Lore();
        lore.add(Strings.text("gui.components-menu.entry.id", "id", component.id));
        lore.add(component.onFail().isEmpty()
                ? Strings.text("gui.components-menu.entry.actions", "count", component.onPass().size())
                : Strings.text("gui.components-menu.entry.actions-with-fail",
                        "count", component.onPass().size(), "fail", component.onFail().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.entry.cta-edit"));
        lore.add(Strings.text("gui.components-menu.entry.cta-delete"));
        builder.name(component.name == null || component.name.isBlank()
                ? MiniText.mm("<#FCCA56>" + ICON + " <title>" + component.id)
                : Text.color(component.name)).lore(lore);
        if (component.glow) {
            builder.glowing();
        }
        return builder.build();
    }

    @Override
    protected ItemStack createTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.components-menu.create.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("gui.components-menu.create.name")), lore);
    }

    @Override
    protected String[] backKeys() {
        return new String[] {"gui.components-menu.back-hub.name", "gui.components-menu.back-hub.hint"};
    }

    @Override
    protected void edit(Player player, GuiComponent component) {
        new ComponentEditMenu(engine, house, store, component, this::reopen).display(player);
    }

    @Override
    protected void delete(Player player, String id) {
        store.delete(house, id);
        AuditLog.record(house, player, AuditAction.COMPONENT_DELETED, id, null);
        Sounds.success(player);
        Msg.changed(player, Msg.WARN, "gui.components-menu.feedback.subject", "gui.components-menu.feedback.deleted",
                "id", MiniText.escape(id));
    }

    @Override
    protected void create(Player player, String id) {
        GuiComponent component = store.create(house, id);
        AuditLog.record(house, player, AuditAction.COMPONENT_CREATED, id, null);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "gui.components-menu.feedback.subject", "gui.components-menu.feedback.created",
                "id", MiniText.escape(id));
        edit(player, component);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("gui.components-menu.button.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.button.cta"));
        return MenuStack.of(Material.ITEM_FRAME,
                MiniText.mm("<#FCCA56>" + ICON + " <title>" + Strings.text("gui.components-menu.title")), lore);
    }
}
