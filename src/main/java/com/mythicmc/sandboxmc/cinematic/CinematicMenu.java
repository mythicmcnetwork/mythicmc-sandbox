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

    private static final String KEYS = "cinematic.cinematic-menu.";

    private final CinematicStore store;
    private final House house;
    private final String name;
    private final Consumer<Player> back;

    public CinematicMenu(CinematicStore store, House house, String name, Consumer<Player> back) {
        super(Strings.text(KEYS + "menu-title", "name", name), ChestSize.FIVE);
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
        reg(14, new MenuButton(this::renderDuplicate, (p, c) -> promptCopy(p, "duplicate", false)));
        reg(21, new MenuButton(this::renderRename, (p, c) -> promptCopy(p, "rename", true)));
        reg(23, new MenuButton(this::renderDelete, (p, c) -> confirmDelete(p)));

        reg(size.bottomCenter() - 1, new MenuButton(() -> MenuStack.of(Material.ARROW,
                MiniText.mm(Strings.text(KEYS + "back.title")), new Lore()), (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(() -> MenuStack.of(Material.BARRIER,
                MiniText.mm(Strings.text(KEYS + "close.title")), new Lore()), (p, c) -> p.closeInventory()));
    }

    private List<CinematicPoint> points() {
        return store.get(house, name);
    }

    static String prettyLength(List<CinematicPoint> points) {
        if (points == null || points.isEmpty()) {
            return "0s";
        }
        // The last point's travel time leads nowhere, unless it is the only point.
        List<CinematicPoint> legs = points.size() == 1 ? points : points.subList(0, points.size() - 1);
        return prettySeconds(legs.stream().mapToLong(CinematicPoint::travelMs).sum());
    }

    static String prettySeconds(long millis) {
        double seconds = millis / 1000.0;
        return (seconds == Math.floor(seconds) ? String.valueOf((long) seconds) : String.format("%.1f", seconds)) + "s";
    }

    private static void lines(Lore lore, String key) {
        Strings.lines(KEYS + key).forEach(lore::add);
    }

    private static ItemStack tile(Material icon, String key, String color, Lore lore) {
        return MenuStack.of(icon, MiniText.mm(Strings.text(KEYS + key + ".title", "color", color)),
                lore.addEmpty().add(Strings.text(KEYS + key + ".cta")));
    }

    private ItemStack renderEdit() {
        List<CinematicPoint> points = points();
        int count = points == null ? 0 : points.size();
        Lore lore = new Lore().add("<gray>" + count + Strings.text(KEYS + (count == 1 ? "edit.count-one" : "edit.count-many")))
                .addEmpty();
        lines(lore, "edit.description");
        return tile(Material.FILLED_MAP, "edit", "#56b6ff", lore);
    }

    private ItemStack renderPlay() {
        Lore lore = new Lore();
        lines(lore, "play.description");
        return tile(Material.FIREWORK_ROCKET, "play", "#4ec9b0", lore.addEmpty().add(Strings.text(KEYS + "play.sneak-hint")));
    }

    private ItemStack renderDuplicate() {
        Lore lore = new Lore();
        lines(lore, "duplicate.description");
        return tile(Material.MAP, "duplicate", "#8ab4f8", lore);
    }

    private ItemStack renderRename() {
        Lore lore = new Lore().add(Strings.text(KEYS + "rename.intro")).addEmpty();
        lines(lore, "rename.warning");
        return tile(Material.NAME_TAG, "rename", "#fcca56", lore);
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        lines(lore, "delete.description");
        return MenuStack.of(Material.TNT, MiniText.mm(Strings.text(KEYS + "delete.title", "name", name)),
                lore.addEmpty().add(Strings.text(KEYS + "delete.cta")));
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
            Msg.cant(player, Strings.text(KEYS + "play.no-points", "name", name));
            return;
        }
        player.closeInventory();
        Sounds.success(player);
        CinematicPlayback.start(player, List.copyOf(points));
    }

    /** Renames ({@code rename}) or copies ({@code duplicate}) under a name the player types. */
    private void promptCopy(Player player, String key, boolean rename) {
        SignUX.display(player, SignUX.inputLines(Strings.text(KEYS + key + ".prompt")), inputs -> {
            String target = inputs[0].trim();
            if (target.isEmpty() || rename && target.equals(name)) {
                Sounds.fail(player);
                reopen(player);
            } else if (rename ? store.rename(house, name, target) : store.duplicate(house, name, target)) {
                store.save(house);
                AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, target, (rename ? "Renamed from: " : "Copied from: ") + name);
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, KEYS + "feedback.subject", KEYS + (rename ? "feedback.renamed" : "feedback.copied"),
                        "old", MiniText.escape(name), "name", MiniText.escape(target));
                new CinematicMenu(store, house, target, back).open(player);
            } else {
                Sounds.fail(player);
                Msg.fail(player, Strings.text(KEYS + "rename-exists", "name", target));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.FILLED_MAP)
                .name(Strings.text(KEYS + "confirm-delete.name", "color", Style.DESTRUCTIVE, "name", name))
                .lore(Style.LORE + Strings.text(KEYS + "confirm-delete.lore-line1"),
                        Style.LORE + Strings.text(KEYS + "confirm-delete.lore-line2"),
                        "",
                        Style.LORE + Strings.text(KEYS + "confirm-delete.lore-line3"))
                .build();
        new ConfirmMenu(Strings.text(KEYS + "confirm-delete.title"), question,
                confirmer -> {
                    store.delete(house, name);
                    store.save(house);
                    AuditLog.record(house, confirmer, AuditAction.CINEMATIC_DELETED, name, "Deleted");
                    Sounds.success(confirmer);
                    Msg.changed(confirmer, Msg.WARN, KEYS + "feedback.subject",
                            KEYS + "feedback.deleted", "name", MiniText.escape(name));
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
