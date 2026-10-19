package com.mythicmc.sandboxmc.build.storage.datainworld;

import net.minestom.server.item.Material;
import com.mythicmc.sandboxmc.text.Strings;

public enum CreativeWorldSize {
    SEVEN_X_SEVEN(Material.MOSSY_COBBLESTONE_SLAB, Strings.text("build.storage.datainworld.creative-world-size.small"), 3),
    ELEVEN_X_ELEVEN(Material.MOSSY_COBBLESTONE_STAIRS, Strings.text("build.storage.datainworld.creative-world-size.medium"), 5),
    FIFTEEN_X_FIFTEEN(Material.MOSSY_COBBLESTONE_WALL, Strings.text("build.storage.datainworld.creative-world-size.large"), 7),
    NINETEEN_X_NINETEEN(Material.MOSSY_COBBLESTONE, Strings.text("build.storage.datainworld.creative-world-size.x-large"), 9)
    ;

    private final Material icon;
    private final String cuteName;
    private final int chunksRadius;

    CreativeWorldSize(Material icon, String cuteName, int chunksRadius) {
        this.icon = icon;
        this.cuteName = cuteName;
        this.chunksRadius = chunksRadius;
    }

    public Material getIcon() {
        return icon;
    }

    public String getCuteName() {
        return cuteName;
    }

    public int getChunksDiameter() {
        return chunksRadius * 2 + 1;
    }
}
