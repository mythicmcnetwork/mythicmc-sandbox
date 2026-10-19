package com.mythicmc.sandboxmc.build.storage.enderchest;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.cooldown.impl.TickCooldown;
import com.mythicmc.sandboxmc.security.ItemSanitizer;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.nbt.TagStringIO;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Per-player Build Mode ender chest in data/players/enderchests.json. Items round-trip as SNBT and are re-
 * sanitized on load.
 */
public class EnderChestStorage {

    private static final Logger LOGGER = LoggerFactory.getLogger(EnderChestStorage.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STORED_TYPE = new TypeToken<HashMap<String, List<Stored>>>() {}.getType();

    private static final class Stored {
        String id;
        long createdAt;
        String snbt;
    }

    private static final Map<UUID, Map<UUID, EnderChestItem>> STORE = new ConcurrentHashMap<>();
    // Backing file set by init(); null means in-memory only.
    private static volatile Path file;
    private static final Object WRITE_LOCK = new Object();

    private final BuildPlayer player;
    private final Map<UUID, EnderChestItem> items;
    private Set<ItemStack> itemStacks;

    private final TickCooldown actionCooldown = new TickCooldown(2);

    public static final int ITEMS_LIMIT = 128;

    public static void init(Path backingFile) {
        file = backingFile;
        if (backingFile == null || !Files.isRegularFile(backingFile)) {
            return;
        }
        try {
            Map<String, List<Stored>> loaded = GSON.fromJson(Files.readString(backingFile), STORED_TYPE);
            if (loaded == null) {
                return;
            }
            loaded.forEach((playerKey, stored) -> {
                UUID playerId = parseUuid(playerKey);
                if (playerId == null || stored == null) {
                    return;
                }
                Map<UUID, EnderChestItem> chest = STORE.computeIfAbsent(playerId, _ -> new ConcurrentHashMap<>());
                for (Stored s : stored) {
                    EnderChestItem item = readItem(playerId, s);
                    if (item != null) {
                        chest.put(item.getId(), item);
                    }
                }
            });
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.error("Failed to load ender chests from {}: {}", backingFile, e.getMessage());
        }
    }

    public static void saveAll() {
        Path target = file;
        if (target == null) {
            return; // in-memory only (harness / no init)
        }
        Map<String, List<Stored>> out = new HashMap<>();
        STORE.forEach((playerId, chest) -> {
            List<Stored> stored = new ArrayList<>(chest.size());
            for (EnderChestItem item : chest.values()) {
                Stored s = writeItem(item);
                if (s != null) {
                    stored.add(s);
                }
            }
            if (!stored.isEmpty()) {
                out.put(playerId.toString(), stored);
            }
        });
        synchronized (WRITE_LOCK) {
            try {
                Path parent = target.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                AtomicWrite.writeString(target, GSON.toJson(out, STORED_TYPE));
            } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
                LOGGER.error("Failed to save ender chests to {}: {}", target, e.getMessage());
            }
        }
    }

    private static EnderChestItem readItem(UUID playerId, Stored s) {
        if (s == null || s.snbt == null || s.id == null) {
            return null;
        }
        try {
            ItemStack raw = ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(s.snbt));
            ItemSanitizer.Result result = ItemSanitizer.sanitize(raw);
            if (result.changed()) {
                LOGGER.warn("Cleaned illegal saved ender chest item for {}: stripped {}",
                        playerId, result.removed());
            }
            if (result.item().isAir()) {
                return null;
            }
            return new EnderChestItem(parseUuid(s.id), playerId, result.item(), s.createdAt);
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.warn("Skipping unreadable ender chest item for {}: {}", playerId, e.getMessage());
            return null;
        }
    }

    private static Stored writeItem(EnderChestItem item) {
        try {
            Stored s = new Stored();
            s.id = item.getId().toString();
            s.createdAt = item.getCreationTimestamp();
            s.snbt = TagStringIO.tagStringIO().asString(item.getItemStack().toItemNBT());
            return s;
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.warn("Could not serialise ender chest item {}: {}", item.getId(), e.getMessage());
            return null;
        }
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            AtomicWrite.failIfStrict(e);
            return null;
        }
    }

    public EnderChestStorage(BuildPlayer player) {
        this.player = player;
        this.items = STORE.computeIfAbsent(player.getUuid(), _ -> new ConcurrentHashMap<>());
        this.itemStacks = items.values().stream().map(EnderChestItem::getItemStack).collect(Collectors.toSet());
    }

    public Collection<EnderChestItem> getItems() {
        return Collections.unmodifiableCollection(items.values());
    }

    // returns true if can continue
    public boolean checkActionCooldown() {
        if (!actionCooldown.cooldownIfPossible()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.storage.enderchest.ender-chest-storage.cooldown.title"),
                    MiniText.mm(Strings.text("build.storage.enderchest.ender-chest-storage.cooldown.body")));
            return false;
        }
        return true;
    }

    public boolean hasItemStack(ItemStack itemStack) {
        return itemStacks.contains(EnderChestItem.sanitizeStack(itemStack));
    }

    public void save(EnderChestItem item) {
        itemStacks.add(item.getItemStack());
        items.put(item.getId(), item);
    }

    public void delete(EnderChestItem item) {
        EnderChestItem removed = items.remove(item.getId());
        if (removed == null) {
            return;
        }
        this.itemStacks = items.values().stream().map(EnderChestItem::getItemStack).collect(Collectors.toSet());
    }
}
