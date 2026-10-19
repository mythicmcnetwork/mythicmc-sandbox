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
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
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

/**
 * Manage screen for one cinematic, identified by name and re-resolved from the store on click so a rename or delete
 * elsewhere is handled.
 */
public final class CinematicMenu extends ChestMenu {

    private static final String EDIT = "#56b6ff";
    private static final String PLAY = "#4ec9b0";
    private static final String RENAME = "#fcca56";
    private static final String DUP = "#8ab4f8";

    private final CinematicStore store;
    private final House house;
    private final String name;
    private final Consumer<Player> back;

    public CinematicMenu(CinematicStore store, House house, String name, Consumer<Player> back) {
        super(Strings.text("cinematic.cinematic-menu.menu-title", "name", name), ChestSize.FIVE);
        this.store = store;
        this.house = house;
        this.name = name;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(12, new MenuButton(this::renderEdit, (p, c) -> openPoints(p)));
        reg(13, new MenuButton(this::renderPlay, (p, c) -> playIt(p)));
        reg(14, new MenuButton(this::renderDuplicate, (p, c) -> promptDuplicate(p)));
        reg(21, new MenuButton(this::renderRename, (p, c) -> promptRename(p)));
        reg(23, new MenuButton(this::renderDelete, (p, c) -> confirmDelete(p)));

        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private List<CinematicPoint> points() {
        return store.get(house, name);
    }

    static String prettyLength(List<CinematicPoint> points) {
        if (points == null || points.isEmpty()) {
            return "0s";
        }
        long total = 0;
        if (points.size() == 1) {
            total = points.getFirst().travelMs();
        } else {
            for (int i = 0; i < points.size() - 1; i++) {
                total += points.get(i).travelMs();
            }
        }
        return prettySeconds(total);
    }

    static String prettySeconds(long millis) {
        double seconds = millis / 1000.0;
        return (seconds == Math.floor(seconds) ? String.valueOf((long) seconds) : String.format("%.1f", seconds)) + "s";
    }

    private ItemStack renderEdit() {
        List<CinematicPoint> points = points();
        int count = points == null ? 0 : points.size();
        Lore lore = new Lore();
        lore.add("<gray>" + count + (count == 1
                ? Strings.text("cinematic.cinematic-menu.edit.count-one")
                : Strings.text("cinematic.cinematic-menu.edit.count-many")));
        lore.addEmpty();
        for (String line : Strings.lines("cinematic.cinematic-menu.edit.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.edit.cta"));
        return MenuStack.of(Material.FILLED_MAP, MiniText.mm(Strings.text("cinematic.cinematic-menu.edit.title", "color", EDIT)), lore);
    }

    private ItemStack renderPlay() {
        Lore lore = new Lore();
        for (String line : Strings.lines("cinematic.cinematic-menu.play.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.play.sneak-hint"));
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.play.cta"));
        return MenuStack.of(Material.FIREWORK_ROCKET, MiniText.mm(Strings.text("cinematic.cinematic-menu.play.title", "color", PLAY)), lore);
    }

    private ItemStack renderDuplicate() {
        Lore lore = new Lore();
        for (String line : Strings.lines("cinematic.cinematic-menu.duplicate.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.duplicate.cta"));
        return MenuStack.of(Material.MAP, MiniText.mm(Strings.text("cinematic.cinematic-menu.duplicate.title", "color", DUP)), lore);
    }

    private ItemStack renderRename() {
        Lore lore = new Lore();
        lore.add(Strings.text("cinematic.cinematic-menu.rename.intro"));
        lore.addEmpty();
        for (String line : Strings.lines("cinematic.cinematic-menu.rename.warning")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.rename.cta"));
        return MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text("cinematic.cinematic-menu.rename.title", "color", RENAME)), lore);
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        for (String line : Strings.lines("cinematic.cinematic-menu.delete.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematic-menu.delete.cta"));
        return MenuStack.of(Material.TNT, MiniText.mm(Strings.text("cinematic.cinematic-menu.delete.title", "name", name)), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("cinematic.cinematic-menu.back.title")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("cinematic.cinematic-menu.close.title")), new Lore());
    }

    private void openPoints(Player player) {
        if (points() == null) {
            Sounds.fail(player);
            back.accept(player);
            return;
        }
        new CinematicPointsMenu(store, house, name, this::reopen).open(player);
    }

    private void playIt(Player player) {
        List<CinematicPoint> points = points();
        if (points == null || points.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("cinematic.cinematic-menu.play.no-points", "name", name));
            return;
        }
        player.closeInventory();
        Sounds.success(player);
        CinematicPlayback.start(player, List.copyOf(points));
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("cinematic.cinematic-menu.rename.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || trimmed.equals(name)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.rename(house, name, trimmed)) {
                store.save(house);
                AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, trimmed, "Renamed from: " + name);
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "cinematic.cinematic-menu.feedback.subject",
                        "cinematic.cinematic-menu.feedback.renamed", "old", MiniText.escape(name),
                        "name", MiniText.escape(trimmed));
                new CinematicMenu(store, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("cinematic.cinematic-menu.rename-exists", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void promptDuplicate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("cinematic.cinematic-menu.duplicate.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.duplicate(house, name, trimmed)) {
                store.save(house);
                AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, trimmed, "Copied from: " + name);
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "cinematic.cinematic-menu.feedback.subject",
                        "cinematic.cinematic-menu.feedback.copied", "old", MiniText.escape(name),
                        "name", MiniText.escape(trimmed));
                new CinematicMenu(store, house, trimmed, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("cinematic.cinematic-menu.rename-exists", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.FILLED_MAP)
                .name(Strings.text("cinematic.cinematic-menu.confirm-delete.name", "color", Style.DESTRUCTIVE, "name", name))
                .lore(Style.LORE + Strings.text("cinematic.cinematic-menu.confirm-delete.lore-line1"),
                        Style.LORE + Strings.text("cinematic.cinematic-menu.confirm-delete.lore-line2"),
                        "",
                        Style.LORE + Strings.text("cinematic.cinematic-menu.confirm-delete.lore-line3"))
                .build();
        new ConfirmMenu(Strings.text("cinematic.cinematic-menu.confirm-delete.title"), question,
                confirmer -> {
                    store.delete(house, name);
                    store.save(house);
                    AuditLog.record(house, confirmer, AuditAction.CINEMATIC_DELETED, name, "Deleted");
                    Sounds.success(confirmer);
                    Msg.changed(confirmer, Msg.WARN, "cinematic.cinematic-menu.feedback.subject",
                            "cinematic.cinematic-menu.feedback.deleted", "name", MiniText.escape(name));
                    back.accept(confirmer);
                },
                this::reopen).open(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
