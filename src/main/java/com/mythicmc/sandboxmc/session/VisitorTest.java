package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.permission.VisitorMode;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;

import java.time.Duration;

/**
 * Drives VisitorMode: entering stashes the build gamemode, flips the flag every gate reads and re-
 * applies house rules via GameRuleService; exiting reverses it. In session (not permission) because
 * the permission package must not depend on GameRuleService.
 */
public final class VisitorTest {

    private static boolean registered = false;

    private VisitorTest() {
    }

    public static boolean toggle(Player player) {
        if (VisitorMode.isActive(player)) {
            exit(player);
            return false;
        }
        enter(player);
        return true;
    }

    private static void enter(Player player) {
        // A preview crosses no world, so the instance-change teardown never fires; drop the build state here.
        BuildMode.leave(player);
        VisitorMode.stashGamemode(player.getUuid(), player.getGameMode());
        VisitorMode.activate(player.getUuid());
        GameRuleService.reapply(player);
        // The toggle crosses no world, so the AddEntityToInstance re-give never fires.
        SandboxHotbar.give(player);
    }

    private static void exit(Player player) {
        // A missing stash (relog edge) leaves the current mode.
        VisitorMode.deactivate(player.getUuid());
        GameMode previous = VisitorMode.takeStashedGamemode(player.getUuid());
        if (previous != null) {
            player.setGameMode(previous);
        }
        GameRuleService.reapply(player);
        SandboxHotbar.give(player);
    }

    /**
     * Call before PlayerProfiles.register so the disconnect restore runs first and the build gamemode
     * is what gets persisted.
     */
    public static void register(GlobalEventHandler events) {
        if (registered) {
            return;
        }
        registered = true;

        // Restore the build gamemode before the profile save can persist the guest one.
        events.addListener(PlayerDisconnectEvent.class, event -> {
            Player player = event.getPlayer();
            GameMode previous = VisitorMode.takeStashedGamemode(player.getUuid());
            if (previous != null) {
                player.setGameMode(previous);
            }
            VisitorMode.disable(player.getUuid());
        });

        // The action bar fades after ~3s.
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!VisitorMode.anyActive()) {
                return;
            }
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (VisitorMode.isActive(player)) {
                    player.sendActionBar(Msg.plain(Msg.WARN, Strings.text(player, "session.visitor-test.actionbar")));
                }
            }
        }).repeat(Duration.ofSeconds(1)).schedule();
    }
}
