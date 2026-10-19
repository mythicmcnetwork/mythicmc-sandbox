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
import net.minestom.server.sound.SoundEvent;

import java.util.List;

/**
 * Right-click a copper golem statue to cycle its pose. Gated on {@link Capability#BUILD}; VisitGuard does not cover
 * interact events.
 */
public final class CopperGolemPose {

    private static final List<String> POSES = List.of("standing", "sitting", "running", "star");

    private static boolean registered;

    private CopperGolemPose() {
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
            if (player.isSneaking()) {
                return;
            }
            Block block = event.getBlock();
            String pose = block.getProperty("copper_golem_pose");
            if (pose == null) {
                return;
            }
            if (!Access.can(player, Capability.BUILD)) {
                return;
            }
            event.setBlockingItemUse(true);
            BlockVec pos = event.getBlockPosition();
            Block posed = block.withProperty("copper_golem_pose", next(pose));
            Instance instance = event.getInstance();
            SandboxWorld world = SandboxServices.worlds() == null ? null
                    : SandboxServices.worlds().byInstance(instance);
            if (world != null) {
                if (!world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), posed)) {
                    return;
                }
            } else {
                instance.setBlock(pos.blockX(), pos.blockY(), pos.blockZ(), posed);
            }
            instance.playSound(
                    Sound.sound(SoundEvent.BLOCK_COPPER_GOLEM_STATUE_HIT, Sound.Source.BLOCK, 0.7f, 1.0f),
                    pos.blockX() + 0.5, pos.blockY() + 0.5, pos.blockZ() + 0.5);
        });
    }

    /** The next pose in the cycle; an unrecognised pose restarts it. */
    private static String next(String pose) {
        int index = POSES.indexOf(pose);
        return index < 0 ? POSES.getFirst() : POSES.get((index + 1) % POSES.size());
    }
}
