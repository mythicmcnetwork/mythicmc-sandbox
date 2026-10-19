package com.mythicmc.sandboxmc.core.gui.util;

import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.SkinCache;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

public final class MenuStack {
    private MenuStack() {
    }

    public static ItemBuilder2 of(Material material) {
        return new ItemBuilder2(material);
    }

    public static ItemBuilder2 ofHead(ResolvableProfile profile) {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD).with(DataComponents.PROFILE, profile);
        return new ItemBuilder2(head);
    }

    public static ItemBuilder2 ofHead(String skinValue) {
        return ofHead(SkinCache.toHead(skinValue));
    }

    public static ItemStack of(Material material, Component name, Lore lore) {
        return of(material).hideFlags().name(name).lore(lore).build();
    }

    public static ItemBuilder2 extraLore(ItemStack item, Lore extraLore) {
        return new ItemBuilder2(item).lore(extraLore);
    }
}
