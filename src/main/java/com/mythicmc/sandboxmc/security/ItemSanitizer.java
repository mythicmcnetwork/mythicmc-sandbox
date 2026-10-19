package com.mythicmc.sandboxmc.security;

import net.minestom.server.component.DataComponent;
import net.minestom.server.component.DataComponentMap;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The client may not introduce a component the server never authors. Builders edit items through
 * ItemProperties, so those components pass; the forbidden set carries entity/block-entity payloads,
 * adventure bypasses or combat behaviour. Removal applies only to components in the item's component
 * patch: ItemStack#without records an explicit removal marker, so using it on a material default (an
 * apple's food) would strip the default rather than the tampering. Container components are sanitised
 * recursively (shulker contents survive), with nesting capped against decode bombs.
 */
public final class ItemSanitizer {

    /** Vanilla forbids nesting containers; allow one level, then cut. */
    private static final int MAX_NESTING_DEPTH = 1;

    /** Never obtainable in a creative tab nor handed out by a sandbox menu. */
    private static final Set<Material> BANNED_MATERIALS = Set.of(
            Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK,
            Material.COMMAND_BLOCK_MINECART,
            Material.STRUCTURE_BLOCK,
            Material.JIGSAW,
            Material.DEBUG_STICK);

    /**
     * Cross-check against every DataComponents. use in ItemProperties before adding one: anything a
     * builder can set must stay out or the item editor breaks.
     */
    private static final List<DataComponent<?>> FORBIDDEN = List.of(
            DataComponents.ENTITY_DATA,
            DataComponents.BLOCK_ENTITY_DATA,
            DataComponents.BUCKET_ENTITY_DATA,
            DataComponents.CAN_PLACE_ON,
            DataComponents.CAN_BREAK,
            DataComponents.ATTRIBUTE_MODIFIERS,
            DataComponents.ATTACK_RANGE,
            DataComponents.DEATH_PROTECTION,
            DataComponents.BLOCKS_ATTACKS,
            DataComponents.EQUIPPABLE,
            DataComponents.WEAPON,
            DataComponents.TOOL,
            DataComponents.DAMAGE_RESISTANT,
            DataComponents.CONSUMABLE,
            DataComponents.FOOD,
            DataComponents.CONTAINER_LOOT,
            DataComponents.RECIPES,
            DataComponents.LOCK,
            DataComponents.DEBUG_STICK_STATE);

    /** Sanitised in place so legitimate contents survive. */
    private static final List<DataComponent<List<ItemStack>>> NESTED = List.of(
            DataComponents.CONTAINER,
            DataComponents.BUNDLE_CONTENTS,
            DataComponents.CHARGED_PROJECTILES);

    private ItemSanitizer() {
    }

    /** removed is empty exactly when the item was already legal. */
    public record Result(ItemStack item, List<String> removed) {
        public boolean changed() {
            return !removed.isEmpty();
        }
    }

    public static Result sanitize(ItemStack item) {
        List<String> removed = new ArrayList<>();
        ItemStack cleaned = sanitize(item, 0, removed);
        return new Result(cleaned, List.copyOf(removed));
    }

    private static ItemStack sanitize(ItemStack item, int depth, List<String> removed) {
        if (item == null || item.isAir()) {
            return ItemStack.AIR;
        }
        if (BANNED_MATERIALS.contains(item.material())) {
            removed.add("material " + item.material().name());
            return ItemStack.AIR;
        }

        ItemStack cleaned = item;
        // Read through get(), not has(), so an explicit removal marker reads as absent and is left
        // alone.
        DataComponentMap patch = item.componentPatch();

        for (DataComponent<?> component : FORBIDDEN) {
            if (patch.get(component) != null) {
                cleaned = cleaned.without(component);
                removed.add(component.name());
            }
        }

        for (DataComponent<List<ItemStack>> component : NESTED) {
            List<ItemStack> contents = patch.get(component);
            if (contents == null || contents.isEmpty()) {
                continue;
            }
            if (depth >= MAX_NESTING_DEPTH) {
                cleaned = cleaned.without(component);
                removed.add(component.name() + " (nested past depth " + MAX_NESTING_DEPTH + ")");
                continue;
            }
            List<ItemStack> sanitised = new ArrayList<>(contents.size());
            for (ItemStack nested : contents) {
                // Keep the slot occupied by air rather than shifting contents up.
                sanitised.add(sanitize(nested, depth + 1, removed));
            }
            cleaned = cleaned.with(component, List.copyOf(sanitised));
        }

        // After the component pass so a forged max_stack_size cannot widen the ceiling (ItemProperties
        // allows 1 to 99).
        int max = cleaned.maxStackSize();
        if (cleaned.amount() > max) {
            removed.add("amount " + cleaned.amount() + " over max " + max);
            cleaned = cleaned.withAmount(max);
        }
        return cleaned;
    }
}
