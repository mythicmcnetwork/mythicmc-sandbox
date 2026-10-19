package com.mythicmc.sandboxmc.build.support;

import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import com.mythicmc.sandboxmc.text.Strings;

public final class BlockFmt {
    private BlockFmt() {
    }

    public static String getName(Block block) {
        return block == null ? Strings.text("build.support.block-fmt.air") : title(block.name());
    }

    public static String getName(Material material) {
        return material == null ? Strings.text("build.support.block-fmt.air") : title(material.name());
    }

    private static String title(String key) {
        String raw = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
        String[] parts = raw.split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase());
        }
        return out.toString();
    }
}
