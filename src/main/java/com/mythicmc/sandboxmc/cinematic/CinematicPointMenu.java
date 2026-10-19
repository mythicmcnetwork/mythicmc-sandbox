package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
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

/** One point of a cinematic. Points are immutable records, so edits replace the entry at this index. */
public final class CinematicPointMenu extends ChestMenu {

    private static final String TIME = "#f5a05c";
    private static final String MOVE = "#56b6ff";
    private static final String GOTO = "#4ec9b0";

    private final CinematicStore store;
    private final House house;
    private final String name;
    private final int index;
    private final Consumer<Player> back;

    public CinematicPointMenu(CinematicStore store, House house, String name, int index, Consumer<Player> back) {
        super(Strings.text("cinematic.cinematic-point-menu.menu-title", "n", index + 1), ChestSize.FIVE);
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
        reg(13, new MenuButton(this::renderMoveHere, (p, c) -> moveHere(p)));
        reg(14, new MenuButton(this::renderGoTo, (p, c) -> goTo(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderDuration() {
        CinematicPoint point = point();
        Lore lore = new Lore();
        if (isLast()) {
            for (String line : Strings.lines("cinematic.cinematic-point-menu.duration.last-body")) {
                lore.add(line);
            }
            lore.addEmpty();
            lore.add(Strings.text("cinematic.cinematic-point-menu.duration.last-cta"));
            return MenuStack.of(Material.CLOCK, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.duration.title", "color", TIME)), lore);
        }
        for (String line : Strings.lines("cinematic.cinematic-point-menu.duration.body", "n", index + 2)) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-point-menu.duration.current", "value",
                CinematicMenu.prettySeconds(point == null ? 0 : point.travelMs())));
        lore.add(Strings.text("cinematic.cinematic-point-menu.duration.hint"));
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-point-menu.duration.cta"));
        return MenuStack.of(Material.CLOCK, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.duration.title", "color", TIME)), lore);
    }

    private ItemStack renderMoveHere() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("cinematic.cinematic-point-menu.move-here.description"));
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-point-menu.move-here.cta"));
        return MenuStack.of(Material.FILLED_MAP, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.move-here.title", "color", MOVE)), lore);
    }

    private ItemStack renderGoTo() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("cinematic.cinematic-point-menu.go-to.description"));
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-point-menu.go-to.cta"));
        return MenuStack.of(Material.ENDER_PEARL, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.go-to.title", "color", GOTO)), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.back.title")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("cinematic.cinematic-point-menu.close.title")), new Lore());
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
        AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, name,
                what + " on point " + (index + 1));
        Sounds.success(player);
        return true;
    }

    private void promptDuration(Player player) {
        if (isLast()) {
            Sounds.fail(player);
            return;
        }
        CinematicPoint point = point();
        if (point == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        SignUX.display(player, SignUX.inputLines(Strings.text("cinematic.cinematic-point-menu.duration.prompt")), inputs -> {
            String raw = inputs[0].trim();
            double seconds;
            try {
                seconds = Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text("cinematic.cinematic-point-menu.duration.invalid"));
                reopen(player);
                return;
            }
            if (seconds < 0) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text("cinematic.cinematic-point-menu.duration.negative"));
                reopen(player);
                return;
            }
            if (replace(player, point.withTravelMs(Math.round(seconds * 1000)), "Set travel time")) {
                Msg.changed(player, Msg.SUCCESS, "cinematic.cinematic-point-menu.feedback.subject",
                        "cinematic.cinematic-point-menu.feedback.travel", "name", MiniText.escape(name),
                        "n", index + 1, "seconds", String.format("%.1f", seconds));
            }
            reopen(player);
        });
    }

    private void moveHere(Player player) {
        CinematicPoint point = point();
        if (point == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        if (replace(player, point.movedTo(player.getPosition()), "Re-framed")) {
            Msg.changed(player, Msg.SUCCESS, "cinematic.cinematic-point-menu.feedback.subject",
                    "cinematic.cinematic-point-menu.feedback.reframed", "name", MiniText.escape(name),
                    "n", index + 1);
        }
        reopen(player);
    }

    private void goTo(Player player) {
        CinematicPoint point = point();
        if (point == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        player.closeInventory();
        player.teleport(point.pos());
        Sounds.success(player);
        Msg.success(player, Strings.text("cinematic.cinematic-point-menu.go-to.confirm", "n", index + 1));
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
