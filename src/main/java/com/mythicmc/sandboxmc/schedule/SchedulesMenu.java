package com.mythicmc.sandboxmc.schedule;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Add appends a new interval schedule, up to MAX_PER_FUNCTION. */
public final class SchedulesMenu extends ChestMenu {

    /** One content row, so six plus the add tile. */
    public static final int MAX_PER_FUNCTION = 6;

    private final Engine engine;
    private final House house;
    private final ScheduleStore store;
    private final String function;
    private final Consumer<Player> back;

    public SchedulesMenu(Engine engine, House house, ScheduleStore store, String function, Consumer<Player> back) {
        super(Strings.text("schedule.schedules-menu.title", "function", function), ChestSize.FOUR);
        this.engine = engine;
        this.house = house;
        this.store = store;
        this.function = function;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, "schedule.schedules-menu.title", "function", function)));
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new SchedulesMenu(engine, house, store, function, back).open(player);
    }

    @Override
    protected void registerButtons() {
        List<Schedule> mine = mine();
        int slot = 10;
        for (Schedule schedule : mine) {
            reg(slot++, new ViewerButton(p -> tile(schedule, p),
                    p -> {
                        new ScheduleMenu(engine, house, store, schedule, this::reopen).open(p);
                    },
                    p -> confirmRemove(p, schedule)));
            if (slot > 16) {
                break;
            }
        }
        if (mine.size() < MAX_PER_FUNCTION && slot <= 16) {
            reg(slot, new ViewerButton(player -> {
                Lore lore = new Lore();
                lore.add(Strings.text(player, "schedule.schedules-menu.add.description"));
                lore.addEmpty();
                lore.add(Strings.text(player, "schedule.schedules-menu.add.cta"));
                return MenuStack.of(Material.LIME_DYE,
                        MiniText.mm("<#3DDC84><title>" + Strings.text(player, "schedule.schedules-menu.add.title")), lore);
            }, this::addSchedule));
        }

        reg(size.bottomCenter() - 1, new ViewerButton(player ->
                MenuStack.of(Material.ARROW, MiniText.mm("<title>🔙 <gray>" + Strings.text(player, "schedule.schedules-menu.back", "function", function)), new Lore()),
                back::accept));
        reg(size.bottomCenter(), new CloseButton());
    }

    private ItemStack tile(Schedule s, Player player) {
        String timing = s.isDaily()
                ? Strings.text(player, "schedule.schedules-menu.timing.daily", "time", ScheduleMenu.timeLabel(s.dayTimeSafe()))
                : Strings.text(player, "schedule.schedules-menu.timing.interval", "interval", ScheduleMenu.everyLabel(s.intervalSecondsSafe()));
        Lore lore = new Lore();
        lore.add(Strings.text(player, "schedule.schedules-menu.state", "state",
                s.enabled ? "<green>ON!" : "<red>OFF!"));
        lore.addEmpty();
        lore.add(Strings.text(player, "schedule.schedules-menu.cta.edit"));
        lore.add(Strings.text(player, "schedule.schedules-menu.cta.remove"));
        return MenuStack.of(s.enabled ? Material.CLOCK : Material.GRAY_DYE,
                MiniText.mm((s.enabled ? "<#F5A05C>" : "<gray>") + timing), lore);
    }

    private void addSchedule(Player player) {
        if (mine().size() >= MAX_PER_FUNCTION) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "schedule.schedules-menu.limit",
                    "limit", MAX_PER_FUNCTION)));
            return;
        }
        Schedule schedule = new Schedule(function);
        store.add(house, schedule);
        AuditLog.record(house, player, AuditAction.SCHEDULE_SAVED, function, "Added a schedule");
        Sounds.success(player);
        ScheduleMenu.announce(player, Msg.SUCCESS, "schedule.feedback.added", function,
                "every", ScheduleMenu.everyLabel(schedule.intervalSecondsSafe()));
        new ScheduleMenu(engine, house, store, schedule, this::reopen).open(player);
    }

    private void confirmRemove(Player player, Schedule schedule) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "schedule.schedules-menu.remove.description", "function", function));
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm("<red><title>" + Strings.text(player, "schedule.schedules-menu.remove.title")), lore);
        new ConfirmMenu(Strings.text(player, "schedule.schedules-menu.remove.confirm-title"), question,
                p -> {
                    store.remove(house, schedule);
                    AuditLog.record(house, p, AuditAction.SCHEDULE_DELETED, function, null);
                    Sounds.success(p);
                    ScheduleMenu.announce(p, Msg.WARN, "schedule.feedback.deleted", function);
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private List<Schedule> mine() {
        return store.get(house).stream().filter(s -> function.equals(s.function)).toList();
    }

    private static final class ViewerButton implements ChestButton {
        private final Function<Player, ItemStack> render;
        private final Consumer<Player> left;
        private final Consumer<Player> right;
        private ViewerButton(Function<Player, ItemStack> render, Consumer<Player> left) { this(render, left, null); }
        private ViewerButton(Function<Player, ItemStack> render, Consumer<Player> left, Consumer<Player> right) {
            this.render = render; this.left = left; this.right = right;
        }
        @Override public ItemStack renderButton(Player player) { return render.apply(player); }
        @Override public void clickButton(Player player, ButtonClick click) {
            Consumer<Player> action = click.isRightClick() ? right : left;
            if (action != null) action.accept(player);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
