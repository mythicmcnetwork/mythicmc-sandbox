package com.mythicmc.sandboxmc.house;

import net.minestom.server.item.Material;

public record HouseSummary(int slot, String name, Material icon, PublishState publish) {
}
