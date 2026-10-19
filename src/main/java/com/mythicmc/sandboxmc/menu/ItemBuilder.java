package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * Minestom items are immutable, so fields accumulate and {@link #build()} assembles. Names and lore have italic forced
 * off, which Minecraft otherwise applies to GUI text.
 */
public final class ItemBuilder {

    private final Material material;
    private Component name;
    private final List<Component> lore = new ArrayList<>();
    private boolean glow;
    private PlayerSkin skin;

    public ItemBuilder(Material material) {
        this.material = material;
    }

    /** Pass the resolved skin from {@code Skins}; never resolve on the tick. */
    public ItemBuilder skin(PlayerSkin skin) {
        this.skin = skin;
        return this;
    }

    public ItemBuilder name(String name) {
        this.name = render(name);
        return this;
    }

    public ItemBuilder name(Component name) {
        this.name = name.decoration(TextDecoration.ITALIC, false);
        return this;
    }

    public ItemBuilder lore(String... lines) {
        for (String line : lines) {
            lore.add(render(line));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        for (String line : lines) {
            lore.add(render(line));
        }
        return this;
    }

    public ItemBuilder glow(boolean glow) {
        this.glow = glow;
        return this;
    }

    public ItemStack build() {
        ItemStack.Builder builder = ItemStack.builder(material);
        if (name != null) {
            builder.customName(name);
        }
        if (!lore.isEmpty()) {
            builder.lore(lore);
        }
        builder.glowing(glow);
        ItemStack item = builder.build();
        if (skin != null) {
            item = item.with(DataComponents.PROFILE, new ResolvableProfile(skin));
        }
        return item;
    }

    private static Component render(String text) {
        return Text.color(text).decoration(TextDecoration.ITALIC, false);
    }
}
