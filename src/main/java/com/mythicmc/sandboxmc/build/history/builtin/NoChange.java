package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.InstantResult;

import java.io.IOException;

// TODO: Surely this is an abuse of "Change", especially with children classes
public class NoChange implements Change {
    @Override
    public final ChangeType getType() {
        return ChangeType.NO_CHANGE;
    }

    @Override
    public final ChangeResult undo(ChangeContext ctx) {
        return new InstantResult();
    }

    @Override
    public final ChangeResult redo(ChangeContext ctx) {
        return new InstantResult();
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<NoChange> {
        @Override
        public void encode(NoChange obj, MinecraftOutputStream out) throws IOException {

        }

        @Override
        public NoChange decode(MinecraftInputStream in) throws IOException {
            return new NoChange();
        }
    }
}
