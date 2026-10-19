/*
 * Derived from net.minestom:minestom:2026.07.22-26.2 (Apache License 2.0).
 * Local change: a recipe item template is written as a component patch, not the material's resolved defaults.
 * Attribution and reasoning: META-INF/NOTICE-minestom-itemtemplate-override.txt.
 * License: META-INF/LICENSE-minestom.txt.
 */
// END SANDBOX OVERRIDE NOTICE
package net.minestom.server.item;

import net.minestom.server.codec.Codec;
import net.minestom.server.component.DataComponent;
import net.minestom.server.network.NetworkBuffer;
import net.minestom.server.network.NetworkBufferTemplate;

public interface ItemStackTemplate {
    NetworkBuffer.Type<ItemStack> NETWORK_TYPE = NetworkBufferTemplate.template(
            Material.NETWORK_TYPE, ItemStack::material,
            NetworkBuffer.VAR_INT, ItemStack::amount,
            DataComponent.PATCH_NETWORK_TYPE, ItemStack::componentPatch,
            ItemStack::of);
    Codec<ItemStack> CODEC = ItemStack.CODEC
            .orElse(Material.CODEC.transform(ItemStack::of, ItemStack::material));
}
