package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.tab.HouseTab;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Moderation vanish: invisible as an entity (updateViewableRule denies every viewer), hidden from
 * other tab lists (HouseTab reads isVanished), no trail particles to others. State is a concurrent
 * static UUID set (command, tab and particle threads); not persisted on purpose, a relog drops vanish.
 * The /vanish ownership guard lives in the command.
 */
public final class Vanish {

    private static final Set<UUID> vanished = ConcurrentHashMap.newKeySet();

    private Vanish() {
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(PlayerDisconnectEvent.class, event -> vanished.remove(event.getPlayer().getUuid()));

        // The action bar fades after ~3s.
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (vanished.isEmpty()) {
                return;
            }
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (vanished.contains(player.getUuid())) {
                    player.sendActionBar(Msg.plain(Msg.INFO, Strings.text(player, "session.vanish.actionbar")));
                }
            }
        }).repeat(Duration.ofSeconds(1)).schedule();
    }

    public static boolean isVanished(UUID player) {
        return vanished.contains(player);
    }

    public static boolean toggle(Player player) {
        boolean now = !isVanished(player.getUuid());
        setVanished(player, now);
        return now;
    }

    public static void setVanished(Player player, boolean vanish) {
        if (vanish) {
            vanished.add(player.getUuid());
            player.updateViewableRule(viewer -> false);
        } else {
            vanished.remove(player.getUuid());
            player.updateViewableRule(viewer -> true);
        }
        HouseTab.recompute(player);
    }
}
