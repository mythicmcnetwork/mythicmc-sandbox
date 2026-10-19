package com.mythicmc.sandboxmc.build.patterns.impl.gradient;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Colour is the average of each block's texture (build/blockcolors.json, baked from the client textures).
 * Matching and blending happen in OkLab, where distance tracks perceived difference; in RGB the
 * nearest colour to a mid grey is often a saturated block that averages out.
 */
public final class GradientPalette {
    private static final Logger LOGGER = LoggerFactory.getLogger(GradientPalette.class);
    private static final String COLORS_RESOURCE = "/build/blockcolors.json";

    private static final List<String> TEXTURE_SUFFIXES = List.of("", "_top", "_side", "_front", "_0", "_1");

    private static final List<String> NEVER = List.of(
            // Not placeable as scenery, or outright dangerous to scatter.
            "SPAWNER", "COMMAND_BLOCK", "STRUCTURE", "JIGSAW", "BARRIER",
            "BEDROCK", "PORTAL", "BUDDING_AMETHYST", "SUSPICIOUS", "INFESTED",
            "REINFORCED_DEEPSLATE", "TNT", "SPONGE", "DRAGON_EGG", "TURTLE_EGG",
            // Ores, metals and gems: they read as loot, and half of them are shiny.
            "_ORE", "ANCIENT_DEBRIS", "RAW_", "GOLD_BLOCK", "IRON_BLOCK", "COPPER",
            "DIAMOND_BLOCK", "EMERALD_BLOCK", "NETHERITE_BLOCK", "LAPIS_BLOCK",
            "REDSTONE_BLOCK", "AMETHYST",
            // Workstations and furniture: they have a front, so a wall of them looks wrong.
            "TABLE", "FURNACE", "ANVIL", "BEACON", "BELL", "BOOKSHELF", "BARREL", "CHEST",
            "COMPOSTER", "CONDUIT", "CRAFTER", "CRAFTING", "DECORATED_POT", "DISPENSER",
            "DROPPER", "GRINDSTONE", "HOPPER", "JUKEBOX", "LECTERN", "LODESTONE", "LOOM",
            "NOTE_BLOCK", "OBSERVER", "PISTON", "RESPAWN", "SCULK", "SHULKER", "SMOKER",
            "STONECUTTER", "TARGET", "VAULT",
            // Glazed terracotta is a picture, not a colour: a wall of it is a pattern.
            "GLAZED",
            // Organic oddities: fine on purpose, never as an automatic pick.
            "CAKE", "CORAL", "DRIED_KELP", "EGG", "FROGSPAWN", "HAY", "HONEY", "BEE",
            "MELON", "MUSHROOM", "PUMPKIN", "SLIME", "SNIFFER", "WART");

    /** Matched by name, not geometry: collision boxes do not separate full cube from nearly full. */
    private static final List<String> NOT_A_CUBE = List.of(
            "STAIRS", "SLAB", "FENCE", "WALL", "DOOR", "GATE", "PANE", "BARS", "SIGN",
            "BANNER", "BUTTON", "PRESSURE_PLATE", "TORCH", "CANDLE", "CARPET", "RAIL",
            "LADDER", "VINE", "HEAD", "SKULL", "POT", "CHAIN", "LANTERN", "CAMPFIRE",
            "BED", "LEAVES", "SAPLING", "FLOWER", "FERN", "ROOTS", "FUNGUS",
            "SPROUTS", "BUSH", "LILY", "CACTUS", "BAMBOO", "SCAFFOLDING",
            "TRIPWIRE", "LEVER", "REPEATER", "COMPARATOR", "DAYLIGHT", "END_ROD",
            "AMETHYST_CLUSTER", "BUD", "DRIPLEAF", "AZALEA", "MOSS_CARPET", "SEAGRASS",
            "KELP", "PICKLE", "ANCHOR", "CAULDRON", "HOPPER", "BREWING", "ENCHANTING",
            "FLOWERBED", "SEGMENT", "SHELF");

    /** Exact names, so banning the snow layer does not also ban the snow block. */
    private static final List<String> NOT_A_CUBE_EXACT = List.of(
            "SNOW", "POWDER_SNOW", "FARMLAND", "DIRT_PATH", "SHORT_GRASS", "TALL_GRASS",
            "SEAGRASS", "TALL_SEAGRASS",
            // As a substring this banned every LIGHT_BLUE_ and LIGHT_GRAY_ block.
            "LIGHT");

    private GradientPalette() {
    }

    private record Swatch(Block block, double[] lab) {
    }

    private static volatile Map<String, int[]> textureColors;
    private static volatile List<Swatch> swatches;

    private static Map<String, int[]> textureColors() {
        Map<String, int[]> cached = textureColors;
        if (cached != null) {
            return cached;
        }
        Type type = new TypeToken<Map<String, int[]>>() {}.getType();
        try (InputStream in = GradientPalette.class.getResourceAsStream(COLORS_RESOURCE)) {
            if (in == null) {
                LOGGER.error("Missing {}: gradients will have no colours to work with.", COLORS_RESOURCE);
                cached = Map.of();
            } else {
                cached = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), type);
            }
        } catch (Exception e) {
            LOGGER.error("Could not read {}: {}", COLORS_RESOURCE, e.getMessage());
            cached = Map.of();
        }
        textureColors = cached;
        return cached;
    }

    public static int[] rgb(Block block) {
        if (block == null || block.air()) {
            return null;
        }
        Map<String, int[]> colors = textureColors();
        String name = plainName(block);

        int[] color = lookup(colors, name);
        if (color != null) {
            return color;
        }
        // A few blocks are named for the block and their texture for the material: snow_block is
        // drawn by snow.png. Try the bare material before giving up.
        if (name.endsWith("_block")) {
            return lookup(colors, name.substring(0, name.length() - "_block".length()));
        }
        return null;
    }

    private static int[] lookup(Map<String, int[]> colors, String name) {
        for (String suffix : TEXTURE_SUFFIXES) {
            int[] color = colors.get(name + suffix);
            if (color != null) {
                return color;
            }
        }
        return null;
    }

    private static List<Swatch> swatches() {
        List<Swatch> cached = swatches;
        if (cached != null) {
            return cached;
        }

        List<Swatch> built = new ArrayList<>();
        for (Material material : Material.values()) {
            Block block = material.block();
            if (block == null || !isBuildFriendly(block)) {
                continue;
            }
            int[] rgb = rgb(block);
            if (rgb != null) {
                built.add(new Swatch(block, toLab(rgb[0], rgb[1], rgb[2])));
            }
        }

        cached = List.copyOf(built);
        swatches = cached;
        return cached;
    }

    public static int size() {
        return swatches().size();
    }

    public static Block nearest(int red, int green, int blue) {
        return nearestTo(toLab(red, green, blue));
    }

    private static Block nearestTo(double[] lab) {
        Swatch nearest = nearestSwatch(lab, List.of());
        return nearest == null ? null : nearest.block();
    }

    /**
     * The fade from one colour to the other, every block distinct. Samples per slot would give four
     * stone and five deepslate between those two, so the walk is much finer than the row and keeps a
     * block the first time it turns up. Above maxSize the list is thinned evenly; below it the widest
     * gap is split until the closest unused block is further from the gap than its neighbours, so a
     * fade can come up short. minSize skips that check, and equal sizes skip it entirely.
     */
    public static List<Block> ramp(int fromRgb, int toRgb, int minSize, int maxSize) {
        double[] from = toLab((fromRgb >> 16) & 0xFF, (fromRgb >> 8) & 0xFF, fromRgb & 0xFF);
        double[] to = toLab((toRgb >> 16) & 0xFF, (toRgb >> 8) & 0xFF, toRgb & 0xFF);

        List<Swatch> picked = walk(from, to, maxSize);
        if (picked.isEmpty()) {
            return List.of();
        }
        if (picked.size() > maxSize) {
            picked = thinned(picked, maxSize);
        }
        fill(picked, to, minSize, maxSize);

        List<Block> blocks = new ArrayList<>(picked.size());
        for (Swatch swatch : picked) {
            blocks.add(swatch.block());
        }
        return List.copyOf(blocks);
    }

    private static List<Swatch> walk(double[] from, double[] to, int maxSize) {
        int samples = Math.max(maxSize, 1) * 16;
        List<Swatch> picked = new ArrayList<>();
        double[] mixed = new double[3];
        for (int i = 0; i <= samples; ++i) {
            double fraction = (double) i / samples;
            for (int c = 0; c < 3; ++c) {
                mixed[c] = from[c] + (to[c] - from[c]) * fraction;
            }
            Swatch nearest = nearestSwatch(mixed, List.of());
            if (nearest != null && !contains(picked, nearest.block())) {
                picked.add(nearest);
            }
        }
        return picked;
    }

    private static List<Swatch> thinned(List<Swatch> picked, int maxSize) {
        List<Swatch> kept = new ArrayList<>(maxSize);
        int last = picked.size() - 1;
        for (int i = 0; i < maxSize; ++i) {
            kept.add(picked.get((int) Math.round((double) i * last / (maxSize - 1))));
        }
        return kept;
    }

    private static void fill(List<Swatch> picked, double[] to, int minSize, int maxSize) {
        double[] middle = new double[3];
        while (picked.size() < maxSize) {
            // One block means both ends matched the same thing: seed the gap with the next closest to the far end.
            if (picked.size() < 2) {
                Swatch second = nearestSwatch(to, picked);
                if (second == null) {
                    return;
                }
                picked.add(second);
                continue;
            }

            int widest = 1;
            double widestDistance = -1;
            for (int i = 1; i < picked.size(); ++i) {
                double distance = distanceSq(picked.get(i - 1).lab(), picked.get(i).lab());
                if (distance > widestDistance) {
                    widestDistance = distance;
                    widest = i;
                }
            }

            double[] lower = picked.get(widest - 1).lab();
            double[] upper = picked.get(widest).lab();
            for (int c = 0; c < 3; ++c) {
                middle[c] = (lower[c] + upper[c]) / 2;
            }

            Swatch extra = nearestSwatch(middle, picked);
            if (extra == null) {
                return;
            }
            // Half the gap, squared (widestDistance already is).
            if (picked.size() >= minSize && distanceSq(extra.lab(), middle) >= widestDistance / 4) {
                return;
            }
            picked.add(widest, extra);
        }
    }

    private static Swatch nearestSwatch(double[] lab, List<Swatch> taken) {
        Swatch best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Swatch swatch : swatches()) {
            double distance = distanceSq(swatch.lab(), lab);
            if (distance >= bestDistance || contains(taken, swatch.block())) {
                continue;
            }
            bestDistance = distance;
            best = swatch;
        }
        return best;
    }

    private static boolean contains(List<Swatch> swatches, Block block) {
        for (Swatch swatch : swatches) {
            if (swatch.block().equals(block)) {
                return true;
            }
        }
        return false;
    }

    public static int packedRgb(Block block) {
        int[] rgb = rgb(block);
        if (rgb == null) {
            return 0x808080;
        }
        return (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
    }

    private static double distanceSq(double[] a, double[] b) {
        double dl = a[0] - b[0];
        double da = a[1] - b[1];
        double db = a[2] - b[2];
        return dl * dl + da * da + db * db;
    }

    private static double[] toLab(int red, int green, int blue) {
        double r = linear(red / 255.0);
        double g = linear(green / 255.0);
        double b = linear(blue / 255.0);

        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);

        return new double[]{
                0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    private static double linear(double channel) {
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    private static String plainName(Block block) {
        String name = block.name();
        int colon = name.indexOf(':');
        return colon < 0 ? name : name.substring(colon + 1);
    }

    private static boolean isBuildFriendly(Block block) {
        if (block.air() || block.liquid() || block.hasNbt()) {
            return false;
        }
        if (!block.occludes() || !block.blocksMotion()) {
            return false; // glass, leaves, plants: not a solid face to blend with
        }
        if (!block.equals(block.defaultState())) {
            return false; // one entry per block, not one per rotation
        }
        if (block.lightEmission() > 0) {
            return false; // a gradient should not quietly light the build up
        }

        String name = plainName(block).toUpperCase(Locale.ROOT);
        for (String banned : NEVER) {
            if (name.contains(banned)) {
                return false;
            }
        }
        for (String shape : NOT_A_CUBE) {
            if (name.contains(shape)) {
                return false;
            }
        }
        return !NOT_A_CUBE_EXACT.contains(name);
    }
}
