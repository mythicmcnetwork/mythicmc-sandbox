package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.input.PlayerInput;
import com.mythicmc.sandboxmc.core.input.Surface;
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
import net.minestom.server.network.packet.server.play.BlockChangePacket;
import net.minestom.server.network.packet.server.play.BlockEntityDataPacket;
import net.minestom.server.network.packet.server.play.OpenSignEditorPacket;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * A sign text prompt, the Minestom port of anubis-gui's SignPrompt. Opens an oak sign in front
 * of the player and hands back what they typed. It drives the vanilla sign editor directly with a
 * virtual sign that only ever exists on the one player's client (nothing touches the real world,
 * so nothing can race the chunk system or leak a scaffolding sign to other players).
 *
 * <p>Fixed layout, the project convention: the sign is always oak,
 * the top two lines are the input the player types, and the bottom two lines are the label that
 * tells them what to enter. A search opens with the label "Enter your Query".</p>
 *
 * <p>The completion listener registers itself lazily on the first {@link #open}, so callers just
 * call it.</p>
 *
 * <pre>{@code
 * SignPrompt.openQuery(player, (p, query) -> {
 *     // query is the top two lines, trimmed and joined
 *     search(p, query);
 * });
 * }</pre>
 */
public final class SignPrompt {

    /** The two bottom label lines of a search sign. */

    private static final Block SIGN = Block.fromKey("minecraft:oak_sign");

    private record Pending(Instance instance, BlockVec pos, Block original,
                           String labelTop, String labelBottom, boolean playerField,
                           BiConsumer<Player, String> callback) {
    }

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private static boolean registered = false;

    private SignPrompt() {
    }

    /**
     * Open the standard search sign: oak, "Enter your Query" on the bottom two lines, the top two
     * left blank for the player. {@code onQuery} runs on the player's next tick with the typed
     * query (the top two lines, trimmed and joined) when the player finishes the sign.
     */
    public static void openQuery(Player player, BiConsumer<Player, String> onQuery) {
        // A search query filters a list on the spot and is never stored or shown to anyone else,
        // so it is not a player field. See PlayerInput.
        open(player, CoreStrings.text(player, "gui.query-line-one"),
                CoreStrings.text(player, "gui.query-line-two"), false, onQuery);
    }

    /**
     * Open an oak sign with a custom two-line bottom label ("Enter a", "name"), the top two lines
     * left blank for input. {@code onInput} runs on the player's next tick with the typed text
     * (the top two lines, trimmed and joined) when the player finishes the sign.
     */
    public static void open(Player player, String labelTop, String labelBottom,
                            BiConsumer<Player, String> onInput) {
        open(player, labelTop, labelBottom, false, onInput);
    }

    /**
     * The same, declaring whether the text typed here is player-authored prose. Pass true for a
     * name, a line or a description others will read (passed to the {@code PlayerInput} gate);
     * leave it false for an id or a number. Blocked text is refused either way, and a refusal
     * re-opens the identical prompt so nothing the player typed is lost.
     */
    public static void open(Player player, String labelTop, String labelBottom, boolean isPlayerField,
                            BiConsumer<Player, String> onInput) {
        register();
        Instance instance = player.getInstance();
        if (instance == null) {
            return;
        }
        // Put the virtual sign a couple of blocks above the player, not at their feet: when the
        // editor closes the client briefly predicts the sign block before our re-sync clears it,
        // and at eye level that shows as a flash. It has to stay near the player though, the client
        // only opens the editor for a sign in a nearby, loaded chunk section. Clamp Y to the top
        // build layer so a player near the ceiling never targets a block above the world.
        int topY = instance.getCachedDimensionType().maxY() - 1;
        int signY = Math.min(player.getPosition().blockY() + 2, topY);
        BlockVec pos = new BlockVec(player.getPosition().blockX(), signY, player.getPosition().blockZ());
        Block original = instance.getBlock(pos);
        PENDING.put(player.getUuid(),
                new Pending(instance, pos, original, labelTop, labelBottom, isPlayerField, onInput));
        // All three go straight down this player's connection, in order: turn the spot into a sign
        // on their client, fill it with the label, then open the editor on it.
        player.sendPacket(new BlockChangePacket(pos, SIGN));
        player.sendPacket(new BlockEntityDataPacket(pos, BlockEntityType.SIGN, signNbt(labelTop, labelBottom)));
        player.sendPacket(new OpenSignEditorPacket(pos, true));
    }

    /** Register the completion + cleanup listeners. Safe to call on every open (runs once). */
    private static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerEditSignEvent.class, event -> {
            Pending pending = PENDING.remove(event.getPlayer().getUuid());
            if (pending == null) {
                return; // a real placed sign, not one of ours
            }
            // Re-sync the client to the real block, the sign only ever lived on their screen.
            event.getPlayer().sendPacket(new BlockChangePacket(pending.pos(), pending.original()));
            List<String> lines = event.getLines();
            String line0 = lines.isEmpty() ? "" : lines.get(0);
            String line1 = lines.size() < 2 ? "" : lines.get(1);
            String input = joinInput(line0, line1);
            Player player = event.getPlayer();
            // Next tick, clear of the closing sign screen before the callback opens a menu.
            player.scheduler().scheduleNextTick(() -> {
                // Refused text never reaches the callback. The gate has already said why, so
                // re-open the identical prompt and let them fix it instead of losing the line.
                if (PlayerInput.rejects(player, input, Surface.SIGN, pending.playerField())) {
                    open(player, pending.labelTop(), pending.labelBottom(), pending.playerField(),
                            pending.callback());
                    return;
                }
                pending.callback().accept(player, input);
            });
        });

        // A player who leaves mid-edit never fires the completion event; drop their pending entry
        // so the map does not leak.
        events.addListener(PlayerDisconnectEvent.class,
                event -> PENDING.remove(event.getPlayer().getUuid()));
    }

    /** The query is the two input lines, each trimmed, joined by a space, empty lines dropped. */
    private static String joinInput(String line0, String line1) {
        String a = line0 == null ? "" : line0.trim();
        String b = line1 == null ? "" : line1.trim();
        if (a.isEmpty()) {
            return b;
        }
        return b.isEmpty() ? a : a + " " + b;
    }

    /**
     * Sign block-entity NBT whose front text leaves the top two lines blank (the input) and puts
     * the label on the bottom two, dark grey. Each entry is an NBT-encoded text component, not a
     * JSON string (1.21.5+ renders a raw string verbatim), and the list stays homogeneous.
     */
    private static CompoundBinaryTag signNbt(String labelTop, String labelBottom) {
        String[] lines = {"", "", labelTop, labelBottom};
        ListBinaryTag.Builder<CompoundBinaryTag> messages = ListBinaryTag.builder(BinaryTagTypes.COMPOUND);
        for (String line : lines) {
            String text = line == null ? "" : line;
            CompoundBinaryTag.Builder message = CompoundBinaryTag.builder().putString("text", text);
            if (!text.isEmpty()) {
                message.putString("color", "dark_gray");
            }
            messages.add(message.build());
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
}
