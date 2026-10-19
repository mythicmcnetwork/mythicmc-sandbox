package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LeaderboardsMenu extends ChestMenu {

    private final House house;
    private final MenuList<String> list;

    public LeaderboardsMenu(House house, int page) {
        super(Strings.text("menu.leaderboards-menu.title"));
        this.house = house;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                key -> new StatTileButton(() -> renderKey(key), (p, c) -> new StatLeaderboardMenu(house, key).open(p)));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<String> sortedKeys(House house) {
        List<String> keys = new ArrayList<>(SandboxServices.stats().keys(house));
        keys.sort(String.CASE_INSENSITIVE_ORDER);
        return keys;
    }

    @Override
    protected void registerButtons() {
        list.distribute(sortedKeys(house), this::reg);

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            StatsEditor.BACK.accept(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderKey(String key) {
        List<Map.Entry<UUID, Double>> top = SandboxServices.stats().topPlayers(house, key, 1);
        Component name = MiniText.mm("<#c43fd1>" + key);
        Lore lore = new Lore();
        lore.addEmpty();
        if (top.isEmpty()) {
            lore.add(Strings.text("menu.leaderboards-menu.tile.empty"));
        } else {
            Map.Entry<UUID, Double> first = top.get(0);
            lore.add(Strings.text("menu.leaderboards-menu.tile.leader", "name", nameOf(first.getKey())));
            lore.add(Strings.text("menu.leaderboards-menu.tile.value", "value", StatFormat.format(first.getValue())));
        }
        lore.addEmpty();
        lore.add(Strings.text("menu.leaderboards-menu.tile.cta"));
        return MenuStack.of(StatFormat.icon(key), name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.leaderboards-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    static String nameOf(UUID uuid) {
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
        return online != null ? online.getUsername() : NameCache.nameNow(uuid);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
