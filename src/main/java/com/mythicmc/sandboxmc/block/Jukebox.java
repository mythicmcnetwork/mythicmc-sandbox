package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.tag.Tag;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inserting and ejecting music discs. The disc is stored in the {@code disc} block-entity tag so a loaded jukebox
 * survives a restart; playback is not resumed on load.
 */
public final class Jukebox {

    // Material key of the inserted disc, e.g. "minecraft:music_disc_13".
    private static final Tag<String> DISC = Tag.String("disc");

    private static final Map<Material, SoundEvent> DISC_SOUNDS = new HashMap<>();

    private static boolean registered;

    private Jukebox() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        for (Material material : Material.values()) {
            String value = material.key().value();
            if (!value.startsWith("music_disc_")) {
                continue;
            }
            SoundEvent sound = SoundEvent.fromKey("minecraft:music_disc." + value.substring("music_disc_".length()));
            if (sound != null) {
                DISC_SOUNDS.put(material, sound);
            }
        }

        // Re-attach the handler to a jukebox loaded from Anvil so the stored disc comes back.
        BlockManager blocks = MinecraftServer.getBlockManager();
        blocks.registerHandler(JukeboxHandler.KEY, JukeboxHandler::new);

        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, Jukebox::onInteract);
    }

    private static void onInteract(PlayerBlockInteractEvent event) {
        if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) {
            return;
        }
        Block clicked = event.getBlock();
        if (!clicked.compare(Block.JUKEBOX, Block.Comparator.ID)) {
            return;
        }
        Player player = event.getPlayer();
        boolean loaded = "true".equals(clicked.getProperty("has_record"));
        Material held = player.getItemInMainHand().material();

        if (!loaded && !DISC_SOUNDS.containsKey(held)) {
            return;
        }
        if (!Access.can(player, Capability.BUILD)) {
            return;
        }
        event.setCancelled(true);
        event.setBlockingItemUse(true);

        BlockVec pos = event.getBlockPosition();
        Instance instance = event.getInstance();

        if (loaded) {
            eject(player, instance, pos, clicked);
        } else {
            insert(player, instance, pos, held);
        }
    }

    private static void insert(Player player, Instance instance, BlockVec pos, Material disc) {
        Block loaded = Block.JUKEBOX
                .withProperty("has_record", "true")
                .withTag(DISC, disc.key().asString())
                .withHandler(new JukeboxHandler());
        if (!write(player, instance, pos, loaded)) {
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            player.setItemInMainHand(player.getItemInMainHand().consume(1));
        }
        instance.playSound(Sound.sound(DISC_SOUNDS.get(disc), Sound.Source.RECORD, 1.0f, 1.0f),
                pos.blockX() + 0.5, pos.blockY() + 0.5, pos.blockZ() + 0.5);
    }

    private static void eject(Player player, Instance instance, BlockVec pos, Block clicked) {
        if (!write(player, instance, pos, Block.JUKEBOX.withProperty("has_record", "false"))) {
            return;
        }
        String discKey = clicked.getTag(DISC);
        Material disc = discKey == null ? null : Material.fromKey(discKey);
        if (disc != null) {
            player.getInventory().addItemStack(ItemStack.of(disc));
            SoundEvent sound = DISC_SOUNDS.get(disc);
            if (sound != null) {
                instance.stopSound(SoundStop.named(sound.key()));
            }
        }
    }

    /**
     * Writes the jukebox state through the diff store in a shared world, straight to the instance in a house. False if
     * the shared world refused.
     */
    private static boolean write(Player player, Instance instance, BlockVec pos, Block block) {
        SandboxWorld world = SandboxServices.worlds() == null ? null
                : SandboxServices.worlds().byInstance(instance);
        if (world != null) {
            return world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), block);
        }
        instance.setBlock(pos, block);
        return true;
    }

    private record JukeboxHandler() implements BlockHandler {
        private static final Key KEY = Key.key("minecraft:jukebox");

        @Override
        public Key getKey() {
            return KEY;
        }

        @Override
        public Collection<Tag<?>> getBlockEntityTags() {
            return List.of(DISC);
        }
    }
}
