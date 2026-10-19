package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

import java.util.UUID;

/** Renders the default skin until the real one resolves off the tick, then swaps in place. */
final class StatRankHeadButton implements ChestButton {

    private final ChestMenu parent;
    private final int slot;
    private final UUID uuid;
    private final double value;
    private final int rank;
    private final Skins skins;

    StatRankHeadButton(ChestMenu parent, int slot, UUID uuid, double value, int rank, Skins skins) {
        this.parent = parent;
        this.slot = slot;
        this.uuid = uuid;
        this.value = value;
        this.rank = rank;
        this.skins = skins;
    }

    @Override
    public ItemStack renderButton(Player player) {
        String name = LeaderboardsMenu.nameOf(uuid);
        PlayerSkin cached = skins.cached(name);
        if (cached == null) {
            resolveLater(player, name);
        }
        return head(name, cached);
    }

    private void resolveLater(Player viewer, String name) {
        if (name == null || name.isBlank() || name.equals("...")) {
            return; // name not resolved yet, a reopen will both name and skin it
        }
        UUID viewerId = viewer.getUuid();
        skins.resolve(name, skin -> {
            if (skin == null) {
                return;
            }
            MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                Player playerNow = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(viewerId);
                if (playerNow == null) {
                    return;
                }
                ChestMenuInv inv = ChestMenuInv.get(playerNow);
                if (inv == null || inv.getMenu() != parent) {
                    return;
                }
                inv.setItemStack(slot, head(name, skin));
            });
        });
    }

    private ItemStack head(String name, PlayerSkin skin) {
        Component title = MiniText.mm(rankLabel(rank) + " <white>" + name);
        Lore lore = new Lore();
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-rank-head-button.value", "value", StatFormat.format(value)));
        if (skin == null) {
            return MenuStack.of(Material.PLAYER_HEAD, title, lore);
        }
        return MenuStack.ofHead(new ResolvableProfile(skin)).hideFlags().name(title).lore(lore).build();
    }

    private static String rankLabel(int rank) {
        String color = switch (rank) {
            case 1 -> "#fcca56";
            case 2 -> "#d8d8d8";
            case 3 -> "#cd7f32";
            default -> "gray";
        };
        return "<" + color + ">#" + rank;
    }
}
