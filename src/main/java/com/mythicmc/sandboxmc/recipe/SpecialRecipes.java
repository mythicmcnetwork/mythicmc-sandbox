package com.mythicmc.sandboxmc.recipe;

import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.color.DyeColor;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.*;
import net.minestom.server.item.enchant.Enchantment;

import java.util.*;

/** Component-sensitive vanilla recipes cannot be represented as a fixed result stack. */
final class SpecialRecipes {
    private SpecialRecipes() {}
    static void requireSupported(String type) {
        switch (type) {
            case "crafting_dye", "crafting_imbue", "crafting_decorated_pot", "crafting_special_bannerduplicate",
                    "crafting_special_bookcloning", "crafting_special_firework_rocket", "crafting_special_firework_star",
                    "crafting_special_firework_star_fade", "crafting_special_mapextending", "crafting_special_repairitem",
                    "crafting_special_shielddecoration" -> { }
            default -> throw new IllegalArgumentException("Unsupported vanilla recipe type: " + type);
        }
    }
    static VanillaRecipes.Match match(VanillaRecipes.Definition r, List<ItemStack> grid, int width) {
        var used = grid.stream().filter(i -> !i.isAir()).toList();
        if (used.isEmpty()) return null;
        ItemStack output = switch (r.type) {
            case "crafting_dye" -> dye(r, used);
            case "crafting_imbue" -> imbue(r, grid, width);
            case "crafting_decorated_pot" -> pot(r, grid, width);
            case "crafting_special_bannerduplicate" -> banner(r, used);
            case "crafting_special_bookcloning" -> book(r, used);
            case "crafting_special_firework_rocket" -> rocket(r, used);
            case "crafting_special_firework_star" -> star(r, used);
            case "crafting_special_firework_star_fade" -> fade(r, used);
            case "crafting_special_mapextending" -> map(r, grid, width);
            case "crafting_special_repairitem" -> repair(used);
            case "crafting_special_shielddecoration" -> shield(r, used);
            default -> ItemStack.AIR;
        };
        if (output.isAir()) return null;
        var remaining = new ArrayList<>(r.consume(grid, output).remaining());
        if (r.type.equals("crafting_special_bannerduplicate") || r.type.equals("crafting_special_bookcloning")) {
            for (int i = 0; i < grid.size(); i++) {
                var item = grid.get(i);
                boolean original = r.type.equals("crafting_special_bookcloning")
                        ? r.input("source").contains(item.material())
                        : !item.get(DataComponents.BANNER_PATTERNS, new BannerPatterns(List.of())).layers().isEmpty();
                if (original) remaining.set(i, item.withAmount(1));
            }
        }
        return new VanillaRecipes.Match(r, output, List.copyOf(remaining));
    }
    private static ItemStack only(List<ItemStack> items, Set<Material> accepted) {
        var found = items.stream().filter(i -> accepted.contains(i.material())).toList();
        return found.size() == 1 ? found.getFirst() : ItemStack.AIR;
    }
    private static DyeColor dye(ItemStack item) {
        String name = item.material().key().value();
        return name.endsWith("_dye") ? DyeColor.valueOf(name.substring(0, name.length() - 4).toUpperCase(Locale.ROOT)) : null;
    }
    private static List<RGBLike> colors(List<ItemStack> items) {
        return items.stream().map(SpecialRecipes::dye).filter(Objects::nonNull).map(d -> (RGBLike) d.fireworkColor()).toList();
    }
    private static ItemStack dye(VanillaRecipes.Definition r, List<ItemStack> items) {
        var target = only(items, r.input("target"));
        var dyes = items.stream().filter(i -> r.input("dye").contains(i.material())).toList();
        if (target.isAir() || dyes.isEmpty() || dyes.size() + 1 != items.size()) return ItemStack.AIR;
        var colors = new ArrayList<RGBLike>();
        if (target.has(DataComponents.DYED_COLOR)) colors.add(target.get(DataComponents.DYED_COLOR));
        dyes.forEach(i -> colors.add(dye(i).color()));
        int red = 0, green = 0, blue = 0, brightness = 0;
        for (var color : colors) {
            red += color.red(); green += color.green(); blue += color.blue();
            brightness += Math.max(color.red(), Math.max(color.green(), color.blue()));
        }
        red /= colors.size(); green /= colors.size(); blue /= colors.size();
        float max = Math.max(red, Math.max(green, blue));
        float gain = max == 0 ? 0 : (float) brightness / colors.size() / max;
        return target.withAmount(1).with(DataComponents.DYED_COLOR, new Color((int)(red * gain), (int)(green * gain), (int)(blue * gain)));
    }
    private static ItemStack imbue(VanillaRecipes.Definition r, List<ItemStack> grid, int width) {
        if (width != 3 || grid.size() != 9) return ItemStack.AIR;
        for (int i = 0; i < 9; i++) if (!r.input(i == 4 ? "source" : "material").contains(grid.get(i).material())) return ItemStack.AIR;
        var potion = grid.get(4).get(DataComponents.POTION_CONTENTS);
        return potion == null ? r.result : r.result.with(DataComponents.POTION_CONTENTS, potion);
    }
    private static ItemStack pot(VanillaRecipes.Definition r, List<ItemStack> grid, int width) {
        if (width != 3) return ItemStack.AIR;
        String[] fields = {null, "back", null, "left", null, "right", null, "front", null};
        for (int i = 0; i < 9; i++)
            if (fields[i] == null ? !grid.get(i).isAir() : !r.input(fields[i]).contains(grid.get(i).material())) return ItemStack.AIR;
        return r.result.with(DataComponents.POT_DECORATIONS, new PotDecorations(grid.get(1).material(), grid.get(3).material(), grid.get(5).material(), grid.get(7).material()));
    }
    private static ItemStack banner(VanillaRecipes.Definition r, List<ItemStack> items) {
        if (items.size() != 2 || items.stream().anyMatch(i -> !r.input("banner").contains(i.material()))) return ItemStack.AIR;
        ItemStack decorated = ItemStack.AIR;
        for (var item : items) {
            int layers = item.get(DataComponents.BANNER_PATTERNS, new BannerPatterns(List.of())).layers().size();
            if (layers > 6) return ItemStack.AIR;
            if (layers > 0) { if (!decorated.isAir()) return ItemStack.AIR; decorated = item; }
        }
        return decorated.withAmount(1);
    }
    private static ItemStack book(VanillaRecipes.Definition r, List<ItemStack> items) {
        var original = only(items, r.input("source"));
        var book = original.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (book == null || book.generation() >= 2 || items.size() < 2) return ItemStack.AIR;
        if (items.stream().filter(i -> i != original).anyMatch(i -> !r.input("material").contains(i.material()))) return ItemStack.AIR;
        return original.withAmount(items.size() - 1).with(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(book.title(), book.author(), book.generation() + 1, book.pages(), book.resolved()));
    }
    private static ItemStack rocket(VanillaRecipes.Definition r, List<ItemStack> items) {
        int paper = 0, fuel = 0;
        var explosions = new ArrayList<FireworkExplosion>();
        for (var item : items) {
            if (r.input("shell").contains(item.material())) paper++;
            else if (r.input("fuel").contains(item.material())) fuel++;
            else if (r.input("star").contains(item.material())) { var star = item.get(DataComponents.FIREWORK_EXPLOSION); if (star != null) explosions.add(star); }
            else return ItemStack.AIR;
        }
        return paper == 1 && fuel > 0 && fuel <= 3 ? r.result.with(DataComponents.FIREWORKS, new FireworkList(fuel, explosions)) : ItemStack.AIR;
    }
    private static ItemStack star(VanillaRecipes.Definition r, List<ItemStack> items) {
        int fuel = 0, trail = 0, twinkle = 0, shapes = 0;
        var shape = FireworkExplosion.Shape.SMALL_BALL;
        var colors = colors(items);
        for (var item : items) {
            if (r.input("dye").contains(item.material())) continue;
            if (r.input("fuel").contains(item.material())) fuel++;
            else if (r.input("trail").contains(item.material())) trail++;
            else if (r.input("twinkle").contains(item.material())) twinkle++;
            else {
                boolean found = false;
                for (var entry : r.json.getAsJsonObject("shapes").entrySet()) {
                    var shapeItem = entry.getValue().getAsString();
                    boolean match = shapeItem.equals("#minecraft:skulls") ? item.material().key().value().endsWith("_head") || item.material().key().value().endsWith("_skull") : item.material() == VanillaRecipes.material(shapeItem);
                    if (match) { shape = FireworkExplosion.Shape.valueOf(entry.getKey().toUpperCase(Locale.ROOT)); shapes++; found = true; break; }
                }
                if (!found) return ItemStack.AIR;
            }
        }
        return fuel == 1 && trail <= 1 && twinkle <= 1 && shapes <= 1 && !colors.isEmpty()
                ? r.result.with(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(shape, colors, List.of(), trail == 1, twinkle == 1)) : ItemStack.AIR;
    }
    private static ItemStack fade(VanillaRecipes.Definition r, List<ItemStack> items) {
        var target = only(items, r.input("target"));
        var explosion = target.get(DataComponents.FIREWORK_EXPLOSION);
        var colors = colors(items);
        return explosion != null && !colors.isEmpty() && colors.size() + 1 == items.size()
                ? target.withAmount(1).with(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(explosion.shape(), explosion.colors(), colors, explosion.hasTrail(), explosion.hasTwinkle())) : ItemStack.AIR;
    }
    private static ItemStack map(VanillaRecipes.Definition r, List<ItemStack> grid, int width) {
        if (width != 3) return ItemStack.AIR;
        for (int i = 0; i < 9; i++) if (!r.input(i == 4 ? "map" : "material").contains(grid.get(i).material())) return ItemStack.AIR;
        return grid.get(4).has(DataComponents.MAP_ID) ? grid.get(4).withAmount(1).with(DataComponents.MAP_POST_PROCESSING, MapPostProcessing.SCALE) : ItemStack.AIR;
    }
    private static ItemStack repair(List<ItemStack> items) {
        if (items.size() != 2) return ItemStack.AIR;
        var a = items.get(0); var b = items.get(1);
        if (a.material() != b.material() || a.amount() != 1 || b.amount() != 1
                || !a.has(DataComponents.MAX_DAMAGE) || !b.has(DataComponents.MAX_DAMAGE)) return ItemStack.AIR;
        int max = Math.max(a.get(DataComponents.MAX_DAMAGE), b.get(DataComponents.MAX_DAMAGE));
        int durability = a.get(DataComponents.MAX_DAMAGE) - a.get(DataComponents.DAMAGE, 0)
                + b.get(DataComponents.MAX_DAMAGE) - b.get(DataComponents.DAMAGE, 0) + max * 5 / 100;
        var curses = EnchantmentList.EMPTY;
        for (var curse : List.of(Enchantment.BINDING_CURSE, Enchantment.VANISHING_CURSE)) {
            int level = Math.max(a.get(DataComponents.ENCHANTMENTS, EnchantmentList.EMPTY).level(curse), b.get(DataComponents.ENCHANTMENTS, EnchantmentList.EMPTY).level(curse));
            if (level > 0) curses = curses.with(curse, level);
        }
        return ItemStack.of(a.material()).with(DataComponents.MAX_DAMAGE, max).with(DataComponents.DAMAGE, Math.max(0, max - durability)).with(DataComponents.ENCHANTMENTS, curses);
    }
    private static ItemStack shield(VanillaRecipes.Definition r, List<ItemStack> items) {
        if (items.size() != 2) return ItemStack.AIR;
        var shield = only(items, r.input("target")); var banner = only(items, r.input("banner"));
        if (shield.isAir() || banner.isAir() || shield.has(DataComponents.BASE_COLOR)
                || !shield.get(DataComponents.BANNER_PATTERNS, new BannerPatterns(List.of())).layers().isEmpty()) return ItemStack.AIR;
        String color = banner.material().key().value().replace("_banner", "").toUpperCase(Locale.ROOT);
        return shield.withAmount(1).with(DataComponents.BASE_COLOR, DyeColor.valueOf(color))
                .with(DataComponents.BANNER_PATTERNS, banner.get(DataComponents.BANNER_PATTERNS, new BannerPatterns(List.of())));
    }
}
