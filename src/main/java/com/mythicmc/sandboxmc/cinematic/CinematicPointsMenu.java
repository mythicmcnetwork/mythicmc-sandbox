package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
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
import java.util.stream.IntStream;

/**
 * The point list for one cinematic. Click channels match ActionListEditor: left opens, right removes, sneak-left/right
 * move earlier/later.
 */
public final class CinematicPointsMenu extends ChestMenu {

    private static final String KEYS = "cinematic.cinematic-points-menu.";

    private record Entry(int index, CinematicPoint point) {
    }

    private final CinematicStore store;
    private final House house;
    private final String name;
    private final Consumer<Player> back;
    private final MenuList<Entry> list;

    public CinematicPointsMenu(CinematicStore store, House house, String name, Consumer<Player> back) {
        super(Strings.text(KEYS + "menu-title", "name", name));
        this.store = store;
        this.house = house;
        this.name = name;
        this.back = back;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                entry -> new MenuButton(() -> render(entry), (p, c) -> onPointClick(p, entry, c)));
    }

    public void open(Player player) {
        display(player);
    }

    private List<CinematicPoint> points() {
        List<CinematicPoint> points = store.get(house, name);
        return points == null ? List.of() : points;
    }

    @Override
    protected void registerButtons() {
        List<CinematicPoint> points = points();
        list.distribute(IntStream.range(0, points.size()).mapToObj(i -> new Entry(i, points.get(i))).toList(), this::reg);

        if (points.size() < CinematicStore.MAX_POINTS) {
            reg(size.bottomCenter() - 2, new MenuButton(this::renderAdd, (p, c) -> addHere(p)));
        }
        reg(size.bottomCenter() - 1, new MenuButton(this::renderPlay, (p, c) -> playIt(p)));
        reg(size.bottomCenter(), new MenuButton(this::renderBack, (p, c) -> back.accept(p)));
    }

    private ItemStack render(Entry entry) {
        CinematicPoint point = entry.point();
        boolean last = entry.index() == points().size() - 1;
        Lore lore = new Lore();
        Strings.lines(KEYS + "row.position", "x", fmt(point.x()), "y", fmt(point.y()), "z", fmt(point.z()),
                "yaw", fmt(point.yaw()), "pitch", fmt(point.pitch())).forEach(lore::add);
        lore.addEmpty()
                .add(last ? Strings.text(KEYS + "row.last") : Strings.text(KEYS + "row.takes",
                        "seconds", CinematicMenu.prettySeconds(point.travelMs()), "n", entry.index() + 2))
                .addEmpty()
                .add(Strings.text(KEYS + "row.edit-cta"))
                .add(Strings.text(KEYS + "row.remove-cta"))
                .add(Strings.text(KEYS + "row.move-hint"));
        return MenuStack.of(Material.FILLED_MAP,
                MiniText.mm(Strings.text(KEYS + "row.title", "color", CinematicsMenu.NAME, "n", entry.index() + 1)), lore);
    }

    private static String fmt(double value) {
        return String.format("%.1f", value);
    }

    private void onPointClick(Player player, Entry entry, ButtonClick click) {
        List<CinematicPoint> points = store.get(house, name);
        if (points == null || entry.index() >= points.size()) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        if (click.isSneakClick()) {
            move(player, points, entry.index(), click.isRightClick() ? 1 : -1);
            return;
        }
        if (click.isRightClick()) {
            points.remove(entry.index());
            store.save(house);
            AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, name,
                    "Removed point " + (entry.index() + 1));
            Sounds.success(player);
            Msg.changed(player, Msg.WARN, KEYS + "feedback.subject",
                    KEYS + "feedback.removed", "name", MiniText.escape(name),
                    "n", entry.index() + 1);
            reopen(player);
            return;
        }
        new CinematicPointMenu(store, house, name, entry.index(), this::reopen).open(player);
    }

    private void move(Player player, List<CinematicPoint> points, int index, int delta) {
        int target = index + delta;
        if (target < 0 || target >= points.size()) {
            Sounds.fail(player);
            return;
        }
        CinematicPoint moved = points.get(index);
        points.set(index, points.get(target));
        points.set(target, moved);
        store.save(house);
        Sounds.click(player);
        Msg.changed(player, Msg.SUCCESS, KEYS + "feedback.subject",
                KEYS + "feedback.moved", "name", MiniText.escape(name),
                "from", index + 1, "to", target + 1);
        reopen(player);
    }

    private ItemStack renderAdd() {
        Lore lore = new Lore().wrap(Strings.text(KEYS + "add.description")).addEmpty().add(Strings.text(KEYS + "add.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(KEYS + "add.title")), lore);
    }

    private ItemStack renderPlay() {
        Lore lore = new Lore().add(Strings.text(KEYS + "play.ride")).addEmpty()
                .add(Strings.text(KEYS + "play.sneak")).addEmpty()
                .add(Strings.text(KEYS + "play.cta"));
        return MenuStack.of(Material.FIREWORK_ROCKET, MiniText.mm(Strings.text(KEYS + "play.title")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(KEYS + "back.title", "name", name)), new Lore());
    }

    private void addHere(Player player) {
        List<CinematicPoint> points = store.create(house, name);
        if (points == null) {
            Sounds.fail(player);
            return;
        }
        if (points.size() >= CinematicStore.MAX_POINTS) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text(KEYS + "add.limit", "max", CinematicStore.MAX_POINTS));
            return;
        }
        points.add(CinematicPoint.of(player.getPosition()));
        store.save(house);
        AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, name, "Added point " + points.size());
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, KEYS + "feedback.subject",
                KEYS + "feedback.added", "name", MiniText.escape(name),
                "n", points.size());
        reopen(player);
    }

    private void playIt(Player player) {
        List<CinematicPoint> points = points();
        if (points.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text(KEYS + "play.no-points"));
            return;
        }
        player.closeInventory();
        Sounds.success(player);
        CinematicPlayback.start(player, List.copyOf(points));
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
