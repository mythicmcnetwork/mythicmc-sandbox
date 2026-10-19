package com.mythicmc.sandboxmc.engine.behaviour;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.input.AnvilInput;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Each button gathers one value, appends a QuickBehaviours result to npc.behaviours().behaviours, then
 * opens the behaviour list.
 */
public final class QuickLinksMenu extends ChestMenu {

    private final Npc npc;

    public QuickLinksMenu(Npc npc) {
        super(Strings.text("engine.behaviour.quick-links-menu.name"), ChestSize.FOUR);
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(11, new MenuButton(this::renderTalk, (p, c) -> addDialogue(p)));
        reg(13, new MenuButton(this::renderReward, (p, c) -> addStat(p)));
        reg(15, new MenuButton(this::renderGreet, (p, c) -> addMessage(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            new BehaviourListMenu(npc, 0).open(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderTalk() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.behaviour.quick-links-menu.render-talk.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.quick-links-menu.render-talk.click"));
        return MenuStack.of(Material.OAK_HANGING_SIGN, MiniText.mm(Strings.text(
                "engine.behaviour.quick-links-menu.render-talk.name")), lore);
    }

    private ItemStack renderReward() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.behaviour.quick-links-menu.render-reward.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.quick-links-menu.render-reward.click"));
        return MenuStack.of(Material.REDSTONE_TORCH, MiniText.mm(Strings.text(
                "engine.behaviour.quick-links-menu.render-reward.name")), lore);
    }

    private ItemStack renderGreet() {
        Lore lore = new Lore();
        for (String line : Strings.lines("engine.behaviour.quick-links-menu.render-greet.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("engine.behaviour.quick-links-menu.render-greet.click"));
        return MenuStack.of(Material.PAPER, MiniText.mm(Strings.text(
                "engine.behaviour.quick-links-menu.render-greet.name")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.behaviour.quick-links-menu.render-back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                "engine.behaviour.quick-links-menu.render-close.name")), new Lore());
    }

    private void addDialogue(Player player) {
        House house = BehaviourRuntime.houseOf(npc);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        List<String> ids = new ArrayList<>(SandboxServices.dialogueStore().dialogues(house).keySet());
        if (ids.isEmpty()) {
            Msg.cant(player, Strings.text("engine.behaviour.quick-links-menu.msg.no-dialogues"));
            Sounds.fail(player);
            return;
        }
        new PickerMenu<>(Strings.text("engine.behaviour.quick-links-menu.picker.title"), ids, 0,
                id -> id, id -> Material.WRITABLE_BOOK,
                Strings.text("engine.behaviour.quick-links-menu.picker.action"),
                Strings.text("engine.behaviour.quick-links-menu.picker.back"),
                (p, id) -> {
                    npc.behaviours().behaviours.add(QuickBehaviours.openDialogueOnInteract(id));
                    Sounds.success(p);
                    announce(p, "dialogue", "id", MiniText.escape(id));
                    new BehaviourListMenu(npc, 0).open(p);
                },
                p -> new QuickLinksMenu(npc).open(p)).open(player);
    }

    private void addStat(Player player) {
        AnvilInput.open(player, Strings.text("engine.behaviour.quick-links-menu.anvil.stat-key"), key -> {
            String k = key == null ? "" : key.trim();
            if (k.isEmpty()) {
                Sounds.fail(player);
                new QuickLinksMenu(npc).open(player);
                return;
            }
            npc.behaviours().behaviours.add(QuickBehaviours.giveStatOnInteract(k, 1.0));
            Sounds.success(player);
            announce(player, "stat", "key", MiniText.escape(k));
            new BehaviourListMenu(npc, 0).open(player);
        });
    }

    private void addMessage(Player player) {
        ChatInput.open(player, Strings.text("engine.behaviour.quick-links-menu.chat.prompt"), text -> {
            if (text == null || text.isBlank()) {
                new QuickLinksMenu(npc).open(player);
                return;
            }
            npc.behaviours().behaviours.add(QuickBehaviours.messageOnInteract(text));
            Sounds.success(player);
            announce(player, "message");
            new BehaviourListMenu(npc, 0).open(player);
        });
    }

    /** The chat record of a quick link; key is a leaf under engine.behaviour.quick-links-menu.feedback. */
    private static void announce(Player player, String key, Object... fills) {
        Msg.changed(player, Msg.SUCCESS, "engine.behaviour.quick-links-menu.feedback.subject",
                "engine.behaviour.quick-links-menu.feedback." + key, fills);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
