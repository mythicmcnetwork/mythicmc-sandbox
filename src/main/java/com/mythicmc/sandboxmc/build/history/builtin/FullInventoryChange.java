package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.InstantResult;
import com.mythicmc.sandboxmc.build.support.ItemStackListCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.item.ItemStack;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class FullInventoryChange implements Change {
    private final List<ItemStack> before;
    private final List<ItemStack> after;

    public FullInventoryChange(ItemStack[] before, ItemStack[] after) {
        this(Arrays.asList(before), Arrays.asList(after));
    }

    public FullInventoryChange(List<ItemStack> before, List<ItemStack> after) {
        this.before = List.copyOf(before);
        this.after = List.copyOf(after);
    }

    @Override
    public ChangeType getType() {
        return ChangeType.FULL_INVENTORY;
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        ctx.player().getInventory().copyContents(before.toArray(ItemStack[]::new));
        return new InstantResult();
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        ctx.player().getInventory().copyContents(after.toArray(ItemStack[]::new));
        return new InstantResult();
    }

    public static final Codec CODEC = new Codec();
    public static final class Codec implements MinecraftCodec<FullInventoryChange> {
        @Override
        public void encode(FullInventoryChange obj, MinecraftOutputStream out) throws IOException {
            out.write(obj.before, ItemStackListCodec.INSTANCE);
            out.write(obj.after, ItemStackListCodec.INSTANCE);
        }

        @Override
        public FullInventoryChange decode(MinecraftInputStream in) throws IOException {
            return new FullInventoryChange(
                    in.read(ItemStackListCodec.INSTANCE),
                    in.read(ItemStackListCodec.INSTANCE)
            );
        }
    }
}
