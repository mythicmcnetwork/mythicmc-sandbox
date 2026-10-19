package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.InstantResult;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;

import java.io.IOException;

public class SelectionChange implements Change {
    private final SelectionCuboidStorage before;
    private final SelectionCuboidStorage after;

    public SelectionChange(SelectionCuboidStorage before, SelectionCuboidStorage after) {
        this.before = before;
        this.after = after;
    }

    public SelectionChange(SelectionCuboidStorage before, BuildPlayer playerAfter) {
        this.before = before;
        this.after = playerAfter.getSelection().toStorage();
    }

    @Override
    public long sizeInBytes() {
        return 128L + (before.mask() == null ? 0 : before.mask().packed().length)
                + (after.mask() == null ? 0 : after.mask().packed().length);
    }

    @Override
    public ChangeType getType() {
        return ChangeType.ADJUST_SELECTION;
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        adjustSelection(ctx.player(), before);
        return new InstantResult();
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        adjustSelection(ctx.player(), after);
        return new InstantResult();
    }

    private void adjustSelection(BuildPlayer player, SelectionCuboidStorage newSelectionStorage) {
        player.getSelection().remove();
        CuboidSelection newSelection = newSelectionStorage.createSelection(player);
        player.setSelection(newSelection);
    }

    public static final Codec CODEC = new Codec();
    public static final class Codec implements MinecraftCodec<SelectionChange> {
        @Override
        public void encode(SelectionChange obj, MinecraftOutputStream out) throws IOException {
            out.write(obj.before, SelectionCuboidStorage.CODEC);
            out.write(obj.after, SelectionCuboidStorage.CODEC);
        }

        @Override
        public SelectionChange decode(MinecraftInputStream in) throws IOException {
            return new SelectionChange(
                    in.read(SelectionCuboidStorage.CODEC),
                    in.read(SelectionCuboidStorage.CODEC)
            );
        }
    }
}
