package com.mythicmc.sandboxmc.schedule;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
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

import java.util.Locale;
import java.util.function.Consumer;

/** The function it runs is fixed by which function's schedule list this was opened from. */
public final class ScheduleMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final ScheduleStore store;
    private final Schedule schedule;
    private final Consumer<Player> back;

    public ScheduleMenu(Engine engine, House house, ScheduleStore store, Schedule schedule, Consumer<Player> back) {
        super(Strings.text("schedule.schedule-menu.title"), ChestSize.FOUR);
        this.engine = engine;
        this.house = house;
        this.store = store;
        this.schedule = schedule;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new ScheduleMenu(engine, house, store, schedule, back).open(player);
    }

    @Override
    protected void registerButtons() {
        boolean daily = schedule.isDaily();

        Lore modeLore = new Lore();
        modeLore.add(Strings.text("schedule.schedule-menu.mode.description"));
        modeLore.addEmpty();
        modeLore.add(Strings.text("schedule.schedule-menu.mode.current", "mode", daily ? Strings.text("schedule.schedule-menu.mode.daily") : Strings.text("schedule.schedule-menu.mode.interval")));
        modeLore.add(daily ? Strings.text("schedule.schedule-menu.mode.daily-hint") : Strings.text("schedule.schedule-menu.mode.interval-hint"));
        modeLore.addEmpty();
        modeLore.add(Strings.text("schedule.schedule-menu.mode.switch"));
        reg(11, new TileButton(MenuStack.of(daily ? Material.CLOCK : Material.REPEATER,
                MiniText.mm(Strings.text("schedule.schedule-menu.mode.name")), modeLore), this::toggleMode));

        if (daily) {
            Lore lore = new Lore();
            lore.add(Strings.text("schedule.schedule-menu.time.description"));
            lore.addEmpty();
            lore.add(Strings.text("schedule.schedule-menu.time.current", "time", timeLabel(schedule.dayTimeSafe())));
            lore.addEmpty();
            lore.add(Strings.text("schedule.schedule-menu.time.set"));
            reg(13, new TileButton(MenuStack.of(Material.RECOVERY_COMPASS,
                    MiniText.mm(Strings.text("schedule.schedule-menu.time.name")), lore), this::promptDayTime));
        } else {
            Lore lore = new Lore();
            lore.add(Strings.text("schedule.schedule-menu.interval.description"));
            lore.addEmpty();
            lore.add(Strings.text("schedule.schedule-menu.interval.current", "interval", everyLabel(schedule.intervalSecondsSafe())));
            lore.addEmpty();
            lore.add(Strings.text("schedule.schedule-menu.interval.set"));
            reg(13, new TileButton(MenuStack.of(Material.REPEATER,
                    MiniText.mm(Strings.text("schedule.schedule-menu.interval.name")), lore), this::promptInterval));
        }

        Lore stateLore = new Lore();
        stateLore.add(Strings.text("schedule.schedule-menu.state.description"));
        stateLore.addEmpty();
        stateLore.add(Strings.text("schedule.schedule-menu.state.current", "state", schedule.enabled ? Strings.text("schedule.schedule-menu.state.on") : Strings.text("schedule.schedule-menu.state.off")));
        stateLore.addEmpty();
        stateLore.add(Strings.text("schedule.schedule-menu.state.toggle"));
        reg(15, new TileButton(MenuStack.of(schedule.enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                MiniText.mm(schedule.enabled ? Strings.text("schedule.schedule-menu.state.name-on")
                        : Strings.text("schedule.schedule-menu.state.name-off")), stateLore),
                this::toggleEnabled));

        reg(size.bottomCenter() - 1, new TileButton(
                MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("schedule.schedule-menu.back.name")), new Lore()),
                p -> {
                    back.accept(p);
                }));
        reg(size.bottomCenter(), new CloseButton());

        Lore deleteLore = new Lore();
        deleteLore.add(Strings.text("schedule.schedule-menu.delete.click"));
        reg(33, new TileButton(MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("schedule.schedule-menu.delete.name")), deleteLore), this::confirmDelete));
    }

    private void toggleMode(Player player) {
        schedule.mode = schedule.isDaily() ? "interval" : "daily";
        store.save(house);
        announceTiming(player, schedule);
        reopen(player);
    }

    private void toggleEnabled(Player player) {
        schedule.enabled = !schedule.enabled;
        store.save(house);
        announce(player, schedule.enabled ? Msg.SUCCESS : Msg.WARN,
                schedule.enabled ? "schedule.feedback.on" : "schedule.feedback.off", schedule.function);
        reopen(player);
    }

    /** The chat record of a schedule change; the menu alone shows nothing once it closes. */
    static void announce(Player player, net.kyori.adventure.text.format.TextColor color, String key, String function,
                         Object... fills) {
        Object[] all = java.util.Arrays.copyOf(fills, fills.length + 2);
        all[fills.length] = "function";
        all[fills.length + 1] = MiniText.escape(function);
        Msg.changed(player, color, "schedule.feedback.subject", key, all);
    }

    static void announceTiming(Player player, Schedule s) {
        if (s.isDaily()) {
            announce(player, Msg.SUCCESS, "schedule.feedback.daily", s.function, "time", timeLabel(s.dayTimeSafe()));
        } else {
            announce(player, Msg.SUCCESS, "schedule.feedback.every", s.function,
                    "every", everyLabel(s.intervalSecondsSafe()));
        }
    }

    private void promptInterval(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("schedule.schedule-menu.sign.seconds")), inputs -> {
            try {
                schedule.intervalSeconds = Math.max(1, Integer.parseInt(inputs[0].trim()));
                store.save(house);
                Sounds.confirm(player);
                announceTiming(player, schedule);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
                player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("schedule.schedule-menu.error.seconds")));
            }
            reopen(player);
        });
    }

    private void promptDayTime(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("schedule.schedule-menu.sign.plot-time"), Strings.text("schedule.schedule-menu.sign.noon-hint")), inputs -> {
            try {
                schedule.dayTime = Math.floorMod(Integer.parseInt(inputs[0].trim()), 24000);
                store.save(house);
                Sounds.confirm(player);
                announceTiming(player, schedule);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
                player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("schedule.schedule-menu.error.ticks")));
            }
            reopen(player);
        });
    }

    private void confirmDelete(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text("schedule.schedule-menu.delete.description"));
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("schedule.schedule-menu.delete.name")), lore);
        new ConfirmMenu(Strings.text("schedule.schedule-menu.delete.confirm-title"), question,
                p -> {
                    store.remove(house, schedule);
                    AuditLog.record(house, p, AuditAction.SCHEDULE_DELETED, schedule.function, null);
                    Sounds.success(p);
                    announce(p, Msg.WARN, "schedule.feedback.deleted", schedule.function);
                    back.accept(p);
                },
                this::reopen).open(player);
    }

    public static String everyLabel(int seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }
        int m = seconds / 60, s = seconds % 60;
        return s == 0 ? m + "m" : m + "m " + s + "s";
    }

    public static String timeLabel(int dayTime) {
        int t = Math.floorMod(dayTime, 24000);
        int minutesOfDay = Math.floorMod((t * 60 / 1000) + 6 * 60, 24 * 60); // 0 ticks = 06:00
        int hour = minutesOfDay / 60, minute = minutesOfDay % 60;
        String phase;
        if (t < 1000 || t >= 23000) {
            phase = Strings.text("schedule.schedule-menu.phase.dawn");
        } else if (t < 11000) {
            phase = Strings.text("schedule.schedule-menu.phase.day");
        } else if (t < 14000) {
            phase = Strings.text("schedule.schedule-menu.phase.dusk");
        } else {
            phase = Strings.text("schedule.schedule-menu.phase.night");
        }
        return Strings.text("schedule.schedule-menu.time-label", "time", String.format(Locale.ROOT, "%02d:%02d", hour, minute), "phase", phase);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
