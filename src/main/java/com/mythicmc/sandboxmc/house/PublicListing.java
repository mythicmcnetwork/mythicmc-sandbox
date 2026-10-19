package com.mythicmc.sandboxmc.house;

import net.minestom.server.item.Material;

/** Every browser row is a filter and sort over one shared, cached scan of these. */
public record PublicListing(java.util.UUID owner, int slot, String name, Material icon, int visits,
                            int stars, boolean featured, SandboxCategory category, boolean staffPick,
                            long publishedAt) {
}
