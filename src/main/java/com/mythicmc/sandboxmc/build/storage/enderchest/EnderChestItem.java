package com.mythicmc.sandboxmc.build.storage.enderchest;

import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;

import java.util.UUID;

public class EnderChestItem {
    private final UUID id;
    private final UUID playerId;
    private final long creationTimestamp;
    private ItemStack itemStack;

    public EnderChestItem(UUID id, UUID playerId, ItemStack stack) {
        this(id, playerId, stack, System.currentTimeMillis());
    }

    public EnderChestItem(UUID id, UUID playerId, ItemStack stack, long creationTimestamp) {
        this.id = id;
        this.playerId = playerId;
        this.creationTimestamp = creationTimestamp;
        this.itemStack = sanitizeStack(stack);
    }

    public UUID getId() {
        return id;
    }

    public long getCreationTimestamp() {
        return creationTimestamp;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public Component getName() {
        Component name = itemStack.get(DataComponents.CUSTOM_NAME);
        if (name != null) {
            return name;
        }
        return MiniText.mm(Strings.text("build.storage.enderchest.ender-chest-item.fallback-name", "name", BlockFmt.getName(itemStack.material())));
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    public static ItemStack sanitizeStack(ItemStack stack) {
        return stack.withAmount(1);
    }
}
