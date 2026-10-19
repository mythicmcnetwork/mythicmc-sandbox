package com.mythicmc.sandboxmc.blocktrigger;

import com.mythicmc.sandboxmc.permission.Gates;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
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
import com.mythicmc.sandboxmc.engine.trigger.OnBlockBreakTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockPlaceTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockPoweredTrigger;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BlockTriggerMenu extends ChestMenu {

    private static final Set<String> BLOCK_TRIGGERS = Set.of(OnBlockBreakTrigger.ID, OnBlockPlaceTrigger.ID, OnBlockPoweredTrigger.ID);
    // Regen delays the tile cycles through, 0 = off.
    private static final int[] REGEN_STEPS = {0, 5, 10, 30, 60, 120};

    private final Engine engine;
    private final House house;
    private final BlockVec pos;
    private final BlockTrigger trigger;
    private final MenuList<Behaviour> list;

    public BlockTriggerMenu(Engine engine, House house, BlockVec pos, BlockTrigger trigger) {
        super(Strings.text("blocktrigger.block-trigger-menu.title"));
        this.engine = engine;
        this.house = house;
        this.pos = pos;
        this.trigger = trigger;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                behaviour -> new ActionTile(() -> renderBehaviour(behaviour),
                        (p, c) -> onBehaviourClick(p, behaviour, c)));
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(trigger.behaviours), this::reg);

        reg(size.bottomCenter() - 4, new ActionTile(this::renderAdd, (p, c) -> openTriggerPicker(p)));
        reg(size.bottomCenter() - 3, new ActionTile(this::renderUnbreakable, (p, c) -> toggleUnbreakable(p)));
        reg(size.bottomCenter() - 2, new ActionTile(this::renderRegen, (p, c) -> cycleRegen(p)));
        reg(size.bottomCenter() - 1, new ActionTile(this::renderUnwire, (p, c) -> confirmUnwire(p)));
        reg(size.bottomCenter(), new ActionTile(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private void save() {
        SandboxServices.blockTriggers().save(house);
    }

    private ItemStack renderBehaviour(Behaviour behaviour) {
        int index = trigger.behaviours.indexOf(behaviour);
        TriggerType type = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        String triggerName = type != null ? type.displayName()
                : (behaviour.trigger != null ? behaviour.trigger.typeId
                    : Strings.text("blocktrigger.block-trigger-menu.behaviour.trigger-fallback"));
        Material icon = type != null ? type.icon() : Material.BARRIER;

        Component name = MiniText.mm(Strings.text("blocktrigger.block-trigger-menu.behaviour.name", "trigger", triggerName));
        Lore lore = new Lore();
        lore.add("<dark_gray>#" + (index + 1));
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.behaviour.conditions", "count", behaviour.conditions.size()));
        lore.add(Strings.text("blocktrigger.block-trigger-menu.behaviour.on-pass", "count", behaviour.onPass.size()));
        lore.add(Strings.text("blocktrigger.block-trigger-menu.behaviour.on-fail", "count", behaviour.onFail.size()));
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.behaviour.edit-hint"));
        lore.add(Strings.text("blocktrigger.block-trigger-menu.behaviour.remove-hint"));
        return MenuStack.of(icon, name, lore);
    }

    private void onBehaviourClick(Player player, Behaviour behaviour, ButtonClick click) {
        if (click.isRightClick()) {
            removeBehaviour(player, behaviour);
            return;
        }
        new BehaviourMenu(engine, house, behaviour, this::reopen).open(player);
    }

    private void removeBehaviour(Player player, Behaviour behaviour) {
        List<String> removeLore = Strings.lines("blocktrigger.block-trigger-menu.remove-behaviour.lore");
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("blocktrigger.block-trigger-menu.remove-behaviour.name"))
                .lore(Style.LORE + removeLore.get(0), Style.LORE + removeLore.get(1))
                .build();
        new ConfirmMenu(Strings.text("blocktrigger.block-trigger-menu.remove-behaviour.confirm-title"), question,
                p -> {
                    trigger.behaviours.remove(behaviour);
                    save();
                    Sounds.success(p);
                    announce(p, Msg.WARN, "behaviour-removed", "trigger", MiniText.escape(behaviourName(behaviour)));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private ItemStack renderAdd() {
        Component name = MiniText.mm(Strings.text("blocktrigger.block-trigger-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("blocktrigger.block-trigger-menu.add.description"));
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.add.click-hint"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private void openTriggerPicker(Player player) {
        if (engine == null) {
            Sounds.fail(player);
            return;
        }
        List<TriggerType> options = new ArrayList<>();
        for (TriggerType type : engine.triggers()) {
            if (BLOCK_TRIGGERS.contains(type.id())) {
                options.add(type);
            }
        }
        new PickerMenu<>(Strings.text("blocktrigger.block-trigger-menu.picker.title"), options, 0,
                TriggerType::displayName, TriggerType::icon,
                Strings.text("blocktrigger.block-trigger-menu.picker.click-hint"),
                Strings.text("blocktrigger.block-trigger-menu.picker.back"),
                (p, type) -> {
                    Behaviour behaviour = new Behaviour();
                    behaviour.trigger = new TriggerInstance(type.id(), new JsonObject());
                    trigger.behaviours.add(behaviour);
                    save();
                    Sounds.success(p);
                    announce(p, Msg.SUCCESS, "behaviour-added", "trigger", MiniText.escape(type.displayName()));
                    new BehaviourMenu(engine, house, behaviour, this::reopen).open(p);
                },
                this::reopen).open(player);
    }

    private ItemStack renderUnbreakable() {
        Component name = MiniText.mm(Strings.text("blocktrigger.block-trigger-menu.unbreakable.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("blocktrigger.block-trigger-menu.unbreakable.description"));
        lore.addEmpty();
        lore.add(trigger.unbreakable
                ? Strings.text("blocktrigger.block-trigger-menu.unbreakable.state.on")
                : Strings.text("blocktrigger.block-trigger-menu.unbreakable.state.off"));
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.unbreakable.click-hint"));
        return MenuStack.of(Material.BEDROCK, name, lore);
    }

    private void toggleUnbreakable(Player player) {
        trigger.unbreakable = !trigger.unbreakable;
        save();
        Sounds.click(player);
        announce(player, trigger.unbreakable ? Msg.SUCCESS : Msg.WARN,
                trigger.unbreakable ? "unbreakable-on" : "unbreakable-off");
        reopen(player);
    }

    private ItemStack renderRegen() {
        Component name = MiniText.mm(Strings.text("blocktrigger.block-trigger-menu.regen.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("blocktrigger.block-trigger-menu.regen.description"));
        lore.addEmpty();
        lore.add(trigger.regenSeconds > 0
                ? Strings.text("blocktrigger.block-trigger-menu.regen.delay.set", "seconds", trigger.regenSeconds)
                : Strings.text("blocktrigger.block-trigger-menu.regen.delay.off"));
        if (trigger.unbreakable) {
            lore.add(Strings.text("blocktrigger.block-trigger-menu.regen.unbreakable-note"));
        }
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.regen.click-hint"));
        return MenuStack.of(Material.CLOCK, name, lore);
    }

    private void cycleRegen(Player player) {
        int current = trigger.regenSeconds;
        int next = REGEN_STEPS[0];
        for (int i = 0; i < REGEN_STEPS.length; i++) {
            if (REGEN_STEPS[i] == current) {
                next = REGEN_STEPS[(i + 1) % REGEN_STEPS.length];
                break;
            }
        }
        trigger.regenSeconds = next;
        save();
        Sounds.click(player);
        if (next > 0) {
            announce(player, Msg.SUCCESS, "regen-set", "seconds", next);
        } else {
            announce(player, Msg.WARN, "regen-off");
        }
        reopen(player);
    }

    private ItemStack renderUnwire() {
        Component name = MiniText.mm(Style.DESTRUCTIVE + Strings.text("blocktrigger.block-trigger-menu.unwire.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("blocktrigger.block-trigger-menu.unwire.description"));
        lore.addEmpty();
        lore.add(Strings.text("blocktrigger.block-trigger-menu.unwire.click-hint"));
        return MenuStack.of(Material.TNT, name, lore);
    }

    private void confirmUnwire(Player player) {
        List<String> unwireLore = Strings.lines("blocktrigger.block-trigger-menu.unwire.lore");
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("blocktrigger.block-trigger-menu.unwire.name"))
                .lore(Style.LORE + unwireLore.get(0), Style.LORE + unwireLore.get(1))
                .build();
        new ConfirmMenu(Strings.text("blocktrigger.block-trigger-menu.unwire.confirm-title"), question,
                p -> {
                    SandboxServices.blockTriggers().delete(house, pos);
                    AuditLog.record(house, p, AuditAction.TRIGGER_DELETED,
                            pos.blockX() + ", " + pos.blockY() + ", " + pos.blockZ(),
                            Strings.text("blocktrigger.block-trigger-menu.unwire.audit-detail"), pos);
                    save();
                    Sounds.success(p);
                    announce(p, Msg.WARN, "unwired");
                    p.closeInventory();
                },
                this::reopen).open(player);
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("blocktrigger.block-trigger-menu.close.name")), new Lore());
    }

    private String behaviourName(Behaviour behaviour) {
        TriggerType type = (engine != null && behaviour.trigger != null)
                ? engine.trigger(behaviour.trigger.typeId) : null;
        if (type != null) {
            return type.displayName();
        }
        return behaviour.trigger != null ? behaviour.trigger.typeId
                : Strings.text("blocktrigger.block-trigger-menu.behaviour.trigger-fallback");
    }

    /** The chat record of a saved change; key is a leaf under blocktrigger.block-trigger-menu.feedback. */
    private static void announce(Player player, TextColor color, String key, Object... fills) {
        Msg.changed(player, color, "blocktrigger.block-trigger-menu.feedback.subject",
                "blocktrigger.block-trigger-menu.feedback." + key, fills);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
