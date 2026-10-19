package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.Instance;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CinematicLifecycleTest {
    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException ignored) { }
    }
    static class Fixture {
        final Instance origin = MinecraftServer.getInstanceManager().createInstanceContainer();
        final Instance destination = MinecraftServer.getInstanceManager().createInstanceContainer();
        final ScopeTestPlayer player = new ScopeTestPlayer(origin);
        final GlobalEventHandler events = new GlobalEventHandler();
        Fixture() throws Exception {
            CinematicPlayback.register(events);
            player.setGameMode(GameMode.CREATIVE);
            Class<?> type = Class.forName(CinematicPlayback.class.getName() + "$Session");
            var constructor = type.getDeclaredConstructors()[0]; constructor.setAccessible(true);
            Object session = constructor.newInstance(player, origin, List.of(CinematicPoint.of(new Pos(10, 20, 30))));
            var field = CinematicPlayback.class.getDeclaredField("ACTIVE"); field.setAccessible(true);
            @SuppressWarnings("unchecked") Map<UUID, Object> active = (Map<UUID, Object>) field.get(null);
            active.put(player.getUuid(), session);
            player.setGameMode(GameMode.SPECTATOR);
        }
    }
    @Test void explicitStopRestoresOriginalModeAndPositionOnce() throws Exception {
        Fixture f = new Fixture(); CinematicPlayback.stop(f.player);
        assertEquals(GameMode.CREATIVE, f.player.getGameMode()); assertEquals(Pos.ZERO, f.player.teleported);
        f.player.teleported = null; CinematicPlayback.stop(f.player); assertNull(f.player.teleported);
    }
    @Test void departureRestoresModeBeforeDestinationSnapshotWithoutTeleporting() throws Exception {
        Fixture f = new Fixture(); f.events.call(new RemoveEntityFromInstanceEvent(f.origin, f.player));
        assertEquals(GameMode.CREATIVE, f.player.getGameMode()); assertNull(f.player.teleported);
        f.player.world = f.destination; f.player.setGameMode(GameMode.ADVENTURE);
        CinematicPlayback.stop(f.player);
        assertEquals(GameMode.ADVENTURE, f.player.getGameMode()); assertNull(f.player.teleported);
    }
    @Test void lateCleanupDoesNotOverwriteDestinationState() throws Exception {
        Fixture f = new Fixture(); f.player.world = f.destination; f.player.setGameMode(GameMode.ADVENTURE);
        CinematicPlayback.stop(f.player);
        assertEquals(GameMode.ADVENTURE, f.player.getGameMode()); assertNull(f.player.teleported);
    }
    @Test void instanceChangeSeesOriginalModeAndCancelledChangeKeepsPlayback() throws Exception {
        Fixture f = new Fixture();
        f.events.addListener(AddEntityToInstanceEvent.class, event ->
                assertEquals(GameMode.CREATIVE, CinematicPlayback.modeOutsidePlayback(f.player)));
        AddEntityToInstanceEvent attempt = new AddEntityToInstanceEvent(f.destination, f.player);
        f.events.call(attempt); attempt.setCancelled(true);
        assertEquals(GameMode.SPECTATOR, f.player.getGameMode());
        CinematicPlayback.stop(f.player);
        assertEquals(GameMode.CREATIVE, f.player.getGameMode());
    }
    @Test void disconnectRestoresBeforeLaterPersistenceListeners() throws Exception {
        Fixture f = new Fixture();
        f.events.addListener(PlayerDisconnectEvent.class, event -> assertEquals(GameMode.CREATIVE, event.getPlayer().getGameMode()));
        f.events.call(new PlayerDisconnectEvent(f.player)); assertEquals(Pos.ZERO, f.player.teleported);
    }
}
