package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.WorkChangeResult;
import com.mythicmc.sandboxmc.build.jobs.work.ApplyBlockVolumeWork;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.SetCuboidWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeCodec;
import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.instance.block.Block;

import java.io.IOException;

public class SetCuboidChange implements Change {
    private final BlockVolume before;
    private final Block after;

    public SetCuboidChange(BlockVolume before, Block after) {
        this.before = before;
        this.after = after;
    }

    @Override
    public ChangeType getType() {
        return ChangeType.SET_CUBOID;
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        ApplyBlockVolumeWork work = new ApplyBlockVolumeWork(ctx.instance(), before);
        return new WorkChangeResult(work);
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        BoundingBox cuboid = toCuboid();
        SetCuboidWork work = new SetCuboidWork(ctx.instance(), cuboid, after);
        return new WorkChangeResult(work);
    }

    private BoundingBox toCuboid() {
        return before.toCuboid();
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<SetCuboidChange> {
        @Override
        public void encode(SetCuboidChange change, MinecraftOutputStream out) throws IOException {
            out.write(change.before, BlockVolumeCodec.INSTANCE);
            out.write(change.after, DumbPalette.BLOCK_CODEC_FULL);
        }

        @Override
        public SetCuboidChange decode(MinecraftInputStream in) throws IOException {
            BlockVolume before = in.read(BlockVolumeCodec.INSTANCE);
            Block after = in.read(DumbPalette.BLOCK_CODEC_FULL);
            return new SetCuboidChange(before, after);
        }
    }
}
