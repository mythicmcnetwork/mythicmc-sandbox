package com.mythicmc.sandboxmc.item;

import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.component.DataComponent;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.EnchantmentList;
import net.minestom.server.item.enchant.Enchantment;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.tag.Tag;
import net.minestom.server.utils.Unit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Mutable working model behind the {@code /item} editor. The draft wraps one immutable {@link ItemStack} and rebuilds it on every change. Names and lore are kept as raw authored strings ({@code &} / {@code #RRGGBB} codes) in two custom tags so they round-trip.
 */
public final class ItemDraft {

    static final Tag<String> NAME_TAG = Tag.String("sandbox_item_name");
    static final Tag<List<String>> LORE_TAG = Tag.String("sandbox_item_lore").list();

    public static final int MAX_LORE = 21;

    private ItemStack stack;

    // Store hooks, bound when the draft is tied to a stored item; no-ops for a detached draft.
    private int id = -1;
    private Consumer<ItemStack> saver = stack -> {};
    private Runnable deleter = () -> {};

    public ItemDraft(Material material) {
        this.stack = ItemStack.of(material);
    }

    private ItemDraft(ItemStack stack) {
        this.stack = stack;
    }

    public ItemDraft id(int id) {
        this.id = id;
        return this;
    }

    public int id() {
        return id;
    }

    public boolean hasId() {
        return id >= 0;
    }

    public ItemDraft saver(Consumer<ItemStack> saver) {
        this.saver = saver;
        return this;
    }

    public ItemDraft deleter(Runnable deleter) {
        this.deleter = deleter;
        return this;
    }

    public void delete() {
        deleter.run();
    }

    /** Edit an existing stack as-is (every component carries over); air becomes a stone base. */
    public static ItemDraft from(ItemStack item) {
        return new ItemDraft(item == null || item.isAir() ? ItemStack.of(Material.STONE) : item);
    }

    public ItemStack toItemStack() {
        return stack;
    }

    public void applyTo(Player player) {
        int slot = player.getHeldSlot();
        // Never overwrite the pinned menu item: drop the item into another hotbar slot and select it.
        if (slot == SandboxHotbar.slot()) {
            slot = safeHotbarSlot(player);
            player.setHeldItemSlot((byte) slot);
        }
        player.getInventory().setItemStack(slot, stack);
        saver.accept(stack);
    }

    private static int safeHotbarSlot(Player player) {
        int reserved = SandboxHotbar.slot();
        for (int s = 0; s <= 8; s++) {
            if (s != reserved && player.getInventory().getItemStack(s).isAir()) {
                return s;
            }
        }
        return reserved == 0 ? 1 : 0;
    }

    public <T> T get(DataComponent<T> component) {
        return stack.get(component, null);
    }

    public <T> T get(DataComponent<T> component, T fallback) {
        return stack.get(component, fallback);
    }

    public boolean has(DataComponent<?> component) {
        return stack.has(component);
    }

    public <T> void set(DataComponent<T> component, T value) {
        stack = stack.with(component, value);
    }

    public void setFlag(DataComponent<Unit> component) {
        stack = stack.with(component);
    }

    public void remove(DataComponent<?> component) {
        stack = stack.without(component);
    }

    public Material material() {
        return stack.material();
    }

    public void material(Material material) {
        stack = stack.withMaterial(material);
        if (stack.amount() > maxAmount()) {
            stack = stack.withAmount(maxAmount());
        }
    }

    public int maxAmount() {
        // Honours a MAX_STACK_SIZE override (up to 99), not just the vanilla default.
        return Math.max(1, stack.maxStackSize());
    }

    public int amount() {
        return stack.amount();
    }

    public void amount(int amount) {
        stack = stack.withAmount(Math.max(1, Math.min(amount, maxAmount())));
    }

    public String name() {
        String raw = stack.getTag(NAME_TAG);
        if (raw != null) {
            return raw.isEmpty() ? null : raw;
        }
        Component custom = stack.get(DataComponents.CUSTOM_NAME, null);
        return custom != null ? Text.legacy(custom) : null;
    }

    public void name(String raw) {
        if (raw == null || raw.isBlank()) {
            stack = stack.without(DataComponents.CUSTOM_NAME).withTag(NAME_TAG, "");
        } else {
            stack = stack.with(DataComponents.CUSTOM_NAME, render(raw)).withTag(NAME_TAG, raw);
        }
    }

    public List<String> lore() {
        List<String> raw = stack.getTag(LORE_TAG);
        if (raw != null) {
            return new ArrayList<>(raw);
        }
        List<String> out = new ArrayList<>();
        for (Component line : stack.get(DataComponents.LORE, List.of())) {
            out.add(Text.legacy(line));
        }
        return out;
    }

    public boolean addLore(String line) {
        List<String> lines = lore();
        if (lines.size() >= MAX_LORE) {
            return false;
        }
        lines.add(line);
        writeLore(lines);
        return true;
    }

    public void setLore(int index, String line) {
        List<String> lines = lore();
        if (index >= 0 && index < lines.size()) {
            lines.set(index, line);
            writeLore(lines);
        }
    }

    public void removeLore(int index) {
        List<String> lines = lore();
        if (index >= 0 && index < lines.size()) {
            lines.remove(index);
            writeLore(lines);
        }
    }

    private void writeLore(List<String> raw) {
        if (raw.isEmpty()) {
            stack = stack.without(DataComponents.LORE).withTag(LORE_TAG, List.of());
            return;
        }
        List<Component> rendered = new ArrayList<>(raw.size());
        for (String line : raw) {
            rendered.add(render(line));
        }
        stack = stack.with(DataComponents.LORE, rendered).withTag(LORE_TAG, new ArrayList<>(raw));
    }

    public int enchantLevel(DataComponent<EnchantmentList> component, RegistryKey<Enchantment> key) {
        return stack.get(component, EnchantmentList.EMPTY).level(key);
    }

    public int enchantCount(DataComponent<EnchantmentList> component) {
        return stack.get(component, EnchantmentList.EMPTY).enchantments().size();
    }

    public void setEnchant(DataComponent<EnchantmentList> component, RegistryKey<Enchantment> key, int level) {
        EnchantmentList current = stack.get(component, EnchantmentList.EMPTY);
        EnchantmentList next = level <= 0 ? current.remove(key) : current.with(key, level);
        stack = next.enchantments().isEmpty() ? stack.without(component) : stack.with(component, next);
    }

    /** Colour a raw string and force italic off so GUI/item text reads upright. */
    private static Component render(String raw) {
        return Text.color(raw).decoration(TextDecoration.ITALIC, false);
    }
}
