package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.ActionListEditor;
import com.mythicmc.sandboxmc.engine.editor.ConditionListEditor;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Configures one {@link DialogueOption}: label, goto node, show conditions and actions. Every change persists the
 * house.
 */
public final class OptionEditMenu extends ChestMenu {

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;
    private final House house;
    private final Dialogue dialogue;
    private final DialogueNode node;
    private final DialogueOption option;

    public OptionEditMenu(Engine engine, HouseManager houses, DialogueStore store, House house,
                          Dialogue dialogue, DialogueNode node, DialogueOption option, int unused) {
        super(Strings.text("npc.dialogue.option-edit-menu.title"), ChestSize.FOUR);
        this.engine = engine;
        this.houses = houses;
        this.store = store;
        this.house = house;
        this.dialogue = dialogue;
        this.node = node;
        this.option = option;
        setTitleFunction(p -> MiniText.mm(Strings.text("npc.dialogue.option-edit-menu.title")));
    }

    @Override
    protected void registerButtons() {
        boolean continues = option.gotoNode != null && !option.gotoNode.isBlank();

        Lore labelLore = new Lore();
        labelLore.add(Strings.text("npc.dialogue.option-edit-menu.label.current", "label",
                option.label == null || option.label.isBlank()
                        ? Strings.text("npc.dialogue.option-edit-menu.label.none") : option.label));
        labelLore.addEmpty();
        labelLore.add(Strings.text("npc.dialogue.option-edit-menu.label.cta"));
        reg(10, new TileButton(MenuStack.of(Material.NAME_TAG,
                MiniText.mm(Strings.text("npc.dialogue.option-edit-menu.label.name")), labelLore), this::editLabel));

        Lore gotoLore = new Lore();
        gotoLore.add(Strings.text("npc.dialogue.option-edit-menu.goto.current", "target",
                continues ? option.gotoNode : Strings.text("npc.dialogue.option-edit-menu.goto.ends")));
        gotoLore.addEmpty();
        gotoLore.add(Strings.text("npc.dialogue.option-edit-menu.goto.choose-cta"));
        gotoLore.add(Strings.text("npc.dialogue.option-edit-menu.goto.clear-cta"));
        reg(12, new TileButton(MenuStack.of(Material.OAK_DOOR,
                MiniText.mm(Strings.text("npc.dialogue.option-edit-menu.goto.name")), gotoLore), this::pickGoto, this::clearGoto));

        Lore condLore = new Lore();
        condLore.add(Strings.text("npc.dialogue.option-edit-menu.conditions.desc"));
        condLore.add(Strings.text("npc.dialogue.option-edit-menu.conditions.set", "count", option.showConditions().size(),
                "mode", option.showMatch() == com.mythicmc.sandboxmc.engine.MatchMode.ALL
                        ? Strings.text("npc.dialogue.option-edit-menu.mode-all")
                        : Strings.text("npc.dialogue.option-edit-menu.mode-any")));
        condLore.addEmpty();
        condLore.add(Strings.text("npc.dialogue.option-edit-menu.conditions.cta"));
        reg(14, new TileButton(MenuStack.of(Material.COMPARATOR,
                MiniText.mm(Strings.text("npc.dialogue.option-edit-menu.conditions.name")), condLore), this::editConditions));

        Lore actionLore = new Lore();
        actionLore.add(Strings.text("npc.dialogue.option-edit-menu.actions.desc"));
        actionLore.add(Strings.text("npc.dialogue.option-edit-menu.actions.set", "count", option.actions().size()));
        actionLore.addEmpty();
        actionLore.add(Strings.text("npc.dialogue.option-edit-menu.actions.cta"));
        reg(16, new TileButton(MenuStack.of(Material.REDSTONE,
                MiniText.mm(Strings.text("npc.dialogue.option-edit-menu.actions.name")), actionLore), this::editActions));

        reg().goBack(new NodeEditMenu(engine, houses, store, house, dialogue, node, 0));
        reg().close(null);
    }

    private void editLabel(Player player) {
        ChatInput.open(player, Strings.text("npc.dialogue.option-edit-menu.edit-label.prompt"),
                option.label == null ? "" : option.label, raw -> {
            if (raw != null) {           // null = the player typed 'cancel' - leave the label unchanged
                option.label = raw;
                store.save(house);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "npc.dialogue.option-edit-menu.feedback.subject",
                        "npc.dialogue.option-edit-menu.feedback.label-set", "label", MiniText.escape(replyLabel()));
            }
            reopen(player);
        });
    }

    private void pickGoto(Player player) {
        new PickerMenu<>(Strings.text("npc.dialogue.option-edit-menu.pick-goto.title"),
                new ArrayList<>(dialogue.nodes().keySet()), 0,
                id -> id, id -> Material.fromKey("minecraft:paper"),
                Strings.text("npc.dialogue.option-edit-menu.pick-goto.action"),
                Strings.text("npc.dialogue.option-edit-menu.pick-goto.back"),
                (p, id) -> {
                    option.gotoNode = id;
                    store.save(house);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.SUCCESS, "npc.dialogue.option-edit-menu.feedback.subject",
                            "npc.dialogue.option-edit-menu.feedback.goto-set",
                            "label", MiniText.escape(replyLabel()), "target", MiniText.escape(id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void clearGoto(Player player) {
        option.gotoNode = null;
        store.save(house);
        Sounds.confirm(player);
        Msg.changed(player, Msg.WARN, "npc.dialogue.option-edit-menu.feedback.subject",
                "npc.dialogue.option-edit-menu.feedback.goto-cleared", "label", MiniText.escape(replyLabel()));
        reopen(player);
    }

    private void editConditions(Player player) {
        new ConditionListEditor(engine, house, Strings.text("npc.dialogue.option-edit-menu.edit-conditions.title"), option.showConditions(),
                option::showMatch, m -> option.showMatch = m, 0, saveAndReopen()).open(player);
    }

    private void editActions(Player player) {
        new ActionListEditor(engine, house, Strings.text("npc.dialogue.option-edit-menu.edit-actions.title"),
                option.actions(), 0, saveAndReopen()).open(player);
    }

    private String replyLabel() {
        return option.label == null || option.label.isBlank()
                ? Strings.text("npc.dialogue.option-edit-menu.label.none") : option.label;
    }

    private Consumer<Player> saveAndReopen() {
        return p -> {
            store.save(house);
            reopen(p);
        };
    }

    private void reopen(Player player) {
        new OptionEditMenu(engine, houses, store, house, dialogue, node, option, 0).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
