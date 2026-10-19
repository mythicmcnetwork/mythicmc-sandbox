package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** An NPC that already has a hologram stays listed and clickable (they stack), but the row says one is there. */
public final class LinkNpcMenu extends ChestMenu {

    private final HologramEntity holo;
    private final List<Npc> npcs;
    private final MenuList<Npc> menuList;
    /** NPC engine id -> its hologram, read once: a row must not sweep the entity list per NPC. */
    private final Map<String, HologramEntity> links;

    public LinkNpcMenu(HologramEntity holo) {
        super(Strings.text("menu.link-npc-menu.title"));
        this.holo = holo;
        this.npcs = npcsAround(holo);
        this.links = HologramEntity.linksIn(holo.getInstance());
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("menu.link-npc-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<Npc> npcsAround(HologramEntity holo) {
        Instance instance = holo.getInstance();
        if (instance == null) {
            return List.of();
        }
        List<Npc> found = new ArrayList<>();
        for (var entity : instance.getEntities()) {
            if (entity instanceof Npc npc) {
                found.add(npc);
            }
        }
        return found;
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(npcs), this::reg);
        if (npcs.isEmpty()) {
            reg(size.middleCenter(), new DecorTileButton(emptyTile(), player -> Sounds.fail(player)));
        }

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(Strings.text("menu.link-npc-menu.back-to-hologram")),
                player -> new HologramMenu(holo).open(player)));
        reg(size.bottomCenter(), new DecorTileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(Npc npc) {
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        Pos pos = npc.getPosition();
        boolean current = npc.equals(holo.linkedNpc());
        HologramEntity existing = npc.engineId() == null ? null : links.get(npc.engineId());

        Lore lore = new Lore();
        lore.add(Strings.text("menu.link-npc-menu.row.position",
                "x", round(pos.x()), "y", round(pos.y()), "z", round(pos.z())));
        if (existing != null && existing != holo) {
            lore.add(Strings.text("menu.link-npc-menu.row.has-hologram"));
        }
        lore.addEmpty();
        lore.add(current ? Strings.text("menu.link-npc-menu.row.here")
                : Strings.text("menu.link-npc-menu.row.link-cta"));

        var builder = MenuStack.of(icon != null ? icon : Material.VILLAGER_SPAWN_EGG).hideFlags()
                .name(MiniText.mm("<title>" + pretty)).lore(lore);
        if (current) {
            builder.glowing();
        }
        return new DecorTileButton(builder.build(), player -> link(player, npc));
    }

    private void link(Player player, Npc npc) {
        if (npc.isRemoved()) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.link-npc-menu.no-longer-here"));
            new LinkNpcMenu(holo).open(player);
            return;
        }
        holo.linkTo(npc);
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, "CLICK", Strings.text("menu.link-npc-menu.link.success",
                "entity", SpawnableEntities.prettyName(npc.getEntityType())));
        new HologramMenu(holo).open(player);
    }

    private ItemStack emptyTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.link-npc-menu.empty.description"));
        Component name = MiniText.mm(Strings.text("menu.link-npc-menu.empty.name"));
        return MenuStack.of(Material.BARRIER, name, lore);
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
