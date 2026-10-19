package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.Set;

/** Right-click a lit campfire with a shovel to put it out. */
public final class CampfireDouse {

    private static final Set<Material> SHOVELS = Set.of(
            Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL,
            Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL);

    private static boolean registered;

    private CampfireDouse() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();
        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Player player = event.getPlayer();
            if (!SHOVELS.contains(player.getItemInMainHand().material())) {
                return;
            }
            Block block = event.getBlock();
            if (!isLitCampfire(block)) {
                return;
            }
            if (!Access.can(player, Capability.BUILD)) {
                return;
            }
            event.setBlockingItemUse(true);
            BlockVec pos = event.getBlockPosition();
            Block doused = block.withProperty("lit", "false");
            Instance instance = event.getInstance();
            SandboxWorld world = SandboxServices.worlds() == null ? null
                    : SandboxServices.worlds().byInstance(instance);
            if (world != null) {
                if (!world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), doused)) {
                    return;
                }
            } else {
                instance.setBlock(pos.blockX(), pos.blockY(), pos.blockZ(), doused);
            }
            instance.playSound(
                    Sound.sound(SoundEvent.BLOCK_FIRE_EXTINGUISH, Sound.Source.BLOCK, 0.5f, 1.0f),
                    pos.blockX() + 0.5, pos.blockY() + 0.5, pos.blockZ() + 0.5);
        });
    }

    private static boolean isLitCampfire(Block block) {
        boolean campfire = block.compare(Block.CAMPFIRE, Block.Comparator.ID)
                || block.compare(Block.SOUL_CAMPFIRE, Block.Comparator.ID);
        return campfire && "true".equals(block.getProperty("lit"));
    }
}
