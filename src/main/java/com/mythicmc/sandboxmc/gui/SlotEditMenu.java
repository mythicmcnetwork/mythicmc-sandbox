package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.ConditionListEditor;
import com.mythicmc.sandboxmc.house.House;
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

public final class SlotEditMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final GuiStore guis;
    private final ComponentStore components;
    private final CustomGui gui;
    private final int slotIndex;
    private final GuiSlot slot;

    public SlotEditMenu(Engine engine, House house, GuiStore guis, ComponentStore components,
                        CustomGui gui, int slotIndex) {
        super(Strings.text("gui.slot-edit-menu.title", "index", slotIndex), ChestSize.FOUR);
        this.engine = engine;
        this.house = house;
        this.guis = guis;
        this.components = components;
        this.gui = gui;
        this.slotIndex = slotIndex;
        this.slot = gui.slots().get(slotIndex);
    }

    @Override
    protected void registerButtons() {
        GuiComponent component = slot == null || slot.componentId == null ? null
                : components.get(house, slot.componentId);

        reg(10, new TileButton(componentTile(), this::pickComponent));
        reg(11, new TileButton(editComponentTile(component),
                component == null ? null : p -> editComponent(p, component)));
        reg(13, new TileButton(conditionsTile(), this::editConditions));
        reg(14, new TileButton(onPassTile(), this::editOnPass));
        reg(15, new TileButton(onFailTile(), this::editOnFail));

        reg(size.bottomCenter() - 1, new TileButton(backTile(), p -> {
            new GuiLayoutMenu(engine, house, guis, components, gui).display(p);
        }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack componentTile() {
        Component name = MiniText.mm(Strings.text("gui.slot-edit-menu.component-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.slot-edit-menu.component-tile.current", "value",
                slot == null || slot.componentId == null
                        ? Strings.text("gui.slot-edit-menu.component-tile.none") : slot.componentId));
        lore.addEmpty();
        lore.add(Strings.text("gui.slot-edit-menu.cta.choose"));
        return MenuStack.of(Material.ITEM_FRAME, name, lore);
    }

    private ItemStack editComponentTile(GuiComponent component) {
        Component name = MiniText.mm(Strings.text("gui.slot-edit-menu.edit-component-tile.name"));
        Lore lore = new Lore();
        if (component == null) {
            lore.add(Strings.text("gui.slot-edit-menu.edit-component-tile.pick-first"));
            lore.addEmpty();
            lore.add(Strings.text("gui.slot-edit-menu.edit-component-tile.unavailable"));
        } else {
            lore.add(Strings.text("gui.slot-edit-menu.edit-component-tile.description"));
            lore.add(Strings.text("gui.slot-edit-menu.edit-component-tile.shared"));
            lore.addEmpty();
            lore.add(Strings.text("gui.slot-edit-menu.cta.edit"));
        }
        return MenuStack.of(Material.CRAFTING_TABLE, name, lore);
    }

    private ItemStack conditionsTile() {
        Component name = MiniText.mm(Strings.text("gui.slot-edit-menu.conditions-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.slot-edit-menu.set", "value", slotOr(slot == null ? 0 : slot.conditions().size())));
        lore.add(Strings.text("gui.slot-edit-menu.inherit-hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.slot-edit-menu.cta.edit"));
        return MenuStack.of(Material.COMPARATOR, name, lore);
    }

    private ItemStack onPassTile() {
        Component name = MiniText.mm(Strings.text("gui.slot-edit-menu.on-pass-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.slot-edit-menu.set", "value", slotOr(slot == null ? 0 : slot.onPass().size())));
        lore.add(Strings.text("gui.slot-edit-menu.inherit-hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.slot-edit-menu.cta.edit"));
        return MenuStack.of(Material.REDSTONE, name, lore);
    }

    private ItemStack onFailTile() {
        Component name = MiniText.mm(Strings.text("gui.slot-edit-menu.on-fail-tile.name"));
        Lore lore = new Lore();
        lore.add(Strings.text("gui.slot-edit-menu.set", "value", slotOr(slot == null ? 0 : slot.onFail().size())));
        lore.add(Strings.text("gui.slot-edit-menu.inherit-hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.slot-edit-menu.cta.edit"));
        return MenuStack.of(Material.REDSTONE_TORCH, name, lore);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.slot-edit-menu.back-tile.lore"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.slot-edit-menu.back-tile.name")), lore);
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("gui.slot-edit-menu.close-tile.name")), new Lore());
    }

    private static String slotOr(int n) {
        return n == 0 ? Strings.text("gui.slot-edit-menu.inherit") : Integer.toString(n);
    }

    private void pickComponent(Player player) {
        new ComponentPickerMenu(engine, house, components, 0,
                (p, component) -> {
                    if (slot != null) {
                        slot.componentId = component.id;
                    } else {
                        gui.slots().put(slotIndex, new GuiSlot(component.id));
                    }
                    guis.save(house);
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, "gui.slot-edit-menu.feedback.subject", "gui.slot-edit-menu.feedback.component",
                            "id", MiniText.escape(gui.id), "slot", slotIndex, "component", MiniText.escape(component.id));
                    reopen(p);
                },
                this::reopen).display(player);
    }

    private void editComponent(Player player, GuiComponent component) {
        new ComponentEditMenu(engine, house, components, component, this::reopen).display(player);
    }

    private void editConditions(Player player) {
        if (slot == null) {
            Sounds.fail(player);
            return;
        }
        new ConditionListEditor(engine, house, Strings.text("gui.slot-edit-menu.editor.conditions"), slot.conditions(),
                slot::match, m -> slot.match = m, 0, saveAndReopen()).open(player);
    }

    private void editOnPass(Player player) {
        if (slot == null) {
            Sounds.fail(player);
            return;
        }
        new ActionListEditor(engine, house, Strings.text("gui.slot-edit-menu.editor.on-click"), slot.onPass(), 0, saveAndReopen()).open(player);
    }

    private void editOnFail(Player player) {
        if (slot == null) {
            Sounds.fail(player);
            return;
        }
        new ActionListEditor(engine, house, Strings.text("gui.slot-edit-menu.editor.on-click-fail"), slot.onFail(), 0, saveAndReopen()).open(player);
    }

    private Consumer<Player> saveAndReopen() {
        return p -> {
            guis.save(house);
            reopen(p);
        };
    }

    private void reopen(Player player) {
        new SlotEditMenu(engine, house, guis, components, gui, slotIndex).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
