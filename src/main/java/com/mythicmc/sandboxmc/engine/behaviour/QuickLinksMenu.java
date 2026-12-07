package com.mythicmc.sandboxmc.engine.behaviour;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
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
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Each button gathers one value, appends a QuickBehaviours result to npc.behaviours().behaviours, then
 * opens the behaviour list.
 */
public final class QuickLinksMenu extends ChestMenu {

    private static final String K = "engine.behaviour.quick-links-menu.";

    private final Npc npc;

    public QuickLinksMenu(Npc npc) {
        super(text("name"), ChestSize.FOUR);
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(11, new MenuButton(() -> MenuButton.tile(Material.OAK_HANGING_SIGN, K + "render-talk", "click"),
                (p, c) -> addDialogue(p)));
        reg(13, new MenuButton(() -> MenuButton.tile(Material.REDSTONE_TORCH, K + "render-reward", "click"),
                (p, c) -> addStat(p)));
        reg(15, new MenuButton(() -> MenuButton.tile(Material.PAPER, K + "render-greet", "click"),
                (p, c) -> addMessage(p)));

        reg(size.bottomCenter() - 1, new MenuButton(() -> MenuButton.plain(Material.ARROW, K + "render-back"),
                (p, c) -> new BehaviourListMenu(npc, 0).open(p)));
        reg(size.bottomCenter(), new MenuButton(() -> MenuButton.plain(Material.BARRIER, K + "render-close"),
                (p, c) -> p.closeInventory()));
    }

    private void addDialogue(Player player) {
        House house = BehaviourRuntime.houseOf(npc);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        List<String> ids = new ArrayList<>(SandboxServices.dialogueStore().dialogues(house).keySet());
        if (ids.isEmpty()) {
            Msg.cant(player, text("msg.no-dialogues"));
            Sounds.fail(player);
            return;
        }
        new PickerMenu<>(text("picker.title"), ids, 0,
                id -> id, id -> Material.WRITABLE_BOOK,
                text("picker.action"),
                text("picker.back"),
                (p, id) -> {
                    npc.behaviours().behaviours.add(QuickBehaviours.openDialogueOnInteract(id));
                    Sounds.success(p);
                    announce(p, "dialogue", "id", MiniText.escape(id));
                    new BehaviourListMenu(npc, 0).open(p);
                },
                p -> new QuickLinksMenu(npc).open(p)).open(player);
    }

    private void addStat(Player player) {
        AnvilInput.open(player, text("anvil.stat-key"), key -> {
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
        ChatInput.open(player, text("chat.prompt"), text -> {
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
        Msg.changed(player, Msg.SUCCESS, K + "feedback.subject",
                K + "feedback." + key, fills);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }

    private static String text(String key, Object... fills) {
        return Strings.text(K + key, fills);
    }
}
