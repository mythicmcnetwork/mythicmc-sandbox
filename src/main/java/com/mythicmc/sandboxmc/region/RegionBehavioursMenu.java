package com.mythicmc.sandboxmc.region;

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
import com.mythicmc.sandboxmc.engine.behaviour.BehaviourMenu;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Behaviours bound to one region. The add tile offers only {@link RegionEvents#TRIGGERS}, as NPC triggers never fire
 * on a region.
 */
public final class RegionBehavioursMenu extends ChestMenu {

    private static final String SUBJECT = "region.region-behaviours-menu.feedback.subject";

    private final Engine engine;
    private final House house;
    private final Region region;
    private final Consumer<Player> back;

    private final MenuList<Behaviour> list;

    public RegionBehavioursMenu(Engine engine, House house, Region region, Consumer<Player> back) {
        super(Strings.text("region.region-behaviours-menu.title"));
        this.engine = engine;
        this.house = house;
        this.region = region;
        this.back = back;
        this.list = new MenuList<Behaviour>(this, ChestLayouts.INSIDE,
                behaviour -> new ActionButton(() -> renderBehaviour(behaviour),
                        (p, c) -> onBehaviourClick(p, behaviour, c)));
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(region.behaviours), this::reg);

        reg(size.bottomCenter() - 2, new ActionButton(this::renderAdd, (p, c) -> openTriggerPicker(p)));
        reg(size.bottomCenter(), new ActionButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
    }

    private ItemStack renderBehaviour(Behaviour behaviour) {
        int index = region.behaviours.indexOf(behaviour);
        TriggerType trigger = triggerOf(behaviour);
        String triggerName = triggerName(behaviour);
        Material icon = trigger != null ? trigger.icon() : Material.BARRIER;

        Component name = MiniText.mm(Strings.text("region.region-behaviours-menu.behaviour.title", "trigger", triggerName));
        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        lore.addEmpty();
        lore.add(Strings.text("region.region-behaviours-menu.behaviour.conditions", "count", behaviour.conditions.size()));
        lore.add(Strings.text("region.region-behaviours-menu.behaviour.on-pass", "count", behaviour.onPass.size()));
        lore.add(Strings.text("region.region-behaviours-menu.behaviour.on-fail", "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(Strings.text("region.region-behaviours-menu.behaviour.edit"));
        lore.add(Strings.text("region.region-behaviours-menu.behaviour.remove"));
        return MenuStack.of(icon, name, lore);
    }

    private TriggerType triggerOf(Behaviour behaviour) {
        return (engine != null && behaviour.trigger != null) ? engine.trigger(behaviour.trigger.typeId) : null;
    }

    private String triggerName(Behaviour behaviour) {
        TriggerType trigger = triggerOf(behaviour);
        return trigger != null ? trigger.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId : Strings.text("region.region-behaviours-menu.trigger.none"));
    }

    private void onBehaviourClick(Player player, Behaviour behaviour, ButtonClick click) {
        if (click.isRightClick()) {
            removeBehaviour(player, behaviour);
            return;
        }
        new BehaviourMenu(engine, house, behaviour, this::reopen).open(player);
    }

    private void removeBehaviour(Player player, Behaviour behaviour) {
        String triggerName = triggerName(behaviour);
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("region.region-behaviours-menu.confirm-remove.name"))
                .lore(Style.LORE + Strings.text("region.region-behaviours-menu.confirm-remove.line1"), Style.LORE + Strings.text("region.region-behaviours-menu.confirm-remove.line2"))
                .build();
        new ConfirmMenu(Strings.text("region.region-behaviours-menu.confirm-remove.title"), question,
                p -> {
                    region.behaviours.remove(behaviour);
                    house.regions().save();
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, SUBJECT, "region.region-behaviours-menu.feedback.removed",
                            "region", MiniText.escape(region.name), "trigger", MiniText.escape(triggerName));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private ItemStack renderAdd() {
        Component name = MiniText.mm(Strings.text("region.region-behaviours-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("region.region-behaviours-menu.add.description"));
        lore.addEmpty();
        lore.add(Strings.text("region.region-behaviours-menu.add.click"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("region.region-behaviours-menu.back.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void openTriggerPicker(Player player) {
        if (engine == null) {
            Sounds.fail(player);
            return;
        }
        List<TriggerType> options = new ArrayList<>();
        for (TriggerType type : engine.triggers()) {
            if (RegionEvents.TRIGGERS.contains(type.id())) {
                options.add(type);
            }
        }
        new PickerMenu<>(Strings.text("region.region-behaviours-menu.picker.title"), options, 0,
                TriggerType::displayName, TriggerType::icon, Strings.text("region.region-behaviours-menu.picker.add"), Strings.text("region.region-behaviours-menu.picker.back"),
                (p, type) -> {
                    Behaviour behaviour = new Behaviour();
                    behaviour.trigger = new TriggerInstance(type.id(), new JsonObject());
                    region.behaviours.add(behaviour);
                    house.regions().save();
                    Sounds.success(p);
                    Msg.changed(p, Msg.SUCCESS, SUBJECT, "region.region-behaviours-menu.feedback.added",
                            "region", MiniText.escape(region.name), "trigger", MiniText.escape(type.displayName()));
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
