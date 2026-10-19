package com.mythicmc.sandboxmc.house;

import net.minestom.server.item.Material;

public record PendingReview(java.util.UUID owner, int slot, String name, Material icon, long submittedAt) {
}
