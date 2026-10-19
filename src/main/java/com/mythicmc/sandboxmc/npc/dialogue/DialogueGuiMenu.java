package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI fallback presenter for a node: NPC line on row 2, up to seven centred replies on row 3, through the same {@link
 * DialogueServiceImpl#choose} path as chat.
 */
final class DialogueGuiMenu extends ChestMenu {

    private static final int LINE_SLOT = 13;
    private static final int OPTION_ROW = 18;

    private final DialogueServiceImpl service;
    private final DialogueSession session;
    private final DialogueNode node;
    private final ActionContext ctx;

    DialogueGuiMenu(DialogueServiceImpl service, DialogueSession session, DialogueNode node, ActionContext ctx) {
        super(Strings.text("npc.dialogue.dialogue-gui-menu.title"), ChestSize.FOUR);
        this.service = service;
        this.session = session;
        this.node = node;
        this.ctx = ctx;
    }

    void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        Lore lore = new Lore();
        lore.addEmpty();
        String said = ctx.resolveShown(node.text);
        for (String part : (said == null ? "" : said).split("\n")) {
            lore.add(MiniText.mm("<white>" + part));
        }
        reg(LINE_SLOT, staticTile(MenuStack.of(Material.WRITABLE_BOOK,
                MiniText.mm(Strings.text("npc.dialogue.dialogue-gui-menu.they-say")), lore)));

        List<Integer> visible = new ArrayList<>();
        List<DialogueOption> options = node.options();
        for (int i = 0; i < options.size(); i++) {
            DialogueOption option = options.get(i);
            if (service.optionVisible(option, ctx)) {
                visible.add(i);
            }
        }

        int count = Math.min(7, visible.size());
        int start = OPTION_ROW + Math.max(0, (9 - count) / 2);
        for (int n = 0; n < count; n++) {
            int index = visible.get(n);
            DialogueOption option = options.get(index);
            boolean continues = option.gotoNode != null && !option.gotoNode.isBlank();
            String label = ctx.resolveShown(option.label);
            Component name = MiniText.mm("<white>" + (label == null ? "" : label));

            Lore optionLore = new Lore();
            optionLore.addEmpty();
            optionLore.add(Strings.text(continues
                    ? "npc.dialogue.dialogue-gui-menu.option.continues" : "npc.dialogue.dialogue-gui-menu.option.ends"));
            optionLore.addEmpty();
            optionLore.add(Strings.text("npc.dialogue.dialogue-gui-menu.option.click"));

            ItemStack item = MenuStack.of(Material.PAPER, name, optionLore);
            reg(start + n, new TileButton(item, p -> service.choose(p, session.token, node.id, index)));
        }

        if (count == 0) {
            Lore empty = new Lore();
            empty.add(Strings.text("npc.dialogue.dialogue-gui-menu.no-replies.lore"));
            reg(OPTION_ROW + 4, staticTile(MenuStack.of(Material.BARRIER,
                    MiniText.mm(Strings.text("npc.dialogue.dialogue-gui-menu.no-replies.title")), empty)));
        }

        reg(size.bottomCenter(), new CloseButton());
    }

    private static ChestButton staticTile(ItemStack item) {
        return new com.mythicmc.sandboxmc.core.gui.builtin.StaticButton(item);
    }

    private final class CloseButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            service.end(player);
            player.closeInventory();
        }

        @Override
        public ItemStack renderButton(Player player) {
            return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("npc.dialogue.dialogue-gui-menu.close.title")),
                    new Lore().add(Strings.text("npc.dialogue.dialogue-gui-menu.close.lore")));
        }
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("an owner-authored dialogue shown TO a guest, the NPC is the caller");
    }
}
