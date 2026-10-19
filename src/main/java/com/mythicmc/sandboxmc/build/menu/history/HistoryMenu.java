package com.mythicmc.sandboxmc.build.menu.history;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.history.HistoryCommand;
import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.history.History;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.menu.history.actions.RedoButton;
import com.mythicmc.sandboxmc.build.menu.history.actions.UndoButton;
import com.mythicmc.sandboxmc.build.menu.history.records.FutureRecordButton;
import com.mythicmc.sandboxmc.build.menu.history.records.OngoingButton;
import com.mythicmc.sandboxmc.build.menu.history.records.PastRecordButtonWithUndo;
import com.mythicmc.sandboxmc.build.menu.tools.ToolPickupButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public class HistoryMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDD70"; // 🕰

    public static java.util.function.BiFunction<CreativeInstance, ChestMenu, ChestButton> auditButton =
            (instance, menu) -> null;

    private final HistoryTool historyTool;
    private final ChestMenu parent;
    private final CreativeInstance instance;
    private final History history;
    private final com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination pagination =
            new com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination(this, ChestLayouts.INSIDE);

    public HistoryMenu(HistoryTool historyTool, ChestMenu parent, BuildPlayer player) {
        super(Strings.text("build.menu.history.history-menu.title", "icon", ICON));
        this.historyTool = historyTool;
        this.parent = parent;
        this.instance = player.getInstance();
        this.history = player.getHistory();
        setTitleFunction(p -> pagination.titleWithPages(MiniText.mm(
                Strings.text("build.menu.history.history-menu.title", "icon", ICON))));
    }

    @Override
    protected void registerButtons() {
        List<ChangeRecord> future = history.getFuture();
        List<OngoingChange> ongoing = history.getOngoing();
        List<ChangeRecord> past = history.getPast();

        boolean hasFuture = !future.isEmpty();
        boolean hasOngoing = !ongoing.isEmpty();
        boolean hasPast = !past.isEmpty();

        List<ChestButton> buttons = new ArrayList<>();
        for (int i = 0; i < future.size(); ++i) {
            buttons.add(new FutureRecordButton(future.get(i), future.size() - 1 - i));
        }
        buttons.addAll(ongoing.stream().map(OngoingButton::new).toList());
        if (hasPast && (hasFuture || hasOngoing)) {
            buttons.add(new StaticButton(ItemStack.AIR));
        }
        for (int i = past.size() - 1; i >= 0; --i) {
            buttons.add(new PastRecordButtonWithUndo(past.get(i), past.size() - 1 - i));
        }

        pagination.distribute(buttons, this::reg);
        if (buttons.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.BARRIER)
                    .name(MiniText.mm(Strings.text("build.menu.history.history-menu.empty-title")))
                    .lore(MiniText.wrap(Strings.text("build.menu.history.history-menu.empty-lore"))).hideFlags()));
        }

        reg(size.bottomCenter() - 2, new UndoButton());
        reg(size.bottomCenter() - 1, new RedoButton());
        reg().goBack(parent);
        reg(size.bottomCenter() + 1, new ToolPickupButton(historyTool));
        reg(size.bottomCenter() + 3, new HistoryInfoButton());
        //reg(size.bottomCenter() + 4, new MergedHistoryProxy(this));
        // The audit tile opens the sandbox-wide log, the same menu the Sandbox Manager opens.
        ChestButton audit = auditButton.apply(instance, this);
        if (audit != null) reg(size.bottomCenter() + 2, audit);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.history.history-menu.button.title", "icon", ICON));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(HistoryCommand.LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.history.history-menu.lore.description")));
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.menu.history.history-menu.lore.cta")));

        return MenuStack.of(Material.CLOCK).name(name).lore(lore).hideFlags().build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
