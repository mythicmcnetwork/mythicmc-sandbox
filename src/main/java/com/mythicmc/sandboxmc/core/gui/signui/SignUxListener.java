package com.mythicmc.sandboxmc.core.gui.signui;


import com.mythicmc.sandboxmc.core.auth.Names;
import net.minestom.server.entity.Player;
import net.minestom.server.listener.manager.PacketPlayListenerConsumer;
import net.minestom.server.network.packet.client.play.ClientUpdateSignPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class SignUxListener implements PacketPlayListenerConsumer<ClientUpdateSignPacket> {
    private static final Logger LOG = LoggerFactory.getLogger(SignUxListener.class);

    /**
     * A second virtual-sign system on the host, offered the packets this one does not own.
     *
     * <p>Installing this listener replaces Minestom's default sign packet handler, which silently
     * breaks any other virtual sign the server runs: its editor never clears and its callback never
     * fires, because the packet it was waiting for now lands here instead. A host with its own sign
     * system plugs it in through {@link #setFallback} and gets first refusal on every packet that is
     * not a {@link SignUX} prompt.</p>
     *
     * <p>Return true when this system owned the packet and has handled it, false to let it carry on
     * to Minestom's native placed-sign path.</p>
     */
    @FunctionalInterface
    public interface Fallback {
        boolean handle(Player player, ClientUpdateSignPacket packet);
    }

    private static volatile Fallback fallback;

    /** Install the host's own virtual-sign system; null removes it. */
    public static void setFallback(Fallback fallback) {
        SignUxListener.fallback = fallback;
    }

    @Override
    public void accept(ClientUpdateSignPacket packet, Player player) {
        SignUX signUX = SignUX.takePending(player.getUuid(), packet);
        if (signUX == null) {
            // Not a SignUX prompt. Offer it to the host's own sign system first, then preserve
            // Minestom's native placed-sign behavior (including PlayerEditSignEvent, which is where
            // a host's own sign systems and moderation hang), because this listener replaced the
            // default sign packet handler.
            Fallback installed = fallback;
            if (installed != null) {
                try {
                    if (installed.handle(player, packet)) {
                        return;
                    }
                } catch (Throwable t) {
                    LOG.error("Error in sign packet fallback for {}", Names.real(player), t);
                }
            }
            net.minestom.server.listener.EditSignListener.listener(packet, player);
            return;
        }

        signUX.consume(packet);
    }
}
