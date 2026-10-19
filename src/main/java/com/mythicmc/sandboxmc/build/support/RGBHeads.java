package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.core.gui.support.SkinCache;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.network.player.ResolvableProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RGBHeads {
    private static final Logger LOG = LoggerFactory.getLogger(RGBHeads.class);

    private RGBHeads() {}

    public static Map<Color, String> SKIN_VALUES_BY_COLOR = new HashMap<>();
    static {
        String resourceFile = "hexcolors.txt";
        try {
            InputStream stream = RGBHeads.class.getClassLoader().getResourceAsStream(resourceFile);
            List<String> lines = new String(stream.readAllBytes()).lines().toList();
            for (String line : lines) {
                String[] split = line.split(" ");
                int rgb = Integer.parseInt(split[0]);
                Color color = new Color(rgb);

                String skinUrlPart = split[1];
                String skinValue = skinValueFromUrlPart(skinUrlPart);

                SKIN_VALUES_BY_COLOR.put(color, skinValue);
            }
        } catch (Throwable t) {
            LOG.error("Error loading " + resourceFile, t);
        }
    }

    public static String getClosestSkinValue(RGBLike color) {
        RGBLike closest = ColorUtils.closestRGB(color, SKIN_VALUES_BY_COLOR.keySet());
        return SKIN_VALUES_BY_COLOR.get(new Color(closest));
    }

    public static ItemBuilder2 getClosestHead(RGBLike color) {
        String skinValue = getClosestSkinValue(color);
        ResolvableProfile head = SkinCache.toHead(skinValue);
        return MenuStack.ofHead(head);
    }

    private static String skinValueFromUrlPart(String urlPart) {
        JsonObject json = new JsonObject();

        JsonObject textures = new JsonObject();
        json.add("textures", textures);

        JsonObject skin = new JsonObject();
        textures.add("SKIN", skin);

        skin.addProperty("url", "https://textures.minecraft.net/texture/" + urlPart);

        return Base64.getEncoder().encodeToString(json.toString().getBytes(StandardCharsets.UTF_8));
    }
}
