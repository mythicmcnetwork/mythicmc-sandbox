package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.house.BoardFunction;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.scoreboard.BoardScript;
import com.mythicmc.sandboxmc.scoreboard.ScoreboardConfig;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class ScoreboardEditorMenu extends ChestMenu {

    private record LineEntry(int index, String text) {
    }

    private final House house;
    private final MenuList<LineEntry> list;

    public ScoreboardEditorMenu(House house) {
        super(Strings.text("menu.scoreboard-editor-menu.title"));
        this.house = house;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                entry -> new StatTileButton(() -> renderLine(entry), (p, c) -> onLineClick(p, entry, c)));
    }

    public void open(Player player) {
        display(player);
    }

    private BoardScript.Simple board() {
        BoardScript.Simple simple = ScoreboardEditor.body(house);
        return simple == null ? new BoardScript.Simple("", List.of()) : simple;
    }

    @Override
    protected void registerButtons() {
        BoardScript.Simple board = board();
        List<String> lines = board.lines();
        List<LineEntry> entries = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            entries.add(new LineEntry(i, lines.get(i)));
        }
        list.distribute(entries, this::reg);

        // Close keeps the centre and back its left, as everywhere; add sits one further out.
        if (lines.size() < ScoreboardConfig.MAX_LINES) {
            reg(size.bottomCenter() - 2, new StatTileButton(this::renderAdd, (p, c) -> promptAddLine(p)));
        }

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            new HouseManageMenu().open(p);
        }));

        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));

        reg(size.bottomCenter() + 1, new StatTileButton(this::renderEditTitle, (p, c) -> promptTitle(p)));
    }

    private ItemStack renderLine(LineEntry entry) {
        Component name = entry.text().isEmpty()
                ? MiniText.mm(Strings.text("menu.scoreboard-editor-menu.line.empty")) : Text.color(entry.text());
        Lore lore = new Lore();
        lore.add(Strings.text("menu.scoreboard-editor-menu.line.index", "index", entry.index() + 1));
        lore.addEmpty();
        lore.add(Strings.text("menu.scoreboard-editor-menu.line.click-edit"));
        lore.add(Strings.text("menu.scoreboard-editor-menu.line.click-remove"));
        return MenuStack.of(Material.PAPER, name, lore);
    }

    private void onLineClick(Player player, LineEntry entry, ButtonClick click) {
        if (click.isRightClick()) {
            confirmRemove(player, entry);
        } else {
            ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.edit-line"), entry.text(), text -> {
                if (text != null) {
                    List<String> lines = new ArrayList<>(board().lines());
                    if (entry.index() < lines.size()) {
                        lines.set(entry.index(), text);
                        // Logged here, not in write: that also runs on a cancelled input.
                        AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED,
                                "Line " + (entry.index() + 1), text);
                        if (write(player, board().title(), lines)) {
                            announce(player, Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.line-edited",
                                    "n", entry.index() + 1, "text", MiniText.escape(text));
                        }
                    }
                }
                reopen(player);
            });
        }
    }

    private void confirmRemove(Player player, LineEntry entry) {
        ItemStack question = new ItemBuilder(Material.PAPER)
                .name(Style.DESTRUCTIVE + Strings.text("menu.scoreboard-editor-menu.remove.title"))
                .lore(entry.text().isEmpty() ? Strings.text("menu.scoreboard-editor-menu.remove.lore-empty") : entry.text(),
                        "",
                        Style.LORE + Strings.text("menu.scoreboard-editor-menu.remove.lore-warning"))
                .build();
        new ConfirmMenu(Strings.text("menu.scoreboard-editor-menu.remove.confirm-title"), question,
                confirmer -> {
                    List<String> lines = new ArrayList<>(board().lines());
                    if (entry.index() < lines.size()) {
                        lines.remove(entry.index());
                        AuditLog.record(house, confirmer, AuditAction.SCOREBOARD_EDITED,
                                "Line " + (entry.index() + 1), "Removed: " + entry.text());
                        if (write(confirmer, board().title(), lines)) {
                            announce(confirmer, Msg.WARN, "menu.scoreboard-editor-menu.feedback.line-removed",
                                    "n", entry.index() + 1);
                        }
                    }
                    reopen(confirmer);
                },
                this::reopen).open(player);
    }

    private ItemStack renderAdd() {
        Component name = MiniText.mm(Strings.text("menu.scoreboard-editor-menu.add.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.scoreboard-editor-menu.add.lore"));
        lore.addEmpty();
        lore.add(Strings.text("menu.scoreboard-editor-menu.add.click"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack renderEditTitle() {
        Component name = MiniText.mm(Strings.text("menu.scoreboard-editor-menu.edit-title.title"));
        Lore lore = new Lore();
        lore.add(Component.text().append(MiniText.mm(Strings.text("menu.scoreboard-editor-menu.edit-title.current-prefix")))
                .append(Text.color(board().title())).build());
        lore.addEmpty();
        lore.add(Strings.text("menu.scoreboard-editor-menu.edit-title.click"));
        return MenuStack.of(Material.NAME_TAG, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.scoreboard-editor-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void promptAddLine(Player player) {
        ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.add-line"), text -> {
            List<String> lines = new ArrayList<>(board().lines());
            if (text != null && lines.size() < ScoreboardConfig.MAX_LINES) {
                lines.add(text);
                AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED,
                        "Line " + lines.size(), "Added: " + text);
                if (write(player, board().title(), lines)) {
                    announce(player, Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.line-added",
                            "n", lines.size(), "text", MiniText.escape(text));
                }
            }
            reopen(player);
        });
    }

    private void promptTitle(Player player) {
        ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.title"), board().title(), text -> {
            if (text != null) {
                String was = board().title();
                AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED, "Title",
                        text + " (was: " + was + ")");
                if (write(player, text, board().lines())) {
                    announce(player, Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.title",
                            "text", MiniText.escape(text));
                }
            }
            reopen(player);
        });
    }

    private static void announce(Player player, net.kyori.adventure.text.format.TextColor color, String detailKey,
                                 Object... fills) {
        Msg.changed(player, color, "menu.scoreboard-editor-menu.feedback.subject", detailKey, fills);
    }

    /** True when the board was saved; the caller says so in chat. */
    private boolean write(Player player, String title, List<String> lines) {
        FunctionStore functions = SandboxServices.functionStore();
        if (functions == null) {
            return false;
        }
        List<ActionInstance> body = functions.create(house, BoardFunction.FUNCTION);
        if (body == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor-menu.save-failed"));
            return false;
        }
        // Edit the stored list in place: the store hands out the live body, so the editor and /functions see the same
        // function.
        body.clear();
        body.addAll(BoardScript.body(title, lines));
        functions.save(house);
        BoardFunction.reapply(house);
        return true;
    }

    private void reopen(Player player) {
        new ScoreboardEditorMenu(house).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
