package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.NoCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.OneCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.StorageVec;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public record SelectionCuboidStorage(
        @Nullable StorageVec pos1,
        @Nullable StorageVec pos2,
        @Nullable com.mythicmc.sandboxmc.build.selection.SelectionMask mask
) {
    public SelectionCuboidStorage(StorageVec pos1, StorageVec pos2) { this(pos1, pos2, null); }

    private static final Logger LOG = LoggerFactory.getLogger(SelectionCuboidStorage.class);

    public static SelectionCuboidStorage fromVec(Vec pos1, Vec pos2) {
        return new SelectionCuboidStorage(new StorageVec(pos1), new StorageVec(pos2));
    }

    public CuboidSelection createSelection(BuildPlayer player) {
        if (mask != null) return TwoCuboidSelection.spawnMasked(player, mask);
        if (pos1 == null && pos2 == null) {
            return new NoCuboidSelection(player);
        } else if (pos1 != null && pos2 != null) {
            return TwoCuboidSelection.spawn(player, pos1.toVec(), pos2.toVec());
        }
        StorageVec nonNull = pos1 == null ? pos2 : pos1;
        return OneCuboidSelection.spawn(player, nonNull.toVec());
    }

    public static final Codec CODEC = new Codec();
    public static final class Codec implements MinecraftCodec<SelectionCuboidStorage> {
        @Override
        public void encode(SelectionCuboidStorage obj, MinecraftOutputStream out) throws IOException {
            if (obj.mask != null) out.writeByte(2); // 0/1 remain the legacy first optional flag.
            out.writeOptional(obj.pos1, StorageVec.CODEC);
            out.writeOptional(obj.pos2, StorageVec.CODEC);
            if (obj.mask != null) {
                out.write(new StorageVec(obj.mask.origin()), StorageVec.CODEC);
                out.writeInt(obj.mask.sizeX()); out.writeInt(obj.mask.sizeY()); out.writeInt(obj.mask.sizeZ());
                out.writeByteArray(obj.mask.packed());
            }
        }

        @Override
        public SelectionCuboidStorage decode(MinecraftInputStream in) throws IOException {
            int tag = in.readUnsignedByte();
            if (tag > 2) throw new IOException("Invalid selection storage tag");
            StorageVec first = tag == 2 ? in.readOptional(StorageVec.CODEC) : tag == 1 ? in.read(StorageVec.CODEC) : null;
            StorageVec second = in.readOptional(StorageVec.CODEC);
            if (tag != 2) return new SelectionCuboidStorage(first, second);
            Vec origin = in.read(StorageVec.CODEC).toVec();
            int sx = in.readInt(), sy = in.readInt(), sz = in.readInt();
            try {
                var mask = new com.mythicmc.sandboxmc.build.selection.SelectionMask(origin, sx, sy, sz, in.readByteArray(com.mythicmc.sandboxmc.build.selection.SelectionMask.MAX_CELLS / 8));
                return new SelectionCuboidStorage(first, second, mask);
            } catch (IllegalArgumentException error) { throw new IOException("Invalid selection mask", error); }
        }
    }
}
