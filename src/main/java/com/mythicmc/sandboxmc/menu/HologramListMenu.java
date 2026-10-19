package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.RichText;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

public final class HologramListMenu extends ChestMenu {

    private final List<HologramEntity> holos;
    private final MenuPagination pagination;

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.DECOR) == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.hologram-list-menu.no-access"));
            return;
        }
        new HologramListMenu(holosIn(player), 0).open(player);
    }

    HologramListMenu(List<HologramEntity> holos, int page) {
        super(Strings.text("menu.hologram-list-menu.title"));
        this.holos = holos;
        this.pagination = new MenuPagination(this, ChestLayouts.INSIDE);
        setTitleFunction(p -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.hologram-list-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<HologramEntity> holosIn(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            return List.of();
        }
        return instance.getEntities().stream()
                .filter(entity -> entity instanceof HologramEntity)
                .map(entity -> (HologramEntity) entity)
                .toList();
    }

    @Override
    protected void registerButtons() {
        if (holos.isEmpty()) {
            reg(size.middleCenter(), new StaticButton(MenuStack.of(Material.END_ROD,
                    MiniText.mm(Strings.text("menu.hologram-list-menu.empty.title")),
                    new Lore()
                            .add(Strings.text("menu.hologram-list-menu.empty.desc"))
                            .addEmpty()
                            .add(Strings.text("menu.hologram-list-menu.empty.cta")))));
        } else {
            pagination.distribute(holos, (slot, holo) -> row(holo), this::reg);
        }

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(Strings.text("menu.hologram-list-menu.back")),
                p -> new HouseManageMenu().open(p)));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));

        reg(size.bottomCenter() + 1, new DecorTileButton(createTile(),
                p -> new HologramCreateMenu().open(p)));
    }

    private ChestButton row(HologramEntity holo) {
        List<String> lines = holo.hologram().lines();
        Component name = lines.isEmpty()
                ? MiniText.mm(Strings.text("menu.hologram-list-menu.default-name"))
                : RichText.render(lines.get(0));
        Pos pos = holo.getPosition();

        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-list-menu.row.lines-count", "count", lines.size()));
        // A linked hologram's coordinates are its NPC's last position; show what it is attached to instead.
        if (holo.isLinked()) {
            var npc = holo.linkedNpc();
            lore.add(Strings.text("menu.hologram-list-menu.row.linked-to", "value", npc != null
                    ? com.mythicmc.sandboxmc.npc.SpawnableEntities.prettyName(npc.getEntityType())
                    : Strings.text("menu.hologram-list-menu.row.unresolved-npc")));
        } else {
            lore.add(Strings.text("menu.hologram-list-menu.row.at",
                    "x", round(pos.x()), "y", round(pos.y()), "z", round(pos.z())));
        }
        lore.addEmpty()
                .add(Strings.text("menu.hologram-list-menu.row.click-to-edit"))
                .add(Strings.text("menu.hologram-list-menu.row.click-to-teleport"));

        return new DecorTileButton(MenuStack.of(Material.NAME_TAG, name, lore),
                p -> {
                    new HologramMenu(holo).open(p);
                },
                p -> {
                    Sounds.success(p);
                    p.closeInventory();
                    p.teleport(holo.getPosition());
                });
    }

    private static net.minestom.server.item.ItemStack createTile() {
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-list-menu.create.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-list-menu.click-to-create"));
        return MenuStack.of(Material.END_ROD,
                MiniText.mm(Strings.text("menu.hologram-list-menu.create.title")), lore);
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
