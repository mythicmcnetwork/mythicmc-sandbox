package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.ConditionListEditor;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

public final class ComponentEditMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final ComponentStore store;
    private final GuiComponent component;
    private final Consumer<Player> back;

    public ComponentEditMenu(Engine engine, House house, ComponentStore store, GuiComponent component,
                             Consumer<Player> back) {
        super(Strings.text("gui.component-edit-menu.title"), ChestSize.FIVE);
        this.engine = engine;
        this.house = house;
        this.store = store;
        this.component = component;
        this.back = back;
    }

    @Override
    protected void registerButtons() {
        boolean isHead = component.material() == Material.PLAYER_HEAD;

        reg(10, new TileButton(materialTile(), this::pickMaterial));
        reg(11, new TileButton(nameTile(), this::editName));
        reg(12, new TileButton(loreTile(), this::editLore));
        reg(13, new TileButton(glowTile(), this::toggleGlow));
        if (isHead) {
            reg(14, new TileButton(headTile(), this::editHeadTexture));
        }

        reg(16, new StaticButton(component.toItem()));

        reg(19, new TileButton(conditionsTile(), this::editConditions));
        reg(20, new TileButton(onPassTile(), this::editOnPass));
        reg(21, new TileButton(onFailTile(), this::editOnFail));

        reg(size.bottomCenter() - 1, new TileButton(backTile(), p -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack materialTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.material.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.material.current", "material", prettyMaterial(component.materialKey)));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.choose"));
        return MenuStack.of(Material.ITEM_FRAME, name, lore);
    }

    private ItemStack nameTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.name.name"));
        Lore lore = new Lore();
        lore.add(component.name == null || component.name.isBlank()
                ? Strings.text("gui.component-edit-menu.name.default")
                : Strings.text("gui.component-edit-menu.name.current", "name", component.name));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.edit"));
        return MenuStack.of(Material.NAME_TAG, name, lore);
    }

    private ItemStack loreTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.lore.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.lore.lines", "count", component.lore().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.edit"));
        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }

    private ItemStack glowTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.glow.name"));
        Lore lore = new Lore();
        lore.add(Strings.text(component.glow ? "gui.component-edit-menu.glow.on" : "gui.component-edit-menu.glow.off"));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.toggle"));
        ItemStack item = MenuStack.of(Material.GLOWSTONE_DUST, name, lore);
        return component.glow
                ? new com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2(item).glowing().build()
                : item;
    }

    private ItemStack headTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.head.name"));
        Lore lore = new Lore();
        lore.add(Strings.text(component.headTexture == null || component.headTexture.isBlank()
                ? "gui.component-edit-menu.head.set-none" : "gui.component-edit-menu.head.set-yes"));
        lore.add(Strings.text("gui.component-edit-menu.head.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.set"));
        return MenuStack.of(Material.PLAYER_HEAD, name, lore);
    }

    private ItemStack conditionsTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.conditions.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.conditions.hint"));
        String mode = component.match() == com.mythicmc.sandboxmc.engine.MatchMode.ALL
                ? Strings.text("gui.component-edit-menu.conditions.mode.all")
                : Strings.text("gui.component-edit-menu.conditions.mode.any");
        lore.add(Strings.text("gui.component-edit-menu.conditions.summary",
                "count", component.conditions().size(), "mode", mode));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.edit"));
        return MenuStack.of(Material.COMPARATOR, name, lore);
    }

    private ItemStack onPassTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.on-pass.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.on-pass.hint"));
        lore.add(Strings.text("gui.component-edit-menu.set-count", "count", component.onPass().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.edit"));
        return MenuStack.of(Material.REDSTONE, name, lore);
    }

    private ItemStack onFailTile() {
        Component name = MiniText.mm(Strings.text("gui.component-edit-menu.on-fail.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.on-fail.hint"));
        lore.add(Strings.text("gui.component-edit-menu.set-count", "count", component.onFail().size()));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-edit-menu.cta.edit"));
        return MenuStack.of(Material.REDSTONE_TORCH, name, lore);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-edit-menu.back.hint"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.component-edit-menu.back.name")), lore);
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("gui.component-edit-menu.close.name")), new Lore());
    }

    private void pickMaterial(Player player) {
        new MaterialPickerMenu(0, "",
                (p, mat) -> {
                    component.materialKey = mat.key().asString();
                    store.save(house);
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, "gui.component-edit-menu.feedback.subject",
                            "gui.component-edit-menu.feedback.material", "id", MiniText.escape(component.id),
                            "material", MiniText.escape(prettyMaterial(component.materialKey)));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void editName(Player player) {
        ChatInput.open(player, Strings.text("gui.component-edit-menu.name.prompt"),
                component.name == null ? "" : component.name, raw -> {
                    if (raw != null) {
                        component.name = raw;
                        store.save(house);
                        Sounds.success(player);
                        if (raw.isBlank()) {
                            Msg.changed(player, Msg.WARN, "gui.component-edit-menu.feedback.subject",
                                    "gui.component-edit-menu.feedback.name-cleared", "id", MiniText.escape(component.id));
                        } else {
                            Msg.changed(player, Msg.SUCCESS, "gui.component-edit-menu.feedback.subject",
                                    "gui.component-edit-menu.feedback.name", "id", MiniText.escape(component.id),
                                    "name", MiniText.escape(raw));
                        }
                    }
                    reopen(player);
                });
    }

    private void editLore(Player player) {
        new ComponentLoreMenu(component, () -> store.save(house), this::reopen).display(player);
    }

    private void toggleGlow(Player player) {
        component.glow = !component.glow;
        store.save(house);
        Msg.changed(player, component.glow ? Msg.SUCCESS : Msg.WARN, "gui.component-edit-menu.feedback.subject",
                component.glow ? "gui.component-edit-menu.feedback.glow-on" : "gui.component-edit-menu.feedback.glow-off",
                "id", MiniText.escape(component.id));
        reopen(player);
    }

    private void editHeadTexture(Player player) {
        ChatInput.open(player, Strings.text("gui.component-edit-menu.head.prompt"),
                component.headTexture == null ? "" : component.headTexture, raw -> {
                    if (raw != null) {
                        component.headTexture = raw.isBlank() ? null : raw.trim();
                        store.save(house);
                        Sounds.success(player);
                        if (component.headTexture == null) {
                            Msg.changed(player, Msg.WARN, "gui.component-edit-menu.feedback.subject",
                                    "gui.component-edit-menu.feedback.head-cleared", "id", MiniText.escape(component.id));
                        } else {
                            Msg.changed(player, Msg.SUCCESS, "gui.component-edit-menu.feedback.subject",
                                    "gui.component-edit-menu.feedback.head", "id", MiniText.escape(component.id));
                        }
                    }
                    reopen(player);
                });
    }

    private void editConditions(Player player) {
        new ConditionListEditor(engine, house, Strings.text("gui.component-edit-menu.conditions.label"), component.conditions(),
                component::match, m -> component.match = m, 0, saveAndReopen()).open(player);
    }

    private void editOnPass(Player player) {
        new ActionListEditor(engine, house, Strings.text("gui.component-edit-menu.on-pass.label"), component.onPass(), 0, saveAndReopen()).open(player);
    }

    private void editOnFail(Player player) {
        new ActionListEditor(engine, house, Strings.text("gui.component-edit-menu.on-fail.label"), component.onFail(), 0, saveAndReopen()).open(player);
    }

    private Consumer<Player> saveAndReopen() {
        return p -> {
            store.save(house);
            reopen(p);
        };
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    private static String prettyMaterial(String keyString) {
        if (keyString == null) {
            return Strings.text("gui.component-edit-menu.material.default");
        }
        String name = keyString.contains(":") ? keyString.substring(keyString.indexOf(':') + 1) : keyString;
        return name.replace('_', ' ');
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
