package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.InstantResult;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.ItemStackListCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.item.ItemStack;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class ArmorInventoryChange implements Change {
    private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
            EquipmentSlot.HELMET,
            EquipmentSlot.CHESTPLATE,
            EquipmentSlot.LEGGINGS,
            EquipmentSlot.BOOTS
    );

    private final List<ItemStack> before;
    private final List<ItemStack> after;

    public ArmorInventoryChange(ItemStack[] before, ItemStack[] after) {
        this(Arrays.asList(before), Arrays.asList(after));
    }

    public ArmorInventoryChange(List<ItemStack> before, List<ItemStack> after) {
        this.before = List.copyOf(before);
        this.after = List.copyOf(after);
    }

    @Override
    public ChangeType getType() {
        return ChangeType.ARMOR_INVENTORY;
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        applyArmor(ctx.player(), before);
        return new InstantResult();
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        applyArmor(ctx.player(), after);
        return new InstantResult();
    }

    private static void applyArmor(BuildPlayer player, List<ItemStack> items) {
        for (int i = 0; i < Math.min(items.size(), ARMOR_SLOTS.size()); i++) {
            EquipmentSlot slot = ARMOR_SLOTS.get(i);
            player.getInventory().setEquipment(slot, (byte) slot.armorSlot(), items.get(i));
        }
    }

    public static ItemStack[] getArmor(BuildPlayer player) {
        ItemStack[] items = new ItemStack[ARMOR_SLOTS.size()];
        for (int i = 0; i < ARMOR_SLOTS.size(); i++) {
            EquipmentSlot slot = ARMOR_SLOTS.get(i);
            items[i] = player.getInventory().getEquipment(slot, (byte) slot.armorSlot());
        }
        return items;
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<ArmorInventoryChange> {
        @Override
        public void encode(ArmorInventoryChange obj, MinecraftOutputStream out) throws IOException {
            out.write(obj.before, ItemStackListCodec.INSTANCE);
            out.write(obj.after, ItemStackListCodec.INSTANCE);
        }

        @Override
        public ArmorInventoryChange decode(MinecraftInputStream in) throws IOException {
            return new ArmorInventoryChange(
                    in.read(ItemStackListCodec.INSTANCE),
                    in.read(ItemStackListCodec.INSTANCE)
            );
        }
    }
}
