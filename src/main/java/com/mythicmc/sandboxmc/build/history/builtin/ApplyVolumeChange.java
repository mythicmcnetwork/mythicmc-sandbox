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
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeCodec;

import java.io.IOException;

public class ApplyVolumeChange implements Change {
    private final BlockVolume before;
    private final BlockVolume after;

    public ApplyVolumeChange(BlockVolume before, BlockVolume after) {
        this.before = before;
        this.after = after;
    }

    public BlockVolume getAfter() {
        return after;
    }

    @Override
    public ChangeType getType() {
        return ChangeType.APPLY_VOLUME;
    }

    @Override
    public long sizeInBytes() {
        return before.sizeInBytes() + after.sizeInBytes();
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        ApplyBlockVolumeWork work = new ApplyBlockVolumeWork(ctx.instance(), before);
        return new WorkChangeResult(work);
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        ApplyBlockVolumeWork work = new ApplyBlockVolumeWork(ctx.instance(), after);
        return new WorkChangeResult(work);
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<ApplyVolumeChange> {
        @Override
        public void encode(ApplyVolumeChange change, MinecraftOutputStream out) throws IOException {
            out.write(change.before, BlockVolumeCodec.INSTANCE);
            out.write(change.after, BlockVolumeCodec.INSTANCE);
        }

        @Override
        public ApplyVolumeChange decode(MinecraftInputStream in) throws IOException {
            BlockVolume before = in.read(BlockVolumeCodec.INSTANCE);
            BlockVolume after = in.read(BlockVolumeCodec.INSTANCE);
            return new ApplyVolumeChange(before, after);
        }
    }
}
