package com.mythicmc.sandboxmc.support;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Registry-only player for lifecycle tests: no sockets, server start, or real teleports. */
public final class ScopeTestPlayer extends Player {
    public Instance world;
    public Pos teleported;
    public ScopeTestPlayer(Instance world) {
        super(new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) { }
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress(0); }
        }, new GameProfile(UUID.randomUUID(), "ScopeTest"));
        this.world = world;
    }
    @Override public Instance getInstance() { return world; }
    @Override public CompletableFuture<Void> teleport(Pos pos, long[] chunks, int flags) {
        teleported = pos;
        return CompletableFuture.completedFuture(null);
    }
}
