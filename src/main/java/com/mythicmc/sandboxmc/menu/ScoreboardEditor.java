package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.house.BoardFunction;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.scoreboard.BoardScript;
import com.mythicmc.sandboxmc.scoreboard.ScoreboardConfig;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Only opens on a board {@code BoardScript.read} can draw; once the owner puts real logic in the function it points
 * them at /functions instead of flattening their work.
 */
public final class ScoreboardEditor extends ChestMenu {

    private static HouseManager houses;

    private record Line(int index, String text) {
    }

    private final House house;
    private final MenuList<Line> list = new MenuList<>(this, ChestLayouts.INSIDE,
            line -> TileButton.live(() -> lineTile(line), (p, c) -> {
                if (c.isRightClick()) {
                    confirmRemove(p, line);
                } else {
                    promptEdit(p, line);
                }
            }));

    private ScoreboardEditor(House house) {
        super(Strings.text("menu.scoreboard-editor-menu.title"));
        this.house = house;
    }

    public static void init(HouseManager houses) {
        ScoreboardEditor.houses = houses;
    }

    public static void open(Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.not-in-house"));
        } else if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.not-owner"));
        } else if (body(house) == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.scripted", "function", BoardFunction.FUNCTION));
        } else {
            new ScoreboardEditor(house).display(player);
        }
    }

    /**
     * Seeds the function first, so an owner opening the editor before anyone walked in still gets their existing board.
     */
    private static BoardScript.Simple body(House house) {
        FunctionStore functions = SandboxServices.functionStore();
        functions.seedDefault(house, BoardFunction.FUNCTION, () -> BoardFunction.defaultBody(house));
        List<ActionInstance> body = functions.get(house, BoardFunction.FUNCTION);
        return BoardScript.read(body == null ? List.of() : body);
    }

    private BoardScript.Simple board() {
        BoardScript.Simple simple = body(house);
        return simple == null ? new BoardScript.Simple("", List.of()) : simple;
    }

    @Override
    protected void registerButtons() {
        List<String> lines = board().lines();
        list.distribute(IntStream.range(0, lines.size()).mapToObj(i -> new Line(i, lines.get(i))).toList(), this::reg);

        // Close keeps the centre and back its left, as everywhere; add sits one further out.
        if (lines.size() < ScoreboardConfig.MAX_LINES) {
            reg(size.bottomCenter() - 2, TileButton.any(MenuBar.tile(Material.LIME_DYE,
                    Strings.text("menu.scoreboard-editor-menu.add.title"),
                    MenuBar.wrapped(Strings.text("menu.scoreboard-editor-menu.add.lore"), "",
                            Strings.text("menu.scoreboard-editor-menu.add.click"))), this::promptAdd));
        }
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.scoreboard-editor-menu.back")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, TileButton.any(this::titleTile, this::promptTitle));
    }

    private ItemStack lineTile(Line line) {
        Component name = line.text().isEmpty()
                ? MiniText.mm(Strings.text("menu.scoreboard-editor-menu.line.empty")) : Text.color(line.text());
        return MenuStack.of(Material.PAPER, name, MenuBar.lines(
                Strings.text("menu.scoreboard-editor-menu.line.index", "index", line.index() + 1), "",
                Strings.text("menu.scoreboard-editor-menu.line.click-edit"),
                Strings.text("menu.scoreboard-editor-menu.line.click-remove")));
    }

    private ItemStack titleTile() {
        Lore lore = new Lore()
                .add(MiniText.mm(Strings.text("menu.scoreboard-editor-menu.edit-title.current-prefix"))
                        .append(Text.color(board().title())))
                .addEmpty()
                .add(Strings.text("menu.scoreboard-editor-menu.edit-title.click"));
        return MenuBar.tile(Material.NAME_TAG, Strings.text("menu.scoreboard-editor-menu.edit-title.title"), lore);
    }

    private void promptEdit(Player player, Line line) {
        ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.edit-line"), line.text(), text -> {
            List<String> lines = new ArrayList<>(board().lines());
            if (text != null && line.index() < lines.size()) {
                lines.set(line.index(), text);
                // Logged here, not in save: that also runs on a cancelled input.
                AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED, "Line " + (line.index() + 1), text);
                save(player, board().title(), lines, Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.line-edited",
                        "n", line.index() + 1, "text", MiniText.escape(text));
            }
            reopen(player);
        });
    }

    private void confirmRemove(Player player, Line line) {
        ItemStack question = new ItemBuilder(Material.PAPER)
                .name(Style.DESTRUCTIVE + Strings.text("menu.scoreboard-editor-menu.remove.title"))
                .lore(line.text().isEmpty() ? Strings.text("menu.scoreboard-editor-menu.remove.lore-empty") : line.text(),
                        "",
                        Style.LORE + Strings.text("menu.scoreboard-editor-menu.remove.lore-warning"))
                .build();
        new ConfirmMenu(Strings.text("menu.scoreboard-editor-menu.remove.confirm-title"), question, confirmer -> {
            List<String> lines = new ArrayList<>(board().lines());
            if (line.index() < lines.size()) {
                lines.remove(line.index());
                AuditLog.record(house, confirmer, AuditAction.SCOREBOARD_EDITED,
                        "Line " + (line.index() + 1), "Removed: " + line.text());
                save(confirmer, board().title(), lines, Msg.WARN, "menu.scoreboard-editor-menu.feedback.line-removed",
                        "n", line.index() + 1);
            }
            reopen(confirmer);
        }, this::reopen).open(player);
    }

    private void promptAdd(Player player) {
        ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.add-line"), text -> {
            List<String> lines = new ArrayList<>(board().lines());
            if (text != null && lines.size() < ScoreboardConfig.MAX_LINES) {
                lines.add(text);
                AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED, "Line " + lines.size(), "Added: " + text);
                save(player, board().title(), lines, Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.line-added",
                        "n", lines.size(), "text", MiniText.escape(text));
            }
            reopen(player);
        });
    }

    private void promptTitle(Player player) {
        ChatInput.open(player, Strings.text("menu.scoreboard-editor-menu.prompt.title"), board().title(), text -> {
            if (text != null) {
                AuditLog.record(house, player, AuditAction.SCOREBOARD_EDITED, "Title",
                        text + " (was: " + board().title() + ")");
                save(player, text, board().lines(), Msg.SUCCESS, "menu.scoreboard-editor-menu.feedback.title",
                        "text", MiniText.escape(text));
            }
            reopen(player);
        });
    }

    /** Writes the board and says so in chat. */
    private void save(Player player, String title, List<String> lines, TextColor color, String detailKey,
                      Object... fills) {
        FunctionStore functions = SandboxServices.functionStore();
        List<ActionInstance> body = functions.create(house, BoardFunction.FUNCTION);
        if (body == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor-menu.save-failed"));
            return;
        }
        // Edit the stored list in place: the store hands out the live body, so the editor and /functions see the same
        // function.
        body.clear();
        body.addAll(BoardScript.body(title, lines));
        functions.save(house);
        BoardFunction.reapply(house);
        Msg.changed(player, color, "menu.scoreboard-editor-menu.feedback.subject", detailKey, fills);
    }

    private void reopen(Player player) {
        new ScoreboardEditor(house).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
