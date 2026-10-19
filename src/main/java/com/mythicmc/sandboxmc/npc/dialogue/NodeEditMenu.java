package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/** Edits one {@link DialogueNode}: its text, start-node flag and reply list. */
public final class NodeEditMenu extends ChestMenu {

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;
    private final House house;
    private final Dialogue dialogue;
    private final DialogueNode node;

    private final MenuList<DialogueOption> menuList;

    public NodeEditMenu(Engine engine, HouseManager houses, DialogueStore store, House house,
                        Dialogue dialogue, DialogueNode node, int page) {
        super(Strings.text("npc.dialogue.node-edit-menu.title", "id", node.id));
        this.engine = engine;
        this.houses = houses;
        this.store = store;
        this.house = house;
        this.dialogue = dialogue;
        this.node = node;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(
                MiniText.mm(Strings.text("npc.dialogue.node-edit-menu.title", "id", node.id))));
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(node.options(), this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(48, new TileButton(textTile(), this::editText));
        reg(51, new TileButton(startTile(), this::setStart));
        reg(49, new GoBackButton(new DialogueEditMenu(engine, houses, store, house, dialogue, 0)));
    }

    private ChestButton row(DialogueOption option) {
        boolean continues = option.gotoNode != null && !option.gotoNode.isBlank();
        String label = option.label == null || option.label.isBlank()
                ? Strings.text("npc.dialogue.node-edit-menu.row.no-label") : option.label;

        Component name = MiniText.mm(Strings.text("npc.dialogue.node-edit-menu.row.name", "label", label));

        Lore lore = new Lore();
        lore.add(Strings.text("npc.dialogue.node-edit-menu.row.goes-to", "target",
                continues ? option.gotoNode : Strings.text("npc.dialogue.node-edit-menu.row.ends")));
        lore.add(Strings.text("npc.dialogue.node-edit-menu.row.conditions", "count", option.showConditions().size(),
                "mode", option.showMatch() == com.mythicmc.sandboxmc.engine.MatchMode.ALL
                        ? Strings.text("npc.dialogue.node-edit-menu.row.mode-all")
                        : Strings.text("npc.dialogue.node-edit-menu.row.mode-any")));
        lore.add(Strings.text("npc.dialogue.node-edit-menu.row.actions", "count", option.actions().size()));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.node-edit-menu.row.edit-cta"));
        lore.add(Strings.text("npc.dialogue.node-edit-menu.row.delete-cta"));

        ItemStack item = MenuStack.of(Material.OAK_SIGN, name, lore);
        return new TileButton(item, p -> edit(p, option), p -> confirmDelete(p, option));
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("npc.dialogue.node-edit-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("npc.dialogue.node-edit-menu.create.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.node-edit-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack textTile() {
        Component name = MiniText.mm(Strings.text("npc.dialogue.node-edit-menu.text-tile.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("npc.dialogue.node-edit-menu.text-tile.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.node-edit-menu.text-tile.cta"));
        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }

    private ItemStack startTile() {
        boolean isStart = node.id.equals(dialogue.startNode);
        Component name = MiniText.mm((isStart ? "<#FCCA56>" : "<yellow>")
                + Strings.text("npc.dialogue.node-edit-menu.start-tile.name"));
        Lore lore = new Lore();
        if (isStart) {
            lore.wrap(Strings.text("npc.dialogue.node-edit-menu.start-tile.active.lore"));
            lore.addEmpty();
            lore.add(Strings.text("npc.dialogue.node-edit-menu.start-tile.active.cta"));
        } else {
            lore.wrap(Strings.text("npc.dialogue.node-edit-menu.start-tile.inactive.lore"));
            lore.addEmpty();
            lore.add(Strings.text("npc.dialogue.node-edit-menu.start-tile.inactive.cta"));
        }
        ItemStack item = MenuStack.of(Material.NETHER_STAR, name, lore);
        return isStart ? new com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2(item).glowing().build() : item;
    }

    private void edit(Player player, DialogueOption option) {
        new OptionEditMenu(engine, houses, store, house, dialogue, node, option, 0).display(player);
    }

    private void create(Player player) {
        DialogueOption option = new DialogueOption(Strings.text("npc.dialogue.node-edit-menu.create.default-label"));
        node.options().add(option);
        store.save(house);
        Sounds.confirm(player);
        Msg.changed(player, Msg.SUCCESS, "npc.dialogue.node-edit-menu.feedback.subject",
                "npc.dialogue.node-edit-menu.feedback.reply-added", "node", MiniText.escape(node.id));
        new OptionEditMenu(engine, houses, store, house, dialogue, node, option, 0).display(player);
    }

    private void editText(Player player) {
        ChatInput.open(player, Strings.text("npc.dialogue.node-edit-menu.edit-text.prompt"), node.text, text -> {
            if (text != null) {
                node.text = text;
                store.save(house);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "npc.dialogue.node-edit-menu.feedback.subject",
                        "npc.dialogue.node-edit-menu.feedback.text-set",
                        "node", MiniText.escape(node.id), "text", MiniText.escape(shorten(text)));
            }
            reopen(player);
        });
    }

    private void setStart(Player player) {
        boolean isStart = node.id.equals(dialogue.startNode);
        if (!isStart) {
            dialogue.startNode = node.id;
            store.save(house);
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "npc.dialogue.node-edit-menu.feedback.subject",
                    "npc.dialogue.node-edit-menu.feedback.start-set",
                    "node", MiniText.escape(node.id), "id", MiniText.escape(dialogue.id));
        }
        reopen(player);
    }

    private void confirmDelete(Player player, DialogueOption option) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Strings.text("npc.dialogue.node-edit-menu.confirm-delete.name"))
                .lore(Strings.lines("npc.dialogue.node-edit-menu.confirm-delete.lore")).build();
        new ConfirmMenu(Strings.text("npc.dialogue.node-edit-menu.confirm-delete.title"), question,
                p -> {
                    node.options().remove(option);
                    store.save(house);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.WARN, "npc.dialogue.node-edit-menu.feedback.subject",
                            "npc.dialogue.node-edit-menu.feedback.reply-deleted",
                            "label", MiniText.escape(replyLabel(option)), "node", MiniText.escape(node.id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private static String replyLabel(DialogueOption option) {
        return option.label == null || option.label.isBlank()
                ? Strings.text("npc.dialogue.node-edit-menu.row.no-label") : option.label;
    }

    private static String shorten(String text) {
        return text.length() > 40 ? text.substring(0, 40) + "..." : text;
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
