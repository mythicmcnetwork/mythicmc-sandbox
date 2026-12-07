package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.RichText;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

public final class HologramListMenu extends ChestMenu {

    private final List<HologramEntity> holos;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.DECOR) == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.hologram-list-menu.no-access"));
            return;
        }
        Instance instance = player.getInstance();
        new HologramListMenu(instance == null ? List.of() : instance.getEntities().stream()
                .filter(HologramEntity.class::isInstance).map(HologramEntity.class::cast).toList()).display(player);
    }

    private HologramListMenu(List<HologramEntity> holos) {
        super(Strings.text("menu.hologram-list-menu.title"));
        this.holos = holos;
        setTitleFunction(p -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.hologram-list-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        if (holos.isEmpty()) {
            reg(size.middleCenter(), new StaticButton(MenuBar.tile(Material.END_ROD,
                    Strings.text("menu.hologram-list-menu.empty.title"),
                    MenuBar.lines(Strings.text("menu.hologram-list-menu.empty.desc"), "",
                            Strings.text("menu.hologram-list-menu.empty.cta")))));
        } else {
            pagination.distribute(holos, (slot, holo) -> row(holo), this::reg);
        }
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(Strings.text("menu.hologram-list-menu.back")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.END_ROD,
                        Strings.text("menu.hologram-list-menu.create.title"),
                        MenuBar.lines(Strings.text("menu.hologram-list-menu.create.desc"), "",
                                Strings.text("menu.hologram-list-menu.click-to-create"))),
                p -> new HologramCreateMenu().open(p)));
    }

    private TileButton row(HologramEntity holo) {
        List<String> lines = holo.hologram().lines();
        Pos pos = holo.getPosition();
        Npc npc = holo.linkedNpc();
        // A linked hologram's coordinates are its NPC's last position; show what it is attached to instead.
        String where = !holo.isLinked()
                ? Strings.text("menu.hologram-list-menu.row.at", "x", round(pos.x()), "y", round(pos.y()), "z", round(pos.z()))
                : Strings.text("menu.hologram-list-menu.row.linked-to", "value", npc != null
                        ? SpawnableEntities.prettyName(npc.getEntityType())
                        : Strings.text("menu.hologram-list-menu.row.unresolved-npc"));
        Lore lore = MenuBar.lines(Strings.text("menu.hologram-list-menu.row.lines-count", "count", lines.size()), where, "",
                Strings.text("menu.hologram-list-menu.row.click-to-edit"),
                Strings.text("menu.hologram-list-menu.row.click-to-teleport"));
        return new TileButton(MenuStack.of(Material.NAME_TAG, lines.isEmpty()
                        ? MiniText.mm(Strings.text("menu.hologram-list-menu.default-name"))
                        : RichText.render(lines.getFirst()), lore),
                p -> new HologramMenu(holo).open(p),
                p -> {
                    Sounds.success(p);
                    p.closeInventory();
                    p.teleport(holo.getPosition());
                });
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
