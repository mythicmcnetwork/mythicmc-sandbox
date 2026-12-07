package com.mythicmc.sandboxmc.core.gui.signui;

import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.core.input.PlayerInput;
import com.mythicmc.sandboxmc.core.input.Surface;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.client.play.ClientUpdateSignPacket;
import net.minestom.server.network.packet.server.play.BlockChangePacket;
import net.minestom.server.network.packet.server.play.BlockEntityDataPacket;
import net.minestom.server.network.packet.server.play.OpenSignEditorPacket;

import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** A virtual sign editor that exists only on one player's client and hands back the four typed lines. */
public final class SignUX {

    public static final String UNDERLINE = "^^^^^^";

    /** {@code playerField}: the text is prose others will read, passed to the {@link PlayerInput} gate. */
    record Pending(BlockVec pos, Block sign, String[] lines, boolean playerField, Consumer<String[]> consumer) {
    }

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    private SignUX() {
    }

    /** The pending prompt this packet answers, removed, or null when it is not one of ours. */
    static Pending takePending(UUID id, ClientUpdateSignPacket packet) {
        Pending pending = PENDING.get(id);
        boolean matches = pending != null && packet.isFrontText() && pending.pos.sameBlock(packet.blockPosition());
        return matches && PENDING.remove(id, pending) ? pending : null;
    }

    public static void clearPending(UUID id) {
        PENDING.remove(id);
    }

    static void consume(Player player, Pending pending, ClientUpdateSignPacket packet) {
        player.sendPacket(new BlockChangePacket(pending.pos, player.getInstance().getBlock(pending.pos)));
        String[] lines = packet.lines().toArray(String[]::new);
        // A refusal has already warned; re-open the identical sign so the player retypes rather than losing it.
        if (PlayerInput.rejects(player, String.join(" ", lines), Surface.SIGN, pending.playerField)) {
            display(player, pending.sign, pending.lines, pending.consumer, pending.playerField);
            return;
        }
        pending.consumer.accept(lines);
    }

    public static void display(Player player, String[] lines, Consumer<String[]> consumer) {
        display(player, Block.OAK_SIGN, lines, consumer, false);
    }

    public static void display(Player player, Block sign, String[] lines, Consumer<String[]> consumer) {
        display(player, sign, lines, consumer, false);
    }

    public static void display(Player player, Block sign, String[] lines, Consumer<String[]> consumer,
                               boolean playerField) {
        int minY = player.getInstance().getCachedDimensionType().minY();
        int maxY = player.getInstance().getCachedDimensionType().maxY() - 1;
        Pos pos = player.getPosition().withY(y -> Math.clamp(y - 6, minY, maxY));
        player.sendPacket(new BlockChangePacket(pos, sign));
        player.sendPacket(new BlockEntityDataPacket(pos, sign.registry().blockEntityId(), signNbt(lines)));
        player.sendPacket(new OpenSignEditorPacket(pos, true));
        PENDING.put(player.getUuid(), new Pending(new BlockVec(pos), sign, lines, playerField, consumer));
    }

    /** Each line is a bare string tag: this Minestom reads it as literal text, where JSON would show its quotes. */
    private static CompoundBinaryTag signNbt(String[] lines) {
        return CompoundBinaryTag.builder()
                .putByte("is_waxed", (byte) 0)
                .put("front_text", side(lines))
                .put("back_text", side(new String[0]))
                .build();
    }

    private static CompoundBinaryTag side(String[] lines) {
        ListBinaryTag.Builder<StringBinaryTag> messages = ListBinaryTag.builder(BinaryTagTypes.STRING);
        String[] four = Arrays.copyOf(lines, 4);
        for (String line : four) {
            messages.add(StringBinaryTag.stringBinaryTag(line == null ? "" : line));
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
        return inputLines(thirdLine, "From " + nf.format(min) + " to " + nf.format(max));
    }

    public static String[] inputLines(String thirdLine, String fourthLine) {
        return new String[] {"", UNDERLINE, thirdLine, fourthLine};
    }
}
