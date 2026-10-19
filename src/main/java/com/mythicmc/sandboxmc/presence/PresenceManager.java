package com.mythicmc.sandboxmc.presence;

import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.scoreboard.Board;
import com.mythicmc.sandboxmc.tab.TabList;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;

import java.time.Duration;

/**
 * Keeps what each player sees current: tab list, scoreboard and the live online count.
 */
public final class PresenceManager {

    private final TabList tab;
    private final Board board;

    public PresenceManager(Board board) {
        this.tab = new TabList();
        this.board = board;
    }

    public void register(GlobalEventHandler events) {
        PresenceUpdateBatch<Player> updates = new PresenceUpdateBatch<>(
                task -> MinecraftServer.getSchedulerManager().scheduleNextTick(task),
                () -> MinecraftServer.getConnectionManager().getOnlinePlayers(),
                player -> player.isOnline()
                        && MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(player.getUuid()) == player,
                (player, flags) -> {
                    if ((flags & PresenceUpdateBatch.TAB) != 0) tab.refresh(player);
                    else if ((flags & PresenceUpdateBatch.HEADER) != 0) tab.refreshHeaderFooter(player);
                    if ((flags & PresenceUpdateBatch.BOARD) != 0) board.refresh(player);
                });
        MinecraftServer.getSchedulerManager().buildShutdownTask(updates::close);
        events.addListener(PlayerSpawnEvent.class, event -> {
            if (!event.isFirstSpawn()) {
                return;
            }
            Player player = event.getPlayer();
            tab.add(player);
            board.add(player);
            // Joining together needs one global count refresh, not one per joining player.
            updates.requestAll();
        });

        events.addListener(PlayerDisconnectEvent.class, event -> {
            Player player = event.getPlayer();
            board.remove(player);
            AdminMode.disable(player.getUuid());
            updates.requestAll();
        });

        // Context lines in the tab are instance-aware: update on a sandbox/world switch instead of waiting for the timer.
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                updates.request(player, PresenceUpdateBatch.TAB);
            }
        });

        MinecraftServer.getSchedulerManager().buildTask(updates::requestAll)
                .repeat(Duration.ofSeconds(3)).schedule();
    }
}
