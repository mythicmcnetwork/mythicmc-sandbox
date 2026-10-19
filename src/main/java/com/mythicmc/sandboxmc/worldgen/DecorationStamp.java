package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.instance.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The block side is pure and runs at generation time; the chunk-clipped variant writes only the slice that falls in
 * the chunk being generated.
 */
public final class DecorationStamp {

    private static final Logger LOGGER = LoggerFactory.getLogger(DecorationStamp.class);

    private DecorationStamp() {
    }

    public static void stamp(Block.Setter target, DecorationPlacement placement) {
        stamp(target, placement, false, 0, 0);
    }

    public static void stampChunk(Block.Setter target, DecorationPlacement placement,
                                  int chunkX, int chunkZ) {
        stamp(target, placement, true, chunkX, chunkZ);
    }

    private static void stamp(Block.Setter target, DecorationPlacement placement,
                              boolean clip, int chunkX, int chunkZ) {
        Decoration decoration = placement.decoration();
        Clipboard blocks = decoration.blocks;
        Rotation rotation = placement.rotation();
        boolean mirror = placement.mirror();
        int dx = blocks.dx;
        int dz = blocks.dz;
        int chunkMinX = chunkX << 4;
        int chunkMinZ = chunkZ << 4;

        for (int i = 0; i < dx; i++) {
            for (int j = 0; j < blocks.dy; j++) {
                for (int k = 0; k < dz; k++) {
                    Block block = blocks.at(i, j, k);
                    if (block.isAir()) {
                        continue;
                    }
                    int[] off = rotation.map(i, k, dx, dz, mirror);
                    int wx = placement.x() + off[0];
                    int wz = placement.z() + off[1];
                    if (clip && (wx < chunkMinX || wx > chunkMinX + 15 || wz < chunkMinZ || wz > chunkMinZ + 15)) {
                        continue;
                    }
                    int wy = placement.y() + j;
                    target.setBlock(wx, wy, wz, withState(decoration, rotation, mirror, block, i, j, k));
                }
            }
        }
    }

    private static Block withState(Decoration decoration, Rotation rotation, boolean mirror,
                                   Block block, int i, int j, int k) {
        Block rotated = rotation.rotate(block, mirror);
        String snbt = decoration.bundle.blockEntities.get(i + "," + j + "," + k);
        if (snbt != null) {
            try {
                rotated = rotated.withNbt(TagStringIO.tagStringIO().asCompound(snbt));
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Skipped block-entity NBT at local {},{},{}: {}", i, j, k, e.getMessage());
            }
        }
        return rotated;
    }

    /**
     * World-space entities for this placement (position and yaw rotated, anchor offset added); does not spawn them.
     */
    public static List<EntitySnapshot> worldEntities(DecorationPlacement placement) {
        Decoration decoration = placement.decoration();
        Rotation rotation = placement.rotation();
        boolean mirror = placement.mirror();
        int dx = decoration.manifest.dx;
        int dz = decoration.manifest.dz;

        List<EntitySnapshot> out = new ArrayList<>();
        for (EntitySnapshot entity : decoration.bundle.entities) {
            double[] rp = rotation.mapPoint(entity.x(), entity.z(), dx, dz, mirror);
            out.add(new EntitySnapshot(
                    entity.type(),
                    placement.x() + rp[0], placement.y() + entity.y(), placement.z() + rp[1],
                    rotation.rotateYaw(entity.yaw(), mirror), entity.pitch(), entity.health(),
                    entity.npc(), entity.hologram(), entity.display(), entity.hologramStyle(),
                    entity.hanging(), entity.hologramLink()));
        }
        return out;
    }
}
