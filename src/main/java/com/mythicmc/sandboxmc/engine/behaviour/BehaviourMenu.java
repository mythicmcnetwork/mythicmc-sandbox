package com.mythicmc.sandboxmc.engine.behaviour;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.ConditionListEditor;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.engine.editor.ParamListMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * Owner-agnostic: given the Engine and House directly, so one screen edits NPC and region behaviours. Lists
 * are mutated in place.
 */
public final class BehaviourMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final Behaviour behaviour;
    private final Consumer<Player> back;

    public BehaviourMenu(Engine engine, House house, Behaviour behaviour, Consumer<Player> back) {
        super(Strings.text("engine.behaviour.behaviour-menu.name"), ChestSize.FOUR);
        this.engine = engine;
        this.house = house;
        this.behaviour = behaviour;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected void registerButtons() {
        reg(10, new MenuButton(this::renderTrigger, (p, c) -> openTrigger(p)));
        reg(12, new MenuButton(this::renderConditions, (p, c) -> openConditions(p)));
        reg(14, new MenuButton(this::renderOnPass, (p, c) -> openOnPass(p)));
        reg(16, new MenuButton(this::renderOnFail, (p, c) -> openOnFail(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private TriggerType trigger() {
        return (engine != null && behaviour.trigger != null) ? engine.trigger(behaviour.trigger.typeId) : null;
    }

    private String triggerName() {
        TriggerType trigger = trigger();
        return trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                        : Strings.text("engine.behaviour.behaviour-menu.trigger-none"));
    }

    private ItemStack renderTrigger() {
        TriggerType trigger = trigger();
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;
        int triggerParams = trigger != null ? trigger.params().size() : 0;
        Lore lore = new Lore();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-trigger.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-trigger.settings", "count", triggerParams));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.click-configure"));
        return MenuStack.of(icon, MiniText.mm(Strings.text("engine.behaviour.behaviour-menu.render-trigger.name",
                "trigger", triggerName())), lore);
    }

    private void openTrigger(Player player) {
        TriggerType trigger = trigger();
        if (trigger == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        ParamListMenu.open(player, engine, house, trigger, behaviour.trigger.params,
                Strings.text("engine.behaviour.behaviour-menu.title.trigger", "trigger", triggerName()),
                null, this::reopen);
    }

    private ItemStack renderConditions() {
        String matchMode = behaviour.match == MatchMode.ALL
                ? Strings.text("engine.behaviour.behaviour-menu.match-mode.all")
                : Strings.text("engine.behaviour.behaviour-menu.match-mode.any");
        Lore lore = new Lore();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-conditions.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-conditions.count",
                "count", behaviour.conditions.size()));
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-conditions.match", "mode", matchMode));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.click-edit"));
        return MenuStack.of(Material.COMPARATOR, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-menu.render-conditions.name")), lore);
    }

    private void openConditions(Player player) {
        new ConditionListEditor(engine, house, Strings.text("engine.behaviour.behaviour-menu.title.conditions"),
                behaviour.conditions,
                () -> behaviour.match, m -> behaviour.match = m, 0, this::reopen).open(player);
    }

    private ItemStack renderOnPass() {
        Lore lore = new Lore();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-on-pass.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-on-pass.count",
                "count", behaviour.onPass.size()));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.click-edit"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-menu.render-on-pass.name")), lore);
    }

    private void openOnPass(Player player) {
        new ActionListEditor(engine, house, Strings.text("engine.behaviour.behaviour-menu.title.on-pass"),
                behaviour.onPass, 0, this::reopen).open(player);
    }

    private ItemStack renderOnFail() {
        Lore lore = new Lore();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-on-fail.description"));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.render-on-fail.count",
                "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.behaviour-menu.click-edit"));
        return MenuStack.of(Material.RED_DYE, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-menu.render-on-fail.name")), lore);
    }

    private void openOnFail(Player player) {
        new ActionListEditor(engine, house, Strings.text("engine.behaviour.behaviour-menu.title.on-fail"),
                behaviour.onFail, 0, this::reopen).open(player);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-menu.render-back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                "engine.behaviour.behaviour-menu.render-close.name")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
