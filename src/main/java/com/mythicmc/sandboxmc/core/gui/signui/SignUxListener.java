package com.mythicmc.sandboxmc.core.gui.signui;

import net.minestom.server.entity.Player;
import net.minestom.server.listener.EditSignListener;
import net.minestom.server.listener.manager.PacketPlayListenerConsumer;
import net.minestom.server.network.packet.client.play.ClientUpdateSignPacket;

/**
 * Replaces Minestom's sign packet handler, which would silently break any other virtual sign: its
 * packet lands here instead. So a packet that is not a {@link SignUX} prompt goes to the host's own
 * sign system ({@link #setFallback}) and then to Minestom's native path (PlayerEditSignEvent).
 */
public class SignUxListener implements PacketPlayListenerConsumer<ClientUpdateSignPacket> {

    /** Returns true when it owned and handled the packet. */
    @FunctionalInterface
    public interface Fallback {
        boolean handle(Player player, ClientUpdateSignPacket packet);
    }

    private static volatile Fallback fallback = (player, packet) -> false;

    public static void setFallback(Fallback fallback) {
        SignUxListener.fallback = fallback;
    }

    @Override
    public void accept(ClientUpdateSignPacket packet, Player player) {
        SignUX.Pending pending = SignUX.takePending(player.getUuid(), packet);
        if (pending != null) {
            SignUX.consume(player, pending, packet);
        } else if (!fallback.handle(player, packet)) {
            EditSignListener.listener(packet, player);
        }
    }
}
