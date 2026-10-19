package com.mythicmc.sandboxmc.core.gui.signui;

import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.core.input.PlayerInput;
import com.mythicmc.sandboxmc.core.input.Surface;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.client.play.ClientUpdateSignPacket;
import net.minestom.server.network.packet.server.play.BlockChangePacket;
import net.minestom.server.network.packet.server.play.BlockEntityDataPacket;
import net.minestom.server.network.packet.server.play.OpenSignEditorPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class SignUX {
    private static final Logger LOG = LoggerFactory.getLogger(SignUX.class);
    public static final Block DEFAULT_SIGN = Block.OAK_SIGN;

    private static final Map<UUID, SignUX> PENDING = new ConcurrentHashMap<>();

    private final UUID playerId;
    private final BlockVec blockPos;
    private final boolean front;
    private final Consumer<String[]> consumer;
    // Kept so a blocked submission can re-open the identical sign for a retype, matching SignInput.
    private final Block signBlock;
    private final Component[] displayLines;
    // Whether what gets typed here is player-authored prose, passed to the PlayerInput gate. Set
    // through SignUxBuilder.isPlayerField(true); see PlayerInput for why it is off by default. The
    // wordlist block runs either way, so a sign is never an unfiltered surface.
    private final boolean playerField;

    private boolean consumed = false;

    private SignUX(UUID playerId, BlockVec blockPos, boolean front, Consumer<String[]> consumer,
                   Block signBlock, Component[] displayLines, boolean playerField) {
        this.playerId = playerId;
        this.blockPos = blockPos;
        this.front = front;
        this.consumer = consumer;
        this.signBlock = signBlock;
        this.displayLines = displayLines;
        this.playerField = playerField;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public static SignUX takePending(UUID id, ClientUpdateSignPacket packet) {
        SignUX pending = PENDING.get(id);
        if (pending == null || !pending.matches(packet)) {
            return null;
        }
        return PENDING.remove(id, pending) ? pending : null;
    }

    /** Drop a prompt whose player disconnected before submitting it. */
    public static void clearPending(UUID id) {
        PENDING.remove(id);
    }

    public void consume(ClientUpdateSignPacket packet) {
        if (consumed) return;
        consumed = true;

        if (!matches(packet)) {
            LOG.error(("Sign update mismatch for " + String.valueOf(playerId)));
            return;
        }

        Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(playerId);
        if (player == null) return;

        Block block = player.getInstance().getBlock(blockPos);
        player.sendPacket(new BlockChangePacket(blockPos, block));

        try {
            String[] lines = packet.lines().toArray(String[]::new);
            // Every submission goes through the one input gate, so a name or id typed here cannot
            // bypass the block list, and a field that declared itself prose is scored on the way
            // past. On a refusal the gate has already warned; re-open the identical sign so the
            // player retypes rather than losing what they wrote.
            if (PlayerInput.rejects(player, String.join(" ", lines), Surface.SIGN, playerField)) {
                display(player, signBlock, displayLines, consumer, playerField);
                return;
            }
            consumer.accept(lines);
        } catch (Throwable t) {
            LOG.error("Error in sign UX consumer", t);
        }
    }

    private boolean matches(ClientUpdateSignPacket packet) {
        return blockPos.sameBlock(packet.blockPosition()) && front == packet.isFrontText();
    }

    public static SignUxBuilder builder() {
        return new SignUxBuilder();
    }

    public static void display(Player player, Consumer<String[]> consumer) {
        String[] lines = { "", "", "", "" };
        display(player, lines, consumer);
    }

    public static void display(Player player, String[] linesDisplay, Consumer<String[]> consumer) {
        display(player, DEFAULT_SIGN, linesDisplay, consumer);
    }

    public static void display(Player player, Block signBlock, String[] linesDisplay, Consumer<String[]> consumer) {
        Component[] components = Arrays.stream(linesDisplay)
                .map(Component::text)
                .toArray(Component[]::new);
        display(player, signBlock, components, consumer);
    }

    public static void display(Player player, Block signBlock, Component[] linesDisplay, Consumer<String[]> consumer) {
        display(player, signBlock, linesDisplay, consumer, false);
    }

    /**
     * Open the sign, saying whether what gets typed into it is player-authored prose. Prefer
     * {@link #builder()} and {@code isPlayerField(true)} at a call site; this arity exists for the
     * framework's own internals, which already hold the flag.
     */
    public static void display(Player player, Block signBlock, Component[] linesDisplay,
                               Consumer<String[]> consumer, boolean playerField) {
        int minY = player.getInstance().getCachedDimensionType().minY();
        int maxY = player.getInstance().getCachedDimensionType().maxY() - 1;
        Pos blockPos = player.getPosition().withY(y -> Math.max(minY, Math.min(maxY, y - 6)));
        player.sendPacket(new BlockChangePacket(blockPos, signBlock));

        CompoundBinaryTag signNbt = buildSignNbt(linesDisplay);
        player.sendPacket(new BlockEntityDataPacket(blockPos, signBlock.registry().blockEntityId(), signNbt));

        player.sendPacket(new OpenSignEditorPacket(blockPos, true));

        SignUX signUX = new SignUX(player.getUuid(), new BlockVec(blockPos), true, consumer,
                signBlock, linesDisplay, playerField);
        PENDING.put(player.getUuid(), signUX);
    }

    private static CompoundBinaryTag buildSignNbt(Component[] linesDisplay) {
        return CompoundBinaryTag.builder()
                .putByte("is_waxed", (byte) 0)
                .put("front_text", textSide(linesDisplay))
                .put("back_text", textSide(new Component[0]))
                .build();
    }

    private static CompoundBinaryTag textSide(Component[] linesDisplay) {
        // Sign block-entity text on this Minestom line stores each line as a text component tag, where a
        // bare string is the literal text. Serializing to JSON here would show the raw "..." on the sign,
        // so we write the plain text content of each line instead.
        net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer plain =
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
        ListBinaryTag.Builder<StringBinaryTag> messages = ListBinaryTag.builder(net.kyori.adventure.nbt.BinaryTagTypes.STRING);
        for (int i = 0; i < 4; i++) {
            Component line = (linesDisplay != null && i < linesDisplay.length && linesDisplay[i] != null)
                    ? linesDisplay[i]
                    : Component.empty();
            messages.add(StringBinaryTag.stringBinaryTag(plain.serialize(line)));
        }
        return CompoundBinaryTag.builder()
                .putByte("has_glowing_text", (byte) 0)
                .putString("color", "black")
                .put("messages", messages.build())
                .build();
    }

    public static String[] inputLines(String thirdLine) {
        return inputLines(thirdLine, "");
    }

    public static String[] inputLines(String thirdLine, double min, double max) {
        return inputLines(thirdLine, min, max, NumberFmt.ONE_DECIMAL);
    }

    public static String[] inputLines(String thirdLine, double min, double max, NumberFormat nf) {
        return inputLines(thirdLine, ("From " + String.valueOf(nf.format(min)) + " to " + String.valueOf(nf.format(max))));
    }

    public static final String UNDERLINE = "^^^^^^";

    public static String[] inputLines(String thirdLine, String fourthLine) {
        return new String[] {
                "",
                UNDERLINE,
                thirdLine,
                fourthLine
        };
    }
}
