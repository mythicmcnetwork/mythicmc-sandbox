package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tiny fluent {@link ItemStack} builder for menus, the Minestom port of anubis-gui's Items.
 * Names and lore take MiniMessage with the custom tags ({@code <title>}, {@code <cta>}, ...)
 * and render through {@link Text#parse(String)} so they read in the shared vocabulary and the
 * forced-italic default is stripped. Minestom items are immutable, so everything is accumulated
 * and assembled in {@link #build()}.
 */
public final class Items {

    private final Material material;
    private int amount = 1;
    private Component name;
    private final List<Component> lore = new ArrayList<>();
    private boolean glow;
    private boolean clean;
    private PlayerSkin skin;

    private Items(Material material) {
        this.material = material;
    }

    public static Items of(Material material) {
        return new Items(material);
    }

    public static Items of(Material material, int amount) {
        Items items = new Items(material);
        items.amount = Math.max(1, Math.min(amount, 64));
        return items;
    }

    /**
     * A custom textured head from a base64 texture value (as returned by
     * taken from a head already in the tree). The value is the profile's {@code textures}
     * property; Minestom renders it unsigned on our own server, so no signature is needed.
     * A null or blank value falls back to a plain head so a menu never breaks over a bad string.
     */
    public static Items head(String base64Texture) {
        Items items = new Items(Material.PLAYER_HEAD);
        if (base64Texture != null && !base64Texture.isEmpty()) {
            items.skin = new PlayerSkin(base64Texture, null);
        }
        return items;
    }

    /** A head wearing a specific resolved skin (resolve it off-tick, never on the tick). */
    public static Items playerHead(PlayerSkin skin) {
        Items items = new Items(Material.PLAYER_HEAD);
        items.skin = skin;
        return items;
    }

    /**
     * Item name in small caps with the given colour, as the style guide wants on menu items
     * (item names use small caps and always carry a colour). {@code colour} is a MiniMessage tag
     * such as {@code <title>} or {@code <brand>}.
     */
    public Items title(String colour, String plain) {
        return name(colour + Text.smallCaps(plain));
    }

    public Items name(String miniMessage) {
        this.name = Text.parse(miniMessage);
        return this;
    }

    /** Set the display name from a pre-built component (e.g. a gradient). */
    public Items name(Component styled) {
        this.name = styled;
        return this;
    }

    public Items lore(String... lines) {
        return lore(Arrays.asList(lines));
    }

    public Items lore(List<String> lines) {
        lore.clear();
        for (String line : lines) {
            lore.add(Text.parse(line));
        }
        return this;
    }

    /** Enchantment glint without an enchantment. */
    public Items glow(boolean glow) {
        this.glow = glow;
        return this;
    }

    /** Hide attribute/enchant clutter so menu items read clean. */
    public Items clean() {
        this.clean = true;
        return this;
    }

    public ItemStack build() {
        ItemStack.Builder builder = ItemStack.builder(material).amount(amount);
        if (name != null) {
            builder.customName(name);
        }
        if (!lore.isEmpty()) {
            builder.lore(lore);
        }
        if (glow) {
            builder.glowing(true);
        }
        if (clean) {
            builder.hideExtraTooltip();
        }
        if (skin != null) {
            builder.set(DataComponents.PROFILE, new ResolvableProfile(skin));
        }
        return builder.build();
    }
}
