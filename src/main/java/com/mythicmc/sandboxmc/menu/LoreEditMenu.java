package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Removal is a direct right-click, not a ConfirmMenu: this is live editing of the held item, not deleting a persistent
 * object.
 */
public final class LoreEditMenu extends ChestMenu {

    private final ItemDraft draft;
    private final Consumer<Player> back;

    public LoreEditMenu(ItemDraft draft, Consumer<Player> back) {
        super(Strings.text("menu.lore-edit-menu.title"));
        this.draft = draft;
        this.back = back;
        setTitleFunction(p -> MiniText.mm(Strings.text("menu.lore-edit-menu.title")));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        int count = draft.lore().size();
        boolean canAdd = count < ItemDraft.MAX_LORE;

        List<ChestButton> tiles = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int lineIndex = i;
            tiles.add(new TileButton(lineTile(lineIndex),
                    player -> editLine(player, lineIndex),
                    player -> removeLine(player, lineIndex)));
        }
        if (canAdd) {
            tiles.add(new TileButton(addTile(), this::addLine));
        }
        ChestLayouts.INSIDE.distribute(tiles, this::reg);

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
            back.accept(player);
        }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack lineTile(int index) {
        String raw = draft.lore().get(index);
        Component name = raw.isBlank() ? MiniText.mm(Strings.text("menu.lore-edit-menu.blank-line")) : Text.color(raw);

        Lore lore = new Lore();
        lore.add(Strings.text("menu.lore-edit-menu.line.label", "index", index + 1));
        lore.addEmpty();
        lore.add(Strings.text("menu.lore-edit-menu.line.edit"));
        lore.add(Strings.text("menu.lore-edit-menu.line.remove"));
        return MenuStack.of(Material.PAPER, name, lore);
    }

    private ItemStack addTile() {
        Component name = MiniText.mm(Strings.text("menu.lore-edit-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.lore-edit-menu.add.lore"));
        lore.addEmpty();
        lore.add(Strings.text("menu.lore-edit-menu.add.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.lore-edit-menu.back.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private ItemStack closeTile() {
        Component name = MiniText.mm(Strings.text("menu.lore-edit-menu.close.name"));
        return MenuStack.of(Material.BARRIER, name, new Lore());
    }

    private void editLine(Player player, int index) {
        ChatInput.open(player, Strings.text("menu.lore-edit-menu.edit-line.prompt"), draft.lore().get(index), text -> {
            if (text != null) {
                draft.setLore(index, text);
                draft.applyTo(player);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "menu.lore-edit-menu.feedback.subject",
                        "menu.lore-edit-menu.feedback.edited", "n", index + 1, "text", MiniText.escape(text));
            }
            reopen(player);
        });
    }

    private void removeLine(Player player, int index) {
        draft.removeLore(index);
        draft.applyTo(player);
        Sounds.confirm(player);
        Msg.changed(player, Msg.WARN, "menu.lore-edit-menu.feedback.subject",
                "menu.lore-edit-menu.feedback.removed", "n", index + 1);
        reopen(player);
    }

    private void addLine(Player player) {
        ChatInput.open(player, Strings.text("menu.lore-edit-menu.add-line.prompt"), text -> {
            if (text == null) {
                reopen(player);
                return;
            }
            if (draft.addLore(text)) {
                draft.applyTo(player);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "menu.lore-edit-menu.feedback.subject",
                        "menu.lore-edit-menu.feedback.added", "n", draft.lore().size(), "text", MiniText.escape(text));
            } else {
                Sounds.fail(player);
            }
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
