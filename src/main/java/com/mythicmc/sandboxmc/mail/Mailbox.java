package com.mythicmc.sandboxmc.mail;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerSpawnEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A tiny player-to-player message drop. {@link #send} delivers to an online recipient, otherwise queues the line and {@link #register} flushes it on their next spawn. Pending mail is one persisted {@code uuid -> lines} JSON map. Delivery is single-server.
 */
public final class Mailbox {

    private static final Logger LOGGER = LoggerFactory.getLogger(Mailbox.class);
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, List<String>>>() {}.getType();

    private final Path file;
    private final Map<UUID, List<String>> pending = new ConcurrentHashMap<>();

    public Mailbox(Path file) {
        this.file = file;
        load();
    }

    public void register(GlobalEventHandler events) {
        events.addListener(PlayerSpawnEvent.class, event -> {
            if (event.isFirstSpawn()) {
                deliverPending(event.getPlayer());
            }
        });
    }

    /**
     * Delivered now if the recipient is online here, otherwise queued for their next spawn. Call on the tick.
     */
    public void send(UUID to, String fromName, String text) {
        // fromName and text are player-authored: escape MiniMessage tags so they aren't parsed.
        String line = Strings.text("mail.mailbox.send.line", "from", MiniText.escape(fromName),
                "text", MiniText.escape(text));
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(to);
        if (online != null) {
            Msg.info(online, line);
            return;
        }
        pending.computeIfAbsent(to, k -> new ArrayList<>()).add(line);
        save();
    }

    private void deliverPending(Player player) {
        List<String> lines = pending.remove(player.getUuid());
        if (lines == null || lines.isEmpty()) {
            return;
        }
        save();
        show(player, lines);
    }

    private static void show(Player player, List<String> lines) {
        Msg.info(player, Strings.text(lines.size() == 1
                ? "mail.mailbox.deliver-pending.one" : "mail.mailbox.deliver-pending.many",
                "count", lines.size()));
        for (String line : lines) {
            Msg.line(player, Strings.text("mail.mailbox.deliver-pending.line", "line", line));
        }
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Map<String, List<String>> raw = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (raw != null) {
                raw.forEach((id, lines) -> {
                    if (lines != null && !lines.isEmpty()) {
                        try {
                            pending.put(UUID.fromString(id), new ArrayList<>(lines));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read mail from {}: {}", file, e.getMessage());
        }
    }

    public void flush() {
        save();
    }

    private synchronized void save() {
        Map<String, List<String>> raw = new java.util.HashMap<>();
        pending.forEach((id, lines) -> raw.put(id.toString(), new ArrayList<>(lines)));
        try {
            Files.createDirectories(file.getParent());
            com.mythicmc.sandboxmc.util.AtomicWrite.writeString(file, GSON.toJson(raw, MAP_TYPE));
        } catch (IOException e) {
            LOGGER.error("Failed to write mail to {}: {}", file, e.getMessage());
        }
    }
}
