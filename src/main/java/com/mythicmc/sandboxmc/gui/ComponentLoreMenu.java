package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.ChestSizes;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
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

import java.util.function.Consumer;

public final class ComponentLoreMenu extends ChestMenu {

    static final int MAX_LORE = 21;
    private static final int PER_ROW = 7;

    private final GuiComponent component;
    private final Runnable onSave;
    private final Consumer<Player> back;

    public ComponentLoreMenu(GuiComponent component, Runnable onSave, Consumer<Player> back) {
        super(Strings.text("gui.component-lore-menu.title"), ChestSizes.ofRows(rowsFor(component)));
        this.component = component;
        this.onSave = onSave;
        this.back = back;
    }

    private static int rowsFor(GuiComponent component) {
        int count = component.lore().size();
        int tiles = count + (count < MAX_LORE ? 1 : 0);
        int contentRows = Math.max(1, (int) Math.ceil(tiles / (double) PER_ROW));
        return Math.min(6, contentRows + 3);
    }

    // Rebuilt fresh, not reloaded, so the inventory height tracks the line count.
    private void reopen(Player player) {
        new ComponentLoreMenu(component, onSave, back).display(player);
    }

    @Override
    protected void registerButtons() {
        int count = component.lore().size();
        boolean canAdd = count < MAX_LORE;
        int tiles = count + (canAdd ? 1 : 0);

        int placed = 0;
        for (int row = 1; placed < tiles; row++) {
            int runCount = Math.min(PER_ROW, tiles - placed);
            int start = (9 - runCount) / 2;
            for (int i = 0; i < runCount; i++) {
                int index = placed + i;
                int slot = row * 9 + start + i;
                if (index < count) {
                    int lineIndex = index;
                    reg(slot, new TileButton(lineTile(lineIndex),
                            p -> editLine(p, lineIndex),
                            p -> removeLine(p, lineIndex)));
                } else {
                    reg(slot, new TileButton(addTile(), this::addLine));
                }
            }
            placed += runCount;
        }

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> {
            back.accept(player);
        }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack lineTile(int index) {
        String raw = component.lore().get(index);
        Component name = raw.isBlank() ? MiniText.mm(Strings.text("gui.component-lore-menu.line.blank")) : Text.color(raw);
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-lore-menu.line.number", "n", index + 1));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-lore-menu.line.cta-edit"));
        lore.add(Strings.text("gui.component-lore-menu.line.cta-remove"));
        return MenuStack.of(Material.PAPER).name(name).lore(lore).build();
    }

    private ItemStack addTile() {
        Component name = MiniText.mm(Strings.text("gui.component-lore-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.component-lore-menu.add.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-lore-menu.add.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-lore-menu.back.hint"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.component-lore-menu.back.name")), lore);
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("gui.component-lore-menu.close.name")), new Lore());
    }

    private void editLine(Player player, int index) {
        ChatInput.open(player, Strings.text("gui.component-lore-menu.edit.prompt"), component.lore().get(index), text -> {
            if (text != null) {
                component.lore().set(index, text);
                onSave.run();
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "gui.component-lore-menu.feedback.subject",
                        "gui.component-lore-menu.feedback.edited", "id", MiniText.escape(component.id),
                        "line", index + 1);
            }
            reopen(player);
        });
    }

    private void removeLine(Player player, int index) {
        component.lore().remove(index);
        onSave.run();
        Sounds.success(player);
        Msg.changed(player, Msg.WARN, "gui.component-lore-menu.feedback.subject",
                "gui.component-lore-menu.feedback.removed", "id", MiniText.escape(component.id), "line", index + 1);
        reopen(player);
    }

    private void addLine(Player player) {
        ChatInput.open(player, Strings.text("gui.component-lore-menu.add.prompt"), text -> {
            if (text == null) {
                reopen(player);
                return;
            }
            if (component.lore().size() < MAX_LORE) {
                component.lore().add(text);
                onSave.run();
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "gui.component-lore-menu.feedback.subject",
                        "gui.component-lore-menu.feedback.added", "id", MiniText.escape(component.id),
                        "line", component.lore().size());
            } else {
                Sounds.fail(player);
            }
            reopen(player);
        });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
