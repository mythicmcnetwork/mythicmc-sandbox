package com.mythicmc.sandboxmc.sign;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerEditSignEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockEntityType;
import net.minestom.server.network.packet.server.play.BlockChangePacket;
import net.minestom.server.network.packet.server.play.BlockEntityDataPacket;
import org.everbuild.blocksandstuff.blocks.event.PlayerOpenSignEditorEvent;

import java.util.List;

/**
 * Real signs placed in the world: who may write on one, and keeping what they wrote.
 * Minestom's sign listener only fires {@link PlayerEditSignEvent} and never writes the typed lines into the block, so without {@link #onEdit} a fresh sign reads right only to its writer and comes back blank on chunk reload. blocks-and-stuff declares {@code front_text}, {@code back_text} and {@code is_waxed} as block-entity tags, so NBT written there reaches clients and survives Anvil.
 * The editor is opened by blocks-and-stuff with no house permission check, so both halves gate on {@link Capability#BUILD}: the editor does not open for a visitor, and an edit that arrives anyway is dropped and the sign re-synced. {@link SignInput}'s virtual signs never reach here.
 */
public final class PlacedSigns {

    private static final int LINES = 4;

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        MinecraftServer.getGlobalEventHandler().addListener(PlayerOpenSignEditorEvent.class, event -> {
            Player player = event.getPlayer();
            if (Access.can(player, Capability.BUILD)) {
                return;
            }
            event.setCancelled(true);
            Msg.fail(player, Strings.text(player, "sign.placed-signs.not-own-sandbox"));
            Sounds.fail(player);
        });
    }

    /**
     * Stores the written lines in the sign's block entity. Called from {@link SignInput}'s edit listener after ruling out its virtual input signs. Refused writes (no build permission, blocked words) leave the sign as it was and re-sync the writer's client.
     */
    static void onEdit(PlayerEditSignEvent event) {
        Player player = event.getPlayer();
        Instance instance = event.getInstance();
        BlockVec pos = event.getBlockPosition();
        Block current = instance.getBlock(pos);
        BlockEntityType entity = current.registry().blockEntityType();
        if (entity == null) {
            return;
        }
        if (!Access.can(player, Capability.BUILD)) {
            Msg.fail(player, Strings.text(player, "sign.placed-signs.not-own-sandbox"));
            Sounds.fail(player);
            resync(player, pos, current, entity);
            return;
        }
        List<String> lines = event.getLines();
        // Keep the sign as it was rather than blanking it: what is on it already passed this filter.
        if (TextFilter.rejectIfBlocked(player, String.join(" ", lines))) {
            resync(player, pos, current, entity);
            return;
        }
        write(player, instance, pos, written(current, lines, event.isFrontText()));
    }

    /**
     * The block with its block-entity NBT rebuilt for the written face; the other face and the waxed flag carry over.
     */
    static Block written(Block sign, List<String> lines, boolean front) {
        CompoundBinaryTag existing = sign.nbt() == null ? CompoundBinaryTag.empty() : sign.nbt();
        CompoundBinaryTag nbt = CompoundBinaryTag.builder()
                .putByte("is_waxed", existing.getByte("is_waxed"))
                .put("front_text", face(existing.getCompound("front_text"), front ? lines : null))
                .put("back_text", face(existing.getCompound("back_text"), front ? null : lines))
                .build();
        return sign.withNbt(nbt);
    }

    /**
     * One face. Null {@code lines} means the face was not edited, so its text carries over. Colour and glow are kept either way: rebuilding the compound from scratch would strip them.
     */
    private static CompoundBinaryTag face(CompoundBinaryTag previous, List<String> lines) {
        CompoundBinaryTag.Builder built = CompoundBinaryTag.builder()
                .putString("color", previous.getString("color", "black"))
                .putByte("has_glowing_text", previous.getByte("has_glowing_text"));
        if (lines == null) {
            ListBinaryTag messages = previous.getList("messages", BinaryTagTypes.COMPOUND);
            return built.put("messages", messages.size() == LINES ? messages : blank()).build();
        }
        // NBT-encoded text components, not raw strings: on 1.21.5+ the client renders a bare string verbatim.
        ListBinaryTag.Builder<CompoundBinaryTag> messages = ListBinaryTag.builder(BinaryTagTypes.COMPOUND);
        for (int i = 0; i < LINES; i++) {
            String text = i < lines.size() ? lines.get(i) : "";
            messages.add(CompoundBinaryTag.builder().putString("text", text).build());
        }
        return built.put("messages", messages.build()).build();
    }

    private static ListBinaryTag blank() {
        ListBinaryTag.Builder<CompoundBinaryTag> messages = ListBinaryTag.builder(BinaryTagTypes.COMPOUND);
        for (int i = 0; i < LINES; i++) {
            messages.add(CompoundBinaryTag.builder().putString("text", "").build());
        }
        return messages.build();
    }

    /**
     * Puts the writer's client back on what the sign really says after a refused edit; the client predicted its own text and nothing else would correct it.
     */
    private static void resync(Player player, BlockVec pos, Block block, BlockEntityType entity) {
        player.sendPacket(new BlockChangePacket(pos, block));
        player.sendPacket(new BlockEntityDataPacket(pos, entity,
                block.nbt() == null ? CompoundBinaryTag.empty() : block.nbt()));
    }

    /** Write the sign, through the diff store in a shared world (like Jukebox) or straight to a house. */
    private static void write(Player player, Instance instance, BlockVec pos, Block block) {
        SandboxWorld world = SandboxServices.worlds() == null ? null
                : SandboxServices.worlds().byInstance(instance);
        if (world != null) {
            world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), block);
            return;
        }
        instance.setBlock(pos, block);
    }

    private PlacedSigns() {
    }
}
