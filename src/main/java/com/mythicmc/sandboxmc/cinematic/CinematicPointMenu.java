package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

/** One point of a cinematic. Points are immutable records, so edits replace the entry at this index. */
public final class CinematicPointMenu extends ChestMenu {

    private static final String KEYS = "cinematic.cinematic-point-menu.";

    private final CinematicStore store;
    private final House house;
    private final String name;
    private final int index;
    private final Consumer<Player> back;

    public CinematicPointMenu(CinematicStore store, House house, String name, int index, Consumer<Player> back) {
        super(Strings.text(KEYS + "menu-title", "n", index + 1), ChestSize.FIVE);
        this.store = store;
        this.house = house;
        this.name = name;
        this.index = index;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private CinematicPoint point() {
        List<CinematicPoint> points = store.get(house, name);
        return points == null || index >= points.size() ? null : points.get(index);
    }

    private boolean isLast() {
        List<CinematicPoint> points = store.get(house, name);
        return points != null && index == points.size() - 1;
    }

    @Override
    protected void registerButtons() {
        reg(12, new MenuButton(this::renderDuration, (p, c) -> promptDuration(p)));
        reg(13, new MenuButton(() -> tile(Material.FILLED_MAP, "move-here", "#56b6ff"), (p, c) -> moveHere(p)));
        reg(14, new MenuButton(() -> tile(Material.ENDER_PEARL, "go-to", "#4ec9b0"), (p, c) -> goTo(p)));
        reg(size.bottomCenter() - 1, new MenuButton(() -> MenuStack.of(Material.ARROW,
                MiniText.mm(Strings.text(KEYS + "back.title")), new Lore()), (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(() -> MenuStack.of(Material.BARRIER,
                MiniText.mm(Strings.text(KEYS + "close.title")), new Lore()), (p, c) -> p.closeInventory()));
    }

    private static ItemStack tile(Material icon, String key, String color) {
        return MenuStack.of(icon, MiniText.mm(Strings.text(KEYS + key + ".title", "color", color)),
                new Lore().wrap(Strings.text(KEYS + key + ".description")).addEmpty().add(Strings.text(KEYS + key + ".cta")));
    }

    private ItemStack renderDuration() {
        Lore lore = new Lore();
        if (isLast()) {
            Strings.lines(KEYS + "duration.last-body").forEach(lore::add);
            lore.addEmpty().add(Strings.text(KEYS + "duration.last-cta"));
        } else {
            CinematicPoint point = point();
            Strings.lines(KEYS + "duration.body", "n", index + 2).forEach(lore::add);
            lore.addEmpty()
                    .add(Strings.text(KEYS + "duration.current", "value",
                            CinematicMenu.prettySeconds(point == null ? 0 : point.travelMs())))
                    .add(Strings.text(KEYS + "duration.hint"))
                    .addEmpty()
                    .add(Strings.text(KEYS + "duration.cta"));
        }
        return MenuStack.of(Material.CLOCK, MiniText.mm(Strings.text(KEYS + "duration.title", "color", "#f5a05c")), lore);
    }

    /** The current point, or null after the fail sound and a step back when it was deleted underneath this menu. */
    private CinematicPoint pointOrBack(Player player) {
        CinematicPoint point = point();
        if (point == null) {
            Sounds.fail(player);
            back.accept(player);
        }
        return point;
    }

    private boolean replace(Player player, CinematicPoint replacement, String what) {
        List<CinematicPoint> points = store.get(house, name);
        if (points == null || index >= points.size()) {
            Sounds.fail(player);
            back.accept(player);
            return false;
        }
        points.set(index, replacement);
        store.save(house);
        AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, name, what + " on point " + (index + 1));
        Sounds.success(player);
        return true;
    }

    private void promptDuration(Player player) {
        if (isLast()) {
            Sounds.fail(player);
            return;
        }
        CinematicPoint point = pointOrBack(player);
        if (point == null) {
            return;
        }
        SignUX.display(player, SignUX.inputLines(Strings.text(KEYS + "duration.prompt")), inputs -> {
            double seconds;
            try {
                seconds = Double.parseDouble(inputs[0].trim());
            } catch (NumberFormatException e) {
                seconds = Double.NaN;
            }
            if (Double.isNaN(seconds) || seconds < 0) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text(KEYS + (Double.isNaN(seconds) ? "duration.invalid" : "duration.negative")));
            } else if (replace(player, point.withTravelMs(Math.round(seconds * 1000)), "Set travel time")) {
                Msg.changed(player, Msg.SUCCESS, KEYS + "feedback.subject", KEYS + "feedback.travel",
                        "name", MiniText.escape(name), "n", index + 1, "seconds", String.format("%.1f", seconds));
            }
            reopen(player);
        });
    }

    private void moveHere(Player player) {
        CinematicPoint point = pointOrBack(player);
        if (point == null) {
            return;
        }
        if (replace(player, point.movedTo(player.getPosition()), "Re-framed")) {
            Msg.changed(player, Msg.SUCCESS, KEYS + "feedback.subject", KEYS + "feedback.reframed",
                    "name", MiniText.escape(name), "n", index + 1);
        }
        reopen(player);
    }

    private void goTo(Player player) {
        CinematicPoint point = pointOrBack(player);
        if (point == null) {
            return;
        }
        player.closeInventory();
        player.teleport(point.pos());
        Sounds.success(player);
        Msg.success(player, Strings.text(KEYS + "go-to.confirm", "n", index + 1));
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
