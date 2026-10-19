package com.mythicmc.sandboxmc.core.gui.signui;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class SignUxBuilder {
    private Block signBlock = SignUX.DEFAULT_SIGN;
    private Component[] lines = Collections.nCopies(4, Component.empty()).toArray(Component[]::new);
    private Consumer<String[]> consumer = lines -> {};
    private boolean playerField = false;

    public SignUxBuilder sign(Block sign) {
        if (!SIGN_BLOCKS.contains(sign)) throw new IllegalStateException(("Unsupported sign type: " + String.valueOf(sign)));
        this.signBlock = sign;
        return this;
    }

    public SignUxBuilder line(int index, String line) {
        lines[index] = Component.text(line);
        return this;
    }

    public SignUxBuilder line(int index, Component line) {
        lines[index] = line;
        return this;
    }

    public SignUxBuilder lines(String[] lines) {
        this.lines = Arrays.stream(lines).map(Component::text).toArray(Component[]::new);
        return this;
    }

    public SignUxBuilder lines(Component[] lines) {
        this.lines = Arrays.copyOf(lines, lines.length);
        return this;
    }

    /**
     * Declare that this sign collects player-authored prose, text a human wrote that other humans
     * will read: a hologram line, an NPC name, a description. The flag is passed to the
     * {@code PlayerInput} gate, which ignores it today.
     *
     * <p>Leave it off for a warp id, a page number, a coordinate or anything secret. The blocked
     * wordlists run on every sign regardless, so this never decides between filtered and open. See
     * {@link com.mythicmc.sandboxmc.core.input.PlayerInput} for why off is the default.</p>
     */
    public SignUxBuilder isPlayerField(boolean playerField) {
        this.playerField = playerField;
        return this;
    }

    public void display(Player player, Consumer<String[]> consumer) {
        SignUX.display(player, signBlock, lines, consumer, playerField);
    }

    private static final Set<Block> SIGN_BLOCKS = new HashSet<>(List.of(
            Block.OAK_SIGN,
            Block.SPRUCE_SIGN,
            Block.BIRCH_SIGN,
            Block.JUNGLE_SIGN,
            Block.ACACIA_SIGN,
            Block.DARK_OAK_SIGN,
            Block.MANGROVE_SIGN,
            Block.CHERRY_SIGN,
            Block.CRIMSON_SIGN,
            Block.WARPED_SIGN
    ));
}
