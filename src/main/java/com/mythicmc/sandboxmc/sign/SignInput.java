package com.mythicmc.sandboxmc.sign;

import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerEditSignEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockEntityType;
import net.minestom.server.network.packet.client.play.ClientUpdateSignPacket;
import net.minestom.server.network.packet.server.play.BlockChangePacket;
import net.minestom.server.network.packet.server.play.BlockEntityDataPacket;
import net.minestom.server.network.packet.server.play.OpenSignEditorPacket;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Reusable sign-based text input: opens the vanilla sign editor and calls back with the top line.
 * The sign is virtual: block-change, prefilled text and open-editor packets go straight down the one player's connection (in order), so the real world is never touched and nothing races the chunk system or leaks a scaffold sign. On finish the real block is sent back to re-sync.
 */
public final class SignInput {

    private record Pending(Instance instance, BlockVec pos, Block original, List<String> promptLines,
                           Consumer<String> callback) {
    }

    private static final Block SIGN = Block.fromKey("minecraft:oak_sign");
    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerEditSignEvent.class, event -> {
            UUID playerId = event.getPlayer().getUuid();
            Pending pending = PENDING.get(playerId);
            if (pending == null
                    || pending.instance() != event.getInstance()
                    || !pending.pos().sameBlock(event.getBlockPosition())) {
                // A real placed sign: Minestom never stores the typed text, so PlacedSigns stores, gates and filters it.
                PlacedSigns.onEdit(event);
                return;
            }
            if (!PENDING.remove(playerId, pending)) {
                return;
            }
            event.getPlayer().sendPacket(new BlockChangePacket(pending.pos(), pending.original()));
            List<String> lines = event.getLines();
            String input = lines.isEmpty() ? "" : lines.get(0).trim();
            Player player = event.getPlayer();
            // Next tick, clear of the closing sign screen.
            player.scheduler().scheduleNextTick(() -> {
                // Blocked text never reaches the caller: warn and re-open the sign.
                if (TextFilter.rejectIfBlocked(player, input)) {
                    open(player, pending.promptLines(), pending.callback());
                } else {
                    pending.callback().accept(input);
                }
            });
        });
        // A mid-edit disconnect never fires completion; drop the pending entry or the map leaks.
        MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class,
                event -> PENDING.remove(event.getPlayer().getUuid()));
    }

    /**
     * Completes a pending virtual sign from the client's sign-update packet. The Kloon SignUX handler replaced Minestom's default sign listener, so it calls this when the sign is not a SignUX prompt. Returns true when the sign was ours.
     */
    public static boolean handle(Player player, ClientUpdateSignPacket packet) {
        UUID playerId = player.getUuid();
        Pending pending = PENDING.get(playerId);
        if (pending == null
                || pending.instance() != player.getInstance()
                || !pending.pos().sameBlock(packet.blockPosition())
                || !packet.isFrontText()) {
            return false;
        }
        if (!PENDING.remove(playerId, pending)) {
            return false;
        }
        player.sendPacket(new BlockChangePacket(pending.pos(), pending.original()));
        List<String> lines = packet.lines();
        String input = lines.isEmpty() ? "" : lines.get(0).trim();
        player.scheduler().scheduleNextTick(() -> {
            if (TextFilter.rejectIfBlocked(player, input)) {
                open(player, pending.promptLines(), pending.callback());
            } else {
                pending.callback().accept(input);
            }
        });
        return true;
    }

    public static void open(Player player, Consumer<String> onComplete) {
        open(player, Strings.lines(player, "sign.sign-input.search-prompt"), onComplete);
    }

    /**
     * Pre-filled with {@code promptLines} (up to 4); the callback receives the trimmed top line.
     */
    public static void open(Player player, List<String> promptLines, Consumer<String> onComplete) {
        Instance instance = player.getInstance();
        if (instance == null) {
            return;
        }
        // Put the sign a couple of blocks above the player: the client briefly predicts the sign block after the editor closes, which flashes at eye level. It must stay near them, since the client ignores sign editors in far or unpopulated chunk sections, so keep X/Z and clamp Y to the top build layer.
        int topY = instance.getCachedDimensionType().maxY() - 1;
        int signY = Math.min(player.getPosition().blockY() + 2, topY);
        BlockVec pos = new BlockVec(player.getPosition().blockX(), signY, player.getPosition().blockZ());
        Block original = instance.getBlock(pos);
        PENDING.put(player.getUuid(), new Pending(instance, pos, original, promptLines, onComplete));
        player.sendPacket(new BlockChangePacket(pos, SIGN));
        player.sendPacket(new BlockEntityDataPacket(pos, BlockEntityType.SIGN, signNbt(promptLines)));
        player.sendPacket(new OpenSignEditorPacket(pos, true));
    }

    private static CompoundBinaryTag signNbt(List<String> lines) {
        // Entries must be NBT-encoded compounds, not JSON strings: on 1.21.5+ the client renders a raw string verbatim.
        ListBinaryTag.Builder<CompoundBinaryTag> messages = ListBinaryTag.builder(BinaryTagTypes.COMPOUND);
        for (int i = 0; i < 4; i++) {
            String text = i < lines.size() ? lines.get(i) : "";
            CompoundBinaryTag.Builder line = CompoundBinaryTag.builder().putString("text", text);
            if (!text.isEmpty()) {
                line.putString("color", "dark_gray");
            }
            messages.add(line.build());
        }
        CompoundBinaryTag frontText = CompoundBinaryTag.builder()
                .putString("color", "black")
                .putByte("has_glowing_text", (byte) 0)
                .put("messages", messages.build())
                .build();
        return CompoundBinaryTag.builder()
                .putByte("is_waxed", (byte) 0)
                .put("front_text", frontText)
                .build();
    }

    private SignInput() {
    }
}
