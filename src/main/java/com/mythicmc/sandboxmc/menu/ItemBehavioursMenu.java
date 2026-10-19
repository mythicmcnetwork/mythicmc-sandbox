package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.TriggerInstance;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.engine.behaviour.BehaviourMenu;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.engine.trigger.ItemLeftClickTrigger;
import com.mythicmc.sandboxmc.engine.trigger.ItemUseTrigger;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ItemBehavioursMenu extends ChestMenu {

    private static final Set<String> ITEM_TRIGGERS = Set.of(ItemUseTrigger.ID, ItemLeftClickTrigger.ID);

    private final ItemDraft draft;
    private final House house;
    private final List<Behaviour> behaviours;
    private final MenuList<Behaviour> menuList;

    public ItemBehavioursMenu(ItemDraft draft, House house, int page) {
        super(Strings.text("menu.item-behaviours-menu.title"));
        this.draft = draft;
        this.house = house;
        this.behaviours = SandboxServices.itemBehaviours().getOrCreate(house, draft.id());
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("menu.item-behaviours-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    private Engine engine() {
        return SandboxServices.engine();
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(behaviours, this::reg);

        reg(size.minus(2), new TileButton(addTile(), this::openTriggerPicker));
        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
            new ItemEditMenu(draft).open(player);
        }));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(Behaviour behaviour) {
        Engine engine = engine();
        TriggerType trigger = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        String triggerName = triggerName(behaviour);
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;
        int number = behaviours.indexOf(behaviour) + 1;

        Component name = MiniText.mm(Strings.text("menu.item-behaviours-menu.row.name", "trigger", triggerName));
        Lore lore = new Lore();
        lore.add(Strings.text("menu.item-behaviours-menu.row.number", "number", number));
        lore.addEmpty();
        lore.add(Strings.text("menu.item-behaviours-menu.row.conditions", "count", behaviour.conditions.size()));
        lore.add(Strings.text("menu.item-behaviours-menu.row.on-pass", "count", behaviour.onPass.size()));
        lore.add(Strings.text("menu.item-behaviours-menu.row.on-fail", "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(Strings.text("menu.item-behaviours-menu.row.edit-cta"));
        lore.add(Strings.text("menu.item-behaviours-menu.row.remove-cta"));

        ItemStack item = MenuStack.of(icon, name, lore);
        return new TileButton(item,
                player -> {
                    new BehaviourMenu(engine(), house, behaviour, this::reopen).open(player);
                },
                player -> confirmRemove(player, behaviour));
    }

    private String triggerName(Behaviour behaviour) {
        Engine engine = engine();
        TriggerType trigger = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        return trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId : "none");
    }

    private ItemStack addTile() {
        Component name = MiniText.mm(Strings.text("menu.item-behaviours-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.item-behaviours-menu.add.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.item-behaviours-menu.add.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.item-behaviours-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void confirmRemove(Player player, Behaviour behaviour) {
        Component name = MiniText.mm(Strings.text("menu.item-behaviours-menu.remove.name"));
        Lore lore = new Lore();
        Strings.lines("menu.item-behaviours-menu.remove.lore").forEach(lore::add);
        ItemStack question = MenuStack.of(Material.TNT, name, lore);
        new ConfirmMenu(Strings.text("menu.item-behaviours-menu.remove.confirm-title"), question,
                p -> {
                    behaviours.remove(behaviour);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.WARN, "menu.item-behaviours-menu.feedback.subject",
                            "menu.item-behaviours-menu.feedback.removed", "trigger", triggerName(behaviour));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void openTriggerPicker(Player player) {
        Engine engine = engine();
        if (engine == null) {
            Sounds.fail(player);
            return;
        }
        List<TriggerType> options = new ArrayList<>();
        for (TriggerType type : engine.triggers()) {
            if (ITEM_TRIGGERS.contains(type.id())) {
                options.add(type);
            }
        }
        new PickerMenu<>(Strings.text("menu.item-behaviours-menu.picker.title"), options, 0,
                TriggerType::displayName, TriggerType::icon,
                Strings.text("menu.item-behaviours-menu.picker.action-line"),
                Strings.text("menu.item-behaviours-menu.picker.back-label"),
                (p, type) -> {
                    Behaviour behaviour = new Behaviour();
                    behaviour.trigger = new TriggerInstance(type.id(), new JsonObject());
                    behaviours.add(behaviour);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.SUCCESS, "menu.item-behaviours-menu.feedback.subject",
                            "menu.item-behaviours-menu.feedback.added", "trigger", type.displayName());
                    new BehaviourMenu(engine, house, behaviour, this::reopen).open(p);
                },
                this::reopen).open(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
