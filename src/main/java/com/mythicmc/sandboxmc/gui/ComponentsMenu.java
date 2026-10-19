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
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class ComponentsMenu extends ChestMenu {

    public static final String ICON = "🧩";

    private final Engine engine;
    private final ComponentStore store;
    private final House house;

    private final MenuList<GuiComponent> menuList;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("gui.components-menu.no-house"));
            return;
        }
        new ComponentsMenu(SandboxServices.engine(), SandboxServices.componentStore(), house, 0).display(player);
    }

    public ComponentsMenu(Engine engine, ComponentStore store, House house, int page) {
        super(Strings.text("gui.components-menu.title"));
        this.engine = engine;
        this.store = store;
        this.house = house;
        this.menuList = new MenuList<GuiComponent>(this, ChestLayouts.INSIDE, this::row)
                .withSearch(component -> component.id);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("gui.components-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        List<GuiComponent> list = new ArrayList<>(store.components(house).values());
        menuList.distribute(list, this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(48, new BackToHubButton());
        reg(49, new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ChestButton row(GuiComponent component) {
        return new TileButton(componentTile(component), p -> edit(p, component), p -> confirmDelete(p, component));
    }

    private ItemStack componentTile(GuiComponent component) {
        boolean head = component.material() == Material.PLAYER_HEAD
                && component.headTexture != null && !component.headTexture.isBlank();
        ItemBuilder2 builder = head ? MenuStack.ofHead(component.headTexture) : MenuStack.of(component.material());

        Component name = (component.name == null || component.name.isBlank())
                ? MiniText.mm("<#FCCA56>" + ICON + " <title>" + component.id)
                : Text.color(component.name);

        Lore lore = new Lore();
        lore.add(Strings.text("gui.components-menu.entry.id", "id", component.id));
        lore.add(component.onFail().isEmpty()
                ? Strings.text("gui.components-menu.entry.actions", "count", component.onPass().size())
                : Strings.text("gui.components-menu.entry.actions-with-fail",
                        "count", component.onPass().size(), "fail", component.onFail().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.entry.cta-edit"));
        lore.add(Strings.text("gui.components-menu.entry.cta-delete"));

        builder.name(name).lore(lore);
        if (component.glow) {
            builder.glowing();
        }
        return builder.build();
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("gui.components-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.components-menu.create.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private void edit(Player player, GuiComponent component) {
        new ComponentEditMenu(engine, house, store, component, this::reopen).display(player);
    }

    private void confirmDelete(Player player, GuiComponent component) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Strings.text("gui.components-menu.confirm-delete.name", "id", component.id))
                .lore(Strings.lines("gui.components-menu.confirm-delete.lore").toArray(new String[0])).build();
        new ConfirmMenu(Strings.text("gui.components-menu.confirm-delete.title"), question,
                p -> {
                    store.delete(house, component.id);
                    AuditLog.record(house, p, AuditAction.COMPONENT_DELETED, component.id, null);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "gui.components-menu.feedback.subject", "gui.components-menu.feedback.deleted",
                            "id", MiniText.escape(component.id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void create(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("gui.components-menu.create.prompt")), inputs -> {
            String id = GuiIds.sanitize(inputs[0]);
            if (id.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.components(house).containsKey(id)) {
                Msg.fail(player, Strings.text("gui.components-menu.create.name-taken", "id", id));
                Sounds.fail(player);
                reopen(player);
                return;
            }
            GuiComponent component = store.create(house, id);
            AuditLog.record(house, player, AuditAction.COMPONENT_CREATED, id, null);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "gui.components-menu.feedback.subject", "gui.components-menu.feedback.created",
                    "id", MiniText.escape(id));
            new ComponentEditMenu(engine, house, store, component, this::reopen).display(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<#FCCA56>" + ICON + " <title>" + Strings.text("gui.components-menu.title"));
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("gui.components-menu.button.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.components-menu.button.cta"));
        return MenuStack.of(Material.ITEM_FRAME, name, lore);
    }

    private static final class BackToHubButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            new HouseManageMenu().open(player);
        }

        @Override
        public ItemStack renderButton(Player player) {
            Lore lore = new Lore();
            lore.add(Strings.text("gui.components-menu.back-hub.hint"));
            return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.components-menu.back-hub.name")), lore);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
