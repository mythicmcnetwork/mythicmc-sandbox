package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Root editor screen for a house's dialogues. Opened by {@code /dialogues} or {@link #openFor(Player)} from the
 * sandbox-menu hub.
 */
public final class DialoguesMenu extends ChestMenu {
    public static final String ICON = "💬";

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;
    private final House house;

    private final MenuList<Dialogue> menuList;

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("npc.dialogue.dialogues-menu.not-owner"));
            return;
        }
        new DialoguesMenu(SandboxServices.engine(), SandboxServices.houses(),
                SandboxServices.dialogueStore(), house, 0).display(player);
    }

    public DialoguesMenu(Engine engine, HouseManager houses, DialogueStore store, House house, int page) {
        super(Strings.text("npc.dialogue.dialogues-menu.title"));
        this.engine = engine;
        this.houses = houses;
        this.store = store;
        this.house = house;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        List<Dialogue> dialogues = new ArrayList<>(store.dialogues(house).values());
        menuList.distribute(dialogues, this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(48, new BackToHubButton());
        reg(49, new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ChestButton row(Dialogue dialogue) {
        int nodes = dialogue.nodes().size();
        Component name = MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.row.name", "id", dialogue.id));

        Lore lore = new Lore();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.nodes", "count", nodes));
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.start",
                "start", dialogue.startNode == null ? "-" : dialogue.startNode));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.edit-cta"));
        lore.add(Strings.text("npc.dialogue.dialogues-menu.row.delete-cta"));

        ItemStack item = MenuStack.of(Material.WRITABLE_BOOK, name, lore);
        return new TileButton(item, p -> edit(p, dialogue), p -> confirmDelete(p, dialogue));
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("npc.dialogue.dialogues-menu.create.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private void edit(Player player, Dialogue dialogue) {
        new DialogueEditMenu(engine, houses, store, house, dialogue, 0).display(player);
    }

    private void confirmDelete(Player player, Dialogue dialogue) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Strings.text("npc.dialogue.dialogues-menu.confirm-delete.name", "id", dialogue.id))
                .lore(Strings.lines("npc.dialogue.dialogues-menu.confirm-delete.lore"))
                .build();
        new ConfirmMenu(Strings.text("npc.dialogue.dialogues-menu.confirm-delete.title"), question,
                p -> {
                    store.delete(house, dialogue.id);
                    AuditLog.record(house, p, AuditAction.DIALOGUE_DELETED, dialogue.id, null);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.WARN, "npc.dialogue.dialogues-menu.feedback.subject",
                            "npc.dialogue.dialogues-menu.feedback.deleted", "id", MiniText.escape(dialogue.id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void create(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("npc.dialogue.dialogues-menu.create.sign-prompt")), inputs -> {
            String id = sanitize(inputs[0]);
            if (id.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.dialogues(house).containsKey(id)) {
                Msg.cant(player, Strings.text("npc.dialogue.dialogues-menu.create.duplicate", "id", id));
                Sounds.fail(player);
                reopen(player);
                return;
            }
            store.create(house, id);
            AuditLog.record(house, player, AuditAction.DIALOGUE_SAVED, id,
                    Strings.text("npc.dialogue.dialogues-menu.create.audit-detail"));
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "npc.dialogue.dialogues-menu.feedback.subject",
                    "npc.dialogue.dialogues-menu.feedback.created", "id", MiniText.escape(id));
            reopen(player);
        });
    }

    /** Ids are lowercase, spaces become underscores, word characters only. */
    static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replaceAll("[^a-z0-9_\\-]", "");
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.button.name", "icon", ICON));
        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("npc.dialogue.dialogues-menu.button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogues-menu.button.cta"));
        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }

    /** Back to the house-settings hub, a native menu, so this cannot be a framework GoBackButton. */
    private static final class BackToHubButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            new com.mythicmc.sandboxmc.menu.HouseManageMenu().open(player);
        }

        @Override
        public ItemStack renderButton(Player player) {
            Lore lore = new Lore();
            lore.add(Strings.text("npc.dialogue.dialogues-menu.back.lore"));
            return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("npc.dialogue.dialogues-menu.back.name")), lore);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
