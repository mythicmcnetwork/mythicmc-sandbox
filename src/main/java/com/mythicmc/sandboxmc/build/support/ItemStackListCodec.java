package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.item.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ItemStackListCodec implements MinecraftCodec<List<ItemStack>> {
    public static final ItemStackListCodec INSTANCE = new ItemStackListCodec();

    private ItemStackListCodec() {
    }

    @Override
    public void encode(List<ItemStack> items, MinecraftOutputStream out) throws IOException {
        out.writeVarInt(items.size());
        for (ItemStack item : items) {
            out.writeNbt((item == null ? ItemStack.AIR : item).toItemNBT());
        }
    }

    @Override
    public List<ItemStack> decode(MinecraftInputStream in) throws IOException {
        int size = in.readVarInt();
        List<ItemStack> items = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            items.add(ItemStack.fromItemNBT(in.readNbt()));
        }
        return items;
    }
}
