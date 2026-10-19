package com.mythicmc.sandboxmc.chat;

import com.mythicmc.sandboxmc.core.chat.SpamGuard;
import com.mythicmc.sandboxmc.core.input.Surface;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerChatEvent;
import net.minestom.server.instance.Instance;
import org.slf4j.LoggerFactory;

/**
 * Formats chat as a gray name and a white message. Chat is per-house: recipients are trimmed to the sender's instance.
 */
public final class ChatFormatter {

    // Chat spam gate (rate and repeats), tuned by the SPAM_* environment.
    private final SpamGuard spam = SpamGuard.fromEnv(LoggerFactory.getLogger(ChatFormatter.class));

    public void register(GlobalEventHandler events) {
        events.addListener(net.minestom.server.event.player.PlayerDisconnectEvent.class,
                event -> spam.forget(event.getPlayer().getUuid()));
        events.addListener(PlayerChatEvent.class, event -> {
            Player player = event.getPlayer();
            // Same wordlists as signs and anvils, so house chat cannot carry what a sign can't.
            if (TextFilter.blocks(event.getRawMessage())) {
                event.setCancelled(true);
                Msg.cant(player, Strings.text(player, "moderation.text-filter.chat-blocked"));
                return;
            }
            SpamGuard.Verdict flood = spam.check(player.getUuid(), event.getRawMessage(), Surface.CHAT);
            if (flood.enforced()) {
                event.setCancelled(true);
                if (flood.notice()) {
                    Msg.cant(player, Strings.text(player, "moderation.text-filter.chat-slow-down",
                            "seconds", Math.max(1, (int) Math.ceil(flood.retryAfterSeconds()))));
                }
                return;
            }
            Component formatted = Component.text()
                    .append(Component.text(player.getUsername(), NamedTextColor.GRAY))
                    .append(Component.text(": ", NamedTextColor.WHITE))
                    .append(Component.text(event.getRawMessage(), NamedTextColor.WHITE))
                    .build();
            event.setFormattedMessage(formatted);
            Instance instance = player.getInstance();
            event.getRecipients().removeIf(recipient -> recipient.getInstance() != instance);
        });
    }
}
