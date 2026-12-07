package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

/** Heads render the default skin until the real one resolves off the tick, then swap in place. */
public final class StatLeaderboardMenu extends ChestMenu {

    private static final int TOP_N = 20;

    private final House house;
    private final String key;

    public StatLeaderboardMenu(House house, String key) {
        super(Strings.text("menu.stat-leaderboard-menu.title", "key", key));
        this.house = house;
        this.key = key;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        List<Map.Entry<UUID, Double>> top = SandboxServices.stats().topPlayers(house, key, TOP_N);
        if (top.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.PAPER)
                    .name(MiniText.mm(Strings.text("menu.stat-leaderboard-menu.empty.title")))
                    .lore(MiniText.wrap(Strings.text("menu.stat-leaderboard-menu.empty.lore", "key", key)))));
        } else {
            int[] rank = {0};
            ChestLayouts.INSIDE.distribute(top, (slot, entry) -> {
                int place = ++rank[0];
                reg(slot, new TileButton(viewer -> head(viewer, slot, place, entry), (p, c) -> {
                }));
            });
        }

        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.stat-leaderboard-menu.back")),
                p -> new StatsEditor(house, new StatsEditor.Mode.Leaderboards()).display(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private ItemStack head(Player viewer, int slot, int rank, Map.Entry<UUID, Double> entry) {
        String name = StatsEditor.nameOf(entry.getKey());
        PlayerSkin cached = SandboxServices.skins().cached(name);
        // "..." is a name not resolved yet; a reopen will both name and skin it.
        if (cached == null && !name.isBlank() && !name.equals("...")) {
            UUID viewerId = viewer.getUuid();
            SandboxServices.skins().resolve(name, skin -> {
                if (skin != null) {
                    MinecraftServer.getSchedulerManager().scheduleNextTick(() -> swapIn(viewerId, slot, head(name, rank, entry, skin)));
                }
            });
        }
        return head(name, rank, entry, cached);
    }

    private void swapIn(UUID viewerId, int slot, ItemStack item) {
        Player viewer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(viewerId);
        ChestMenuInv inv = viewer == null ? null : ChestMenuInv.get(viewer);
        if (inv != null && inv.getMenu() == this) {
            inv.setItemStack(slot, item);
        }
    }

    private static ItemStack head(String name, int rank, Map.Entry<UUID, Double> entry, PlayerSkin skin) {
        String color = switch (rank) {
            case 1 -> "#fcca56";
            case 2 -> "#d8d8d8";
            case 3 -> "#cd7f32";
            default -> "gray";
        };
        String title = "<" + color + ">#" + rank + " <white>" + name;
        Lore lore = MenuBar.lines("", Strings.text("menu.stat-rank-head-button.value", "value",
                StatFormat.format(entry.getValue())));
        if (skin == null) {
            return MenuBar.tile(Material.PLAYER_HEAD, title, lore);
        }
        return MenuStack.ofHead(new ResolvableProfile(skin)).hideFlags().name(MiniText.mm(title)).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
