package com.mythicmc.sandboxmc.engine.behaviour;

import com.mythicmc.sandboxmc.permission.Gates;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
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
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.NpcEditMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

/**
 * Mutations hit npc.behaviours().behaviours directly, so they persist with the NPC on the next house save.
 */
public final class BehaviourListMenu extends ChestMenu {

    private final Npc npc;

    private final MenuList<Behaviour> list;

    public BehaviourListMenu(Npc npc, int page) {
        super(Strings.text("engine.behaviour.behaviour-list-menu.name"));
        this.npc = npc;
        this.list = new MenuList<Behaviour>(this, ChestLayouts.INSIDE,
                behaviour -> new MenuButton(() -> render(behaviour), (p, c) -> onTileClick(p, behaviour, c)));
    }

    public void open(Player player) {
        display(player);
    }

    private Engine engine() {
        return BehaviourRuntime.engine();
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(npc.behaviours().behaviours), this::reg);

        reg(size.bottomCenter() - 2, new MenuButton(this::renderAdd, (p, c) -> openTriggerPicker(p)));
        reg(size.bottomCenter(), new MenuButton(this::renderBack, (p, c) -> {
            new NpcEditMenu(npc).open(p);
        }));
        reg(51, new MenuButton(this::renderQuickLinks, (p, c) -> {
            new QuickLinksMenu(npc).open(p);
        }));
    }

    private ItemStack render(Behaviour behaviour) {
        Engine engine = engine();
        int index = npc.behaviours().behaviours.indexOf(behaviour);
        TriggerType trigger = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        String triggerName = trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                        : Strings.text("engine.behaviour.behaviour-list-menu.trigger-none"));
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;

        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.lore.conditions",
                "count", behaviour.conditions.size()));
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.lore.on-pass",
                "count", behaviour.onPass.size()));
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.lore.on-fail",
                "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.lore.click-edit"));
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.lore.click-remove"));
        return MenuStack.of(icon, MiniText.mm(Strings.text("engine.behaviour.behaviour-list-menu.title.on-trigger",
                "trigger", triggerName)), lore);
    }

    private void onTileClick(Player player, Behaviour behaviour, ButtonClick click) {
        if (click.isRightClick()) {
            confirmRemove(player, behaviour);
            return;
        }
        new BehaviourMenu(engine(), BehaviourRuntime.houseOf(npc), behaviour, this::reopen).open(player);
    }

    private ItemStack renderAdd() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("engine.behaviour.behaviour-list-menu.render-add.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.render-add.click"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-list-menu.render-add.name")), lore);
    }

    private ItemStack renderQuickLinks() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.behaviour.behaviour-list-menu.render-quick-links.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-list-menu.render-quick-links.click"));
        return MenuStack.of(Material.LEVER, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-list-menu.render-quick-links.name")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-list-menu.render-back.name")), new Lore());
    }

    private void openTriggerPicker(Player player) {
        Engine engine = engine();
        if (engine == null) {
            Sounds.fail(player);
            return;
        }
        new PickerMenu<>(Strings.text("engine.behaviour.behaviour-list-menu.picker.title"),
                new ArrayList<>(engine.triggers()), 0,
                TriggerType::displayName, TriggerType::icon,
                Strings.text("engine.behaviour.behaviour-list-menu.picker.action"),
                Strings.text("engine.behaviour.behaviour-list-menu.picker.back"),
                (p, type) -> {
                    Behaviour behaviour = new Behaviour();
                    behaviour.trigger = new TriggerInstance(type.id(), new JsonObject());
                    npc.behaviours().behaviours.add(behaviour);
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, "engine.behaviour.behaviour-list-menu.feedback.subject",
                            "engine.behaviour.behaviour-list-menu.feedback.added",
                            "trigger", MiniText.escape(type.displayName()));
                    new BehaviourMenu(engine, BehaviourRuntime.houseOf(npc), behaviour, this::reopen).open(p);
                },
                this::reopen).open(player);
    }

    private void confirmRemove(Player player, Behaviour behaviour) {
        Engine engine = engine();
        TriggerType trigger = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        String triggerName = trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                        : Strings.text("engine.behaviour.behaviour-list-menu.trigger-none"));
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Strings.text("engine.behaviour.behaviour-list-menu.confirm.name"))
                .lore(Strings.lines("engine.behaviour.behaviour-list-menu.confirm.lore",
                        "trigger", triggerName))
                .build();
        new ConfirmMenu(Strings.text("engine.behaviour.behaviour-list-menu.confirm.title"), question,
                p -> {
                    npc.behaviours().behaviours.remove(behaviour);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "engine.behaviour.behaviour-list-menu.feedback.subject",
                            "engine.behaviour.behaviour-list-menu.feedback.removed",
                            "trigger", MiniText.escape(triggerName));
                    reopen(p);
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
