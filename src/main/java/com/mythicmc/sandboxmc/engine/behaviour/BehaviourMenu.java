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

    private static final String K = "engine.behaviour.behaviour-menu.";

    private final Engine engine;
    private final House house;
    private final Behaviour behaviour;
    private final Consumer<Player> back;

    public BehaviourMenu(Engine engine, House house, Behaviour behaviour, Consumer<Player> back) {
        super(text("name"), ChestSize.FOUR);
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
        reg(14, new MenuButton(() -> renderList(Material.LIME_DYE, "render-on-pass", behaviour.onPass.size()),
                (p, c) -> openOnPass(p)));
        reg(16, new MenuButton(() -> renderList(Material.RED_DYE, "render-on-fail", behaviour.onFail.size()),
                (p, c) -> openOnFail(p)));

        reg(size.bottomCenter() - 1, new MenuButton(() -> MenuButton.plain(Material.ARROW, K + "render-back"),
                (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(() -> MenuButton.plain(Material.BARRIER, K + "render-close"),
                (p, c) -> p.closeInventory()));
    }

    private TriggerType trigger() {
        return (engine != null && behaviour.trigger != null) ? engine.trigger(behaviour.trigger.typeId) : null;
    }

    private String triggerName() {
        TriggerType trigger = trigger();
        return trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                        : text("trigger-none"));
    }

    private ItemStack renderTrigger() {
        TriggerType trigger = trigger();
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;
        int triggerParams = trigger != null ? trigger.params().size() : 0;
        Lore lore = new Lore();
        lore.add(text("render-trigger.description"));
        lore.addEmpty();
        lore.add(text("render-trigger.settings", "count", triggerParams));
        lore.addEmpty();
        lore.add(text("click-configure"));
        return MenuStack.of(icon, MiniText.mm(text("render-trigger.name",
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
                text("title.trigger", "trigger", triggerName()),
                null, this::reopen);
    }

    private ItemStack renderConditions() {
        String matchMode = behaviour.match == MatchMode.ALL
                ? text("match-mode.all")
                : text("match-mode.any");
        Lore lore = new Lore();
        lore.add(text("render-conditions.description"));
        lore.addEmpty();
        lore.add(text("render-conditions.count",
                "count", behaviour.conditions.size()));
        lore.add(text("render-conditions.match", "mode", matchMode));
        lore.addEmpty();
        lore.add(text("click-edit"));
        return MenuStack.of(Material.COMPARATOR, MiniText.mm(text("render-conditions.name")), lore);
    }

    private void openConditions(Player player) {
        new ConditionListEditor(engine, house, text("title.conditions"),
                behaviour.conditions,
                () -> behaviour.match, m -> behaviour.match = m, 0, this::reopen).open(player);
    }

    /** An action list tile: description, count, edit hint. */
    private static ItemStack renderList(Material icon, String key, int count) {
        Lore lore = new Lore();
        lore.add(text(key + ".description"));
        lore.addEmpty();
        lore.add(text(key + ".count", "count", count));
        lore.addEmpty();
        lore.add(text("click-edit"));
        return MenuStack.of(icon, MiniText.mm(text(key + ".name")), lore);
    }

    private void openOnPass(Player player) {
        new ActionListEditor(engine, house, text("title.on-pass"),
                behaviour.onPass, 0, this::reopen).open(player);
    }

    private void openOnFail(Player player) {
        new ActionListEditor(engine, house, text("title.on-fail"),
                behaviour.onFail, 0, this::reopen).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }

    private static String text(String key, Object... fills) {
        return Strings.text(K + key, fills);
    }
}
