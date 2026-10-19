package com.mythicmc.sandboxmc.core.gui.support;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.component.DataComponent;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class ItemBuilder2 {
    private final Material material;
    private Component name;
    private final List<Component> lore = new ArrayList<>();
    private boolean glowing;
    private boolean hideVanillaTooltip;
    private ItemStack item;

    /**
     * Every component that writes a line of its own into a tooltip. Hidden together, because a menu
     * tile's tooltip is its name and its lore and nothing else, and the list of things that can add to
     * it is long enough that opting out one at a time is how the clutter comes back.
     *
     * <p>Not hidden: the glint override (it draws no line), custom name and lore (the point), and
     * anything purely functional.</p>
     */
    private static final Set<DataComponent<?>> VANILLA_TOOLTIP_LINES = Set.of(
            DataComponents.ATTRIBUTE_MODIFIERS,
            DataComponents.BUNDLE_CONTENTS,
            DataComponents.CONTAINER,
            DataComponents.CONTAINER_LOOT,
            DataComponents.CHARGED_PROJECTILES,
            DataComponents.ENCHANTMENTS,
            DataComponents.STORED_ENCHANTMENTS,
            DataComponents.UNBREAKABLE,
            DataComponents.DYED_COLOR,
            DataComponents.TRIM,
            DataComponents.JUKEBOX_PLAYABLE,
            DataComponents.POTION_CONTENTS,
            DataComponents.SUSPICIOUS_STEW_EFFECTS,
            DataComponents.WRITTEN_BOOK_CONTENT,
            DataComponents.BANNER_PATTERNS,
            DataComponents.FIREWORKS,
            DataComponents.FIREWORK_EXPLOSION,
            DataComponents.INSTRUMENT,
            DataComponents.MAP_ID,
            DataComponents.MAP_DECORATIONS,
            DataComponents.CAN_PLACE_ON,
            DataComponents.CAN_BREAK,
            // A head built from a name or uuid (a partial profile the client resolves itself) prints
            // a grey "Dynamic" line under the lore. The skin still resolves with it hidden.
            DataComponents.PROFILE);

    public ItemBuilder2(Material material) {
        this.material = material;
    }

    public ItemBuilder2(ItemStack item) {
        this.material = item.material();
        this.item = item;
    }

    public ItemBuilder2 name(Component name) {
        this.name = name.decoration(TextDecoration.ITALIC, false);
        return this;
    }

    public ItemBuilder2 name(String name) {
        return name(MiniText.mm(name));
    }

    public ItemBuilder2 lore(Component line) {
        this.lore.add(line.decoration(TextDecoration.ITALIC, false));
        return this;
    }

    public ItemBuilder2 lore(Component... lines) {
        for (Component line : lines) {
            lore(line);
        }
        return this;
    }

    public ItemBuilder2 lore(Collection<Component> lines) {
        for (Component line : lines) {
            lore(line);
        }
        return this;
    }

    public ItemBuilder2 lore(Lore lore) {
        return lore(lore.lines());
    }

    public ItemBuilder2 glowing() {
        this.glowing = true;
        return this;
    }

    /**
     * Hide the vanilla tooltip lines that a menu tile never wants: "When in Main Hand: +7 Attack
     * Damage", "Can hold a mixed stack of items", "Unbreakable", potion effects, trims, banner
     * patterns and the rest.
     *
     * <p>This used to be an empty method. It was written for the hide-flags bitfield, which modern
     * Minecraft removed, and nothing replaced the body, so every menu that carefully called it got
     * nothing for it. That is why a bundle in a material picker explains itself and a sword tile lists
     * its damage under a name that was supposed to be the whole tooltip.</p>
     *
     * <p>The replacement is the {@code tooltip_display} component: the item keeps its components (a
     * dyed tile stays dyed, a glowing tile stays glowing, because the glint is an override rather than
     * an enchantment) and only stops <em>describing</em> them. {@code hideTooltip} is deliberately
     * false: hiding the tooltip outright would take the name and lore with it.</p>
     */
    public ItemBuilder2 hideFlags() {
        this.hideVanillaTooltip = true;
        return this;
    }

    /**
     * Opt back out of {@link #hideFlags()}, for the rare tile whose job is to show a real item as the
     * player would see it in their hand - an item editor's preview, an enchanting screen - where the
     * attribute and enchantment lines are the information, not the clutter.
     */
    public ItemBuilder2 keepVanillaTooltip() {
        this.hideVanillaTooltip = false;
        return this;
    }

    public <T> ItemBuilder2 tag(Tag<T> tag, T value) {
        item = current().withTag(tag, value);
        return this;
    }

    public <T> ItemBuilder2 set(net.minestom.server.component.DataComponent<T> component, T value) {
        item = current().with(component, value);
        return this;
    }

    public ItemStack build() {
        ItemStack built = current();
        if (name != null) {
            built = built.withCustomName(name);
        }
        if (!lore.isEmpty()) {
            built = built.withLore(lore);
        }
        if (glowing) {
            built = built.withGlowing(true);
        }
        if (hideVanillaTooltip) {
            // hideTooltip = false: the tile still HAS a tooltip, it just stops volunteering what the
            // material happens to be. Passing true here would blank the name and lore as well.
            built = built.with(DataComponents.TOOLTIP_DISPLAY,
                    new TooltipDisplay(false, VANILLA_TOOLTIP_LINES));
        }
        return built;
    }

    public com.mythicmc.sandboxmc.core.gui.builtin.StaticButton buildButton() {
        return new com.mythicmc.sandboxmc.core.gui.builtin.StaticButton(build());
    }

    private ItemStack current() {
        if (item == null) {
            item = ItemStack.of(material);
        }
        return item;
    }
}
