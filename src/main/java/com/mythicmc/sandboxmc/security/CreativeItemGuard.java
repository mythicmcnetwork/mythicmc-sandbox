package com.mythicmc.sandboxmc.security;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.inventory.CreativeInventoryActionEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minestom applies the creative slot packet verbatim, which is the hole behind Minecraft's "saved
 * hotbars". CreativeInventoryActionEvent fires before the write with a mutable item, so it is
 * sanitised in place (builders shuffling hotbars never notice). The same event covers the drop path
 * (slot -1). Player feedback is throttled (a saved hotbar fires up to nine packets); every rejection
 * is still logged.
 */
public final class CreativeItemGuard {

    private static final Logger LOGGER = LoggerFactory.getLogger(CreativeItemGuard.class);
    private static final long NOTICE_COOLDOWN_MS = 1_000L;

    private final Map<UUID, Long> lastNotice = new ConcurrentHashMap<>();

    private CreativeItemGuard() {
    }

    /** Call once at startup, before anything else touches creative inventories. */
    public static void register(GlobalEventHandler events) {
        CreativeItemGuard guard = new CreativeItemGuard();
        events.addListener(CreativeInventoryActionEvent.class, guard::onCreativeAction);
        events.addListener(PlayerDisconnectEvent.class,
                event -> guard.lastNotice.remove(event.getPlayer().getUuid()));
    }

    private void onCreativeAction(CreativeInventoryActionEvent event) {
        ItemSanitizer.Result result = ItemSanitizer.sanitize(event.getClickedItem());
        if (!result.changed()) {
            return;
        }

        Player player = event.getPlayer();
        LOGGER.warn("Rejected creative item from {} ({}) in slot {}: stripped {}",
                player.getUsername(), player.getUuid(), event.getSlot(), result.removed());

        if (result.item().isAir()) {
            // Cancelling makes Minestom keep and resend the slot's previous item, correcting the
            // client's optimistic view.
            event.setCancelled(true);
        } else {
            event.setClickedItem(result.item());
        }
        notice(player);
    }

    private void notice(Player player) {
        long now = System.currentTimeMillis();
        Long previous = lastNotice.get(player.getUuid());
        if (previous != null && now - previous < NOTICE_COOLDOWN_MS) {
            return;
        }
        lastNotice.put(player.getUuid(), now);
        player.sendMessage(MiniText.mm(Strings.text(player, "security.creative-item-guard.cleaned")));
    }
}
