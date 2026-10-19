package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class StatLeaderboardMenu extends ChestMenu {

    private static final int TOP_N = 20;

    public record Ranked(UUID uuid, double value) {
    }

    private final House house;
    private final String key;
    private final Skins skins;

    public StatLeaderboardMenu(House house, String key) {
        super(Strings.text("menu.stat-leaderboard-menu.title", "key", key));
        this.house = house;
        this.key = key;
        this.skins = SandboxServices.skins();
    }

    public void open(Player player) {
        display(player);
    }

    private static List<Ranked> ranked(House house, String key) {
        List<Map.Entry<UUID, Double>> top = SandboxServices.stats().topPlayers(house, key, TOP_N);
        List<Ranked> out = new ArrayList<>(top.size());
        for (Map.Entry<UUID, Double> e : top) {
            out.add(new Ranked(e.getKey(), e.getValue()));
        }
        return out;
    }

    @Override
    protected void registerButtons() {
        List<Ranked> ranked = ranked(house, key);
        if (ranked.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.PAPER)
                    .name(MiniText.mm(Strings.text("menu.stat-leaderboard-menu.empty.title")))
                    .lore(MiniText.wrap(Strings.text("menu.stat-leaderboard-menu.empty.lore", "key", key)))));
        } else {
            int[] rank = {0};
            ChestLayouts.INSIDE.distribute(ranked, (slot, entry) ->
                    reg(slot, new StatRankHeadButton(this, slot, entry.uuid(), entry.value(), ++rank[0], skins)));
        }

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            new LeaderboardsMenu(house, 0).open(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.stat-leaderboard-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
