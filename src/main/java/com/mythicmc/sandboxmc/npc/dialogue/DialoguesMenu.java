package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.gui.HouseIdListMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Map;

/** Root editor screen for a house's dialogues, opened by {@code /dialogues} or from the sandbox-menu hub. */
public final class DialoguesMenu extends HouseIdListMenu<Dialogue> {
    public static final String ICON = "💬";

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("npc.dialogue.dialogues-menu.not-owner"));
            return;
        }
        new DialoguesMenu(SandboxServices.engine(), SandboxServices.houses(), SandboxServices.dialogueStore(), house)
                .display(player);
    }

    public DialoguesMenu(Engine engine, HouseManager houses, DialogueStore store, House house) {
        super("npc.dialogue.dialogues-menu", "npc.dialogue.dialogues-menu.create.sign-prompt",
                "npc.dialogue.dialogues-menu.create.duplicate", house, dialogue -> dialogue.id);
        this.engine = engine;
        this.houses = houses;
        this.store = store;
    }

    @Override
    protected Map<String, Dialogue> entries() {
        return store.dialogues(house);
    }

    @Override
    protected ItemStack tile(Dialogue dialogue) {
        Lore lore = new Lore();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.nodes", "count", dialogue.nodes().size()));
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.start",
                "start", dialogue.startNode == null ? "-" : dialogue.startNode));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.edit-cta"));
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.delete-cta"));
        return MenuStack.of(Material.WRITABLE_BOOK,
                MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.row.name", "id", dialogue.id)), lore);
    }

    @Override
    protected ItemStack createTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("npc.dialogue.dialogues-menu.create.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.create.name")), lore);
    }

    @Override
    protected String[] backKeys() {
        return new String[] {"npc.dialogue.dialogues-menu.back.name", "npc.dialogue.dialogues-menu.back.lore"};
    }

    @Override
    protected void edit(Player player, Dialogue dialogue) {
        new DialogueEditMenu(engine, houses, store, house, dialogue, 0).display(player);
    }

    @Override
    protected void delete(Player player, String id) {
        store.delete(house, id);
        AuditLog.record(house, player, AuditAction.DIALOGUE_DELETED, id, null);
        Sounds.confirm(player);
        Msg.changed(player, Msg.WARN, "npc.dialogue.dialogues-menu.feedback.subject",
                "npc.dialogue.dialogues-menu.feedback.deleted", "id", MiniText.escape(id));
    }

    @Override
    protected void create(Player player, String id) {
        store.create(house, id);
        AuditLog.record(house, player, AuditAction.DIALOGUE_SAVED, id,
                Strings.text("npc.dialogue.dialogues-menu.create.audit-detail"));
        Sounds.confirm(player);
        Msg.changed(player, Msg.SUCCESS, "npc.dialogue.dialogues-menu.feedback.subject",
                "npc.dialogue.dialogues-menu.feedback.created", "id", MiniText.escape(id));
        reopen(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("npc.dialogue.dialogues-menu.button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.button.cta"));
        return MenuStack.of(Material.WRITABLE_BOOK,
                MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.button.name", "icon", ICON)), lore);
    }
}
