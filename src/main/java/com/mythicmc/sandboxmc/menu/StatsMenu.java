package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class StatsMenu extends ChestMenu {

    private final House house;
    private final UUID viewer;
    private final boolean owner;
    private final MenuList<String> list;

    public StatsMenu(House house, UUID viewer, int page) {
        super(Strings.text("menu.stats-menu.title"));
        this.house = house;
        this.viewer = viewer;
        Player viewerPlayer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(viewer);
        this.owner = viewerPlayer != null ? Access.can(viewerPlayer, Capability.SCRIPTING)
                : SandboxServices.canManage(viewer, house);
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                key -> new StatTileButton(() -> renderStat(key), (p, c) -> onStatClick(p, key)));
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

        if (owner) {
            reg(size.minus(2), new StatTileButton(this::renderManage, (p, c) -> {
                new StatManageMenu(house, 0).open(p);
            }));
        }

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            StatsEditor.BACK.accept(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderStat(String key) {
        StatService stats = SandboxServices.stats();
        String global = StatFormat.format(stats.getGlobal(house, key, 0));
        String mine = StatFormat.format(stats.get(viewer, house, key, 0));

        Component name = MiniText.mm("<#c43fd1>" + key);
        Lore lore = new Lore();
        lore.addEmpty();
        lore.add(Strings.text("menu.stats-menu.stat.total", "value", global));
        lore.add(Strings.text("menu.stats-menu.stat.mine", "value", mine));
        if (owner) {
            lore.addEmpty();
            lore.add(Strings.text("menu.stats-menu.stat.click"));
        }
        return MenuStack.of(StatFormat.icon(key), name, lore);
    }

    private void onStatClick(Player player, String key) {
        if (owner) {
            new StatEditMenu(house, key).open(player);
        } else {
        }
    }

    private ItemStack renderManage() {
        Component name = MiniText.mm(Strings.text("menu.stats-menu.manage.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.stats-menu.manage.lore"));
        lore.addEmpty();
        lore.add(Strings.text("menu.stats-menu.manage.click"));
        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.stats-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
