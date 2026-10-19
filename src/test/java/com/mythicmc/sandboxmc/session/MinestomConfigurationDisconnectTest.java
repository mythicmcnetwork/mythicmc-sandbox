package com.mythicmc.sandboxmc.session;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.network.ConnectionState;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MinestomConfigurationDisconnectTest {
    final List<Player> players = new ArrayList<>();
    final List<Player> disconnected = new ArrayList<>();
    GlobalEventHandler events;

    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @BeforeEach void observe() {
        events = new GlobalEventHandler();
        events.addListener(PlayerDisconnectEvent.class, event -> disconnected.add(event.getPlayer()));
        MinecraftServer.getGlobalEventHandler().addChild(events);
    }

    @AfterEach void cleanup() {
        MinecraftServer.getGlobalEventHandler().removeChild(events);
        for (Player player : players) {
            player.getPlayerConnection().disconnect();
            player.scheduler().processTick();
        }
    }

    @Test void finishConfigurationWithoutClientAcknowledgmentFiresDisconnectExactlyOnce() throws Exception {
        Player player = player(ConnectionState.PLAY, ConnectionState.CONFIGURATION);
        assertNull(player.getInstance());
        assertFalse(player.isRemoved());
        player.getPlayerConnection().disconnect();
        assertFalse(player.isOnline());
        assertNull(MinecraftServer.getConnectionManager().getPlayer(player.getPlayerConnection()));
        assertEquals(List.of(player), disconnected, "cleanup cannot depend on an unspawned entity ticking");
        player.getPlayerConnection().disconnect();
        player.scheduler().processTick();
        MinecraftServer.getSchedulerManager().processTick();
        assertEquals(List.of(player), disconnected);
    }

    @Test void earlierConfigurationDisconnectRetainsDirectEventBehavior() throws Exception {
        Player player = player(ConnectionState.CONFIGURATION, ConnectionState.CONFIGURATION);
        player.getPlayerConnection().disconnect();
        assertEquals(List.of(player), disconnected);
        player.scheduler().processTick();
        assertEquals(List.of(player), disconnected);
    }

    @Test void acknowledgedPlayStillRemovesOnEntitySchedulerExactlyOnce() throws Exception {
        Player player = player(ConnectionState.PLAY, ConnectionState.PLAY);
        player.getPlayerConnection().disconnect();
        assertTrue(disconnected.isEmpty(), "the acknowledged PLAY teardown thread contract is unchanged");
        MinecraftServer.getSchedulerManager().processTick();
        assertTrue(disconnected.isEmpty());
        player.scheduler().processTick();
        assertEquals(List.of(player), disconnected);
        assertTrue(player.isRemoved());
        player.scheduler().processTick();
        player.getPlayerConnection().disconnect();
        assertEquals(List.of(player), disconnected);
    }

    private Player player(ConnectionState server, ConnectionState client) throws Exception {
        PlayerConnection connection = new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) { }
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress(0); }
        };
        connection.setServerState(server);
        connection.setClientState(client);
        Player player = CompletableFuture.supplyAsync(() -> MinecraftServer.getConnectionManager().createPlayer(
                        connection, new GameProfile(UUID.randomUUID(), "DisconnectTest")), Thread::startVirtualThread)
                .get(5, TimeUnit.SECONDS);
        players.add(player);
        return player;
    }
}
