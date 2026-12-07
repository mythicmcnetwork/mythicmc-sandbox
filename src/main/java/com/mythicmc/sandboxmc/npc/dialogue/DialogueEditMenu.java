package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Lists one dialogue's nodes: add, left-click edit, right-click delete. Deleting the start node moves it to the first
 * remaining node.
 */
public final class DialogueEditMenu extends ChestMenu {

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;
    private final House house;
    private final Dialogue dialogue;

    private final MenuList<DialogueNode> menuList;

    public DialogueEditMenu(Engine engine, HouseManager houses, DialogueStore store, House house,
                            Dialogue dialogue, int page) {
        super(Strings.text("npc.dialogue.dialogue-edit-menu.title", "id", dialogue.id));
        this.engine = engine;
        this.houses = houses;
        this.store = store;
        this.house = house;
        this.dialogue = dialogue;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(
                Strings.text("npc.dialogue.dialogue-edit-menu.title", "id", dialogue.id))));
    }

    @Override
    protected void registerButtons() {
        List<DialogueNode> nodes = new ArrayList<>(dialogue.nodes().values());
        menuList.distribute(nodes, this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(49, new GoBackButton(new DialoguesMenu(engine, houses, store, house)));
    }

    private ChestButton row(DialogueNode node) {
        boolean start = node.id.equals(dialogue.startNode);
        String preview = node.text == null ? "" : node.text;
        if (preview.length() > 40) {
            preview = preview.substring(0, 40) + "...";
        }

        Component name = MiniText.mm((start ? "<#FCCA56>📖 " : "<white>📄 ") + "<title>" + node.id
                + (start ? Strings.text("npc.dialogue.dialogue-edit-menu.node.start-suffix") : ""));

        Lore lore = new Lore();
        lore.add(Strings.text("npc.dialogue.dialogue-edit-menu.node.text", "text",
                preview.isBlank() ? Strings.text("npc.dialogue.dialogue-edit-menu.node.text-empty") : preview));
        lore.add(Strings.text("npc.dialogue.dialogue-edit-menu.node.options", "count", node.options().size()));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogue-edit-menu.node.click-edit"));
        lore.add(Strings.text("npc.dialogue.dialogue-edit-menu.node.click-delete"));

        ItemStack item = MenuStack.of(start ? Material.LECTERN : Material.PAPER, name, lore);
        return new TileButton(item, p -> edit(p, node), p -> confirmDelete(p, node));
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("npc.dialogue.dialogue-edit-menu.create.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("npc.dialogue.dialogue-edit-menu.create.lore"));
        lore.addEmpty();
        lore.add(Strings.text("npc.dialogue.dialogue-edit-menu.create.click"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private void edit(Player player, DialogueNode node) {
        new NodeEditMenu(engine, houses, store, house, dialogue, node, 0).display(player);
    }

    private void confirmDelete(Player player, DialogueNode node) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name("&c" + Strings.text("npc.dialogue.dialogue-edit-menu.delete.title", "id", node.id))
                .lore(Strings.lines("npc.dialogue.dialogue-edit-menu.delete.lore")).build();
        new ConfirmMenu(Strings.text("npc.dialogue.dialogue-edit-menu.delete.confirm-title"), question,
                p -> {
                    dialogue.nodes().remove(node.id);
                    if (node.id.equals(dialogue.startNode)) {
                        dialogue.startNode = dialogue.nodes().isEmpty() ? null
                                : dialogue.nodes().keySet().iterator().next();
                    }
                    store.save(house);
                    Sounds.confirm(p);
                    Msg.changed(p, Msg.WARN, "npc.dialogue.dialogue-edit-menu.feedback.subject",
                            "npc.dialogue.dialogue-edit-menu.feedback.node-deleted",
                            "node", MiniText.escape(node.id), "id", MiniText.escape(dialogue.id));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void create(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("npc.dialogue.dialogue-edit-menu.new-node-id")), inputs -> {
            String id = com.mythicmc.sandboxmc.gui.HouseIdListMenu.sanitizeId(inputs[0]);
            if (id.isEmpty() || dialogue.nodes().containsKey(id)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            dialogue.addNode(id);
            store.save(house);
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "npc.dialogue.dialogue-edit-menu.feedback.subject",
                    "npc.dialogue.dialogue-edit-menu.feedback.node-added",
                    "node", MiniText.escape(id), "id", MiniText.escape(dialogue.id));
            reopen(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
