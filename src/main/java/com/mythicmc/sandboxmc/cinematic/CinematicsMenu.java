package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Paginated list of a house's cinematics. Reached from {@code /cinematics} (root, no Back) and {@link #openFor(Player)}
 * (Back returns to the sandbox-menu hub).
 */
public final class CinematicsMenu extends ChestMenu {

    static final String NAME = "#56b6ff";

    private final CinematicStore store;
    private final House house;
    private final Consumer<Player> back;

    private final MenuList<String> list;

    public CinematicsMenu(CinematicStore store, House house, int page) {
        this(store, house, page, null);
    }

    public CinematicsMenu(CinematicStore store, House house, int page, Consumer<Player> back) {
        super(Strings.text("cinematic.cinematics-menu.menu-title"));
        this.store = store;
        this.house = house;
        this.back = back;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new MenuButton(() -> render(name), (p, c) -> onCinematicClick(p, name)))
                .withSearch(name -> name);
    }

    public void open(Player player) {
        display(player);
    }

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("cinematic.cinematics-menu.open-for.no-access"));
            return;
        }
        new CinematicsMenu(SandboxServices.cinematics(), house, 0,
                p -> new HouseManageMenu().open(p)).open(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(store.names(house)), this::reg);

        reg(size.bottomCenter() - 2, new MenuButton(this::renderCreate, (p, c) -> promptCreate(p)));

        if (back != null) {
            reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> back.accept(p)));
        }
        reg(size.bottomCenter(), new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ItemStack render(String name) {
        List<CinematicPoint> points = store.get(house, name);
        int count = points == null ? 0 : points.size();
        Lore lore = new Lore();
        lore.add("<gray>" + count + (count == 1
                ? Strings.text("cinematic.cinematics-menu.row.count-one")
                : Strings.text("cinematic.cinematics-menu.row.count-many")));
        lore.add(Strings.text("cinematic.cinematics-menu.row.runs-for", "length", CinematicMenu.prettyLength(points)));
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematics-menu.row.cta"));
        return MenuStack.of(Material.FILLED_MAP, MiniText.mm("<" + NAME + ">" + name), lore);
    }

    private void onCinematicClick(Player player, String name) {
        if (!store.exists(house, name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        new CinematicMenu(store, house, name, this::reopen).open(player);
    }

    private ItemStack renderCreate() {
        Lore lore = new Lore();
        for (String line : Strings.lines("cinematic.cinematics-menu.create.description")) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.add(Strings.text("cinematic.cinematics-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("cinematic.cinematics-menu.create.title")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("cinematic.cinematics-menu.back.title")), new Lore());
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("cinematic.cinematics-menu.create.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.exists(house, trimmed)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("cinematic.cinematics-menu.create.exists", "name", trimmed));
                reopen(player);
                return;
            }
            store.create(house, trimmed);
            store.save(house);
            AuditLog.record(house, player, AuditAction.CINEMATIC_SAVED, trimmed, "Created");
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "cinematic.cinematics-menu.feedback.subject",
                    "cinematic.cinematics-menu.feedback.created", "name", MiniText.escape(trimmed));
            new CinematicMenu(store, house, trimmed, this::reopen).open(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
