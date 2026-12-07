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

    private static final String K = "engine.behaviour.behaviour-list-menu.";

    private final Npc npc;

    private final MenuList<Behaviour> list;

    public BehaviourListMenu(Npc npc, int page) {
        super(text("name"));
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
        reg(size.bottomCenter(), new MenuButton(() -> MenuButton.plain(Material.ARROW, K + "render-back"),
                (p, c) -> new NpcEditMenu(npc).open(p)));
        reg(51, new MenuButton(() -> MenuButton.tile(Material.LEVER, K + "render-quick-links", "click"),
                (p, c) -> new QuickLinksMenu(npc).open(p)));
    }

    private ItemStack render(Behaviour behaviour) {
        Engine engine = engine();
        int index = npc.behaviours().behaviours.indexOf(behaviour);
        TriggerType trigger = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        String triggerName = trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                        : text("trigger-none"));
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;

        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        lore.addEmpty();
        lore.add(text("lore.conditions",
                "count", behaviour.conditions.size()));
        lore.add(text("lore.on-pass",
                "count", behaviour.onPass.size()));
        lore.add(text("lore.on-fail",
                "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(text("lore.click-edit"));
        lore.add(text("lore.click-remove"));
        return MenuStack.of(icon, MiniText.mm(text("title.on-trigger",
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
        lore.wrap(text("render-add.description"));
        lore.addEmpty();
        lore.add(text("render-add.click"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(text("render-add.name")), lore);
    }

    private void openTriggerPicker(Player player) {
        Engine engine = engine();
        if (engine == null) {
            Sounds.fail(player);
            return;
        }
        new PickerMenu<>(text("picker.title"),
                new ArrayList<>(engine.triggers()), 0,
                TriggerType::displayName, TriggerType::icon,
                text("picker.action"),
                text("picker.back"),
                (p, type) -> {
                    Behaviour behaviour = new Behaviour();
                    behaviour.trigger = new TriggerInstance(type.id(), new JsonObject());
                    npc.behaviours().behaviours.add(behaviour);
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, K + "feedback.subject",
                            K + "feedback.added",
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
                        : text("trigger-none"));
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + text("confirm.name"))
                .lore(Strings.lines(K + "confirm.lore",
                        "trigger", triggerName))
                .build();
        new ConfirmMenu(text("confirm.title"), question,
                p -> {
                    npc.behaviours().behaviours.remove(behaviour);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, K + "feedback.subject",
                            K + "feedback.removed",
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

    private static String text(String key, Object... fills) {
        return Strings.text(K + key, fills);
    }
}
