package com.mythicmc.sandboxmc.recipe;

import com.google.gson.*;
import net.minestom.server.MinecraftServer;
import net.minestom.server.codec.Transcoder;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.item.component.ArmorTrim;
import net.minestom.server.recipe.*;
import net.minestom.server.recipe.display.*;
import net.minestom.server.registry.RegistryTranscoder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The pinned vanilla data is the authority for ingredients, counts, groups and cooking times. */
public final class VanillaRecipes {
    private static final Map<RecipeManager, VanillaRecipes> INSTALLED = new WeakHashMap<>();
    public static synchronized VanillaRecipes current() {
        return INSTALLED.computeIfAbsent(MinecraftServer.getRecipeManager(), _ -> {
            var recipes = new VanillaRecipes(); recipes.register(); return recipes;
        });
    }
    public record Match(Definition recipe, ItemStack result, List<ItemStack> remaining) {}
    public final List<Definition> recipes;
    private final Map<String, Set<Material>> tags = new HashMap<>();
    private final Map<RecipeDisplay, Definition> displays = new HashMap<>();
    private final Map<String, List<Definition>> byType = new HashMap<>();

    public VanillaRecipes() {
        try (var stream = Objects.requireNonNull(getClass().getResourceAsStream("/vanilla/recipes-26.2.json"));
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            for (var entry : root.getAsJsonObject("item_tags").entrySet()) {
                var materials = new LinkedHashSet<Material>();
                for (var value : entry.getValue().getAsJsonArray()) materials.add(material(value.getAsString()));
                tags.put("minecraft:" + entry.getKey(), Collections.unmodifiableSet(materials));
            }
            var definitions = new ArrayList<Definition>();
            for (var entry : root.getAsJsonObject("recipes").entrySet()) {
                var recipe = new Definition(entry.getKey(), entry.getValue().getAsJsonObject());
                definitions.add(recipe);
                byType.computeIfAbsent(recipe.type, _ -> new ArrayList<>()).add(recipe);
                for (var display : recipe.createRecipeDisplays()) displays.put(display, recipe);
            }
            recipes = List.copyOf(definitions);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public void register() { recipes.forEach(MinecraftServer.getRecipeManager()::addRecipe); }
    public Definition displayed(RecipeDisplay display) { return displays.get(display); }
    public List<Definition> type(String type) { return byType.getOrDefault(type, List.of()); }
    public boolean tagged(Material item, String tag) { return tags.getOrDefault("minecraft:" + tag, Set.of()).contains(item); }

    static Material material(String name) { return Objects.requireNonNull(Material.fromKey(name), "Unknown vanilla item: " + name); }
    Set<Material> ingredient(JsonElement value) {
        if (value == null || value.isJsonNull()) return Set.of();
        if (value.isJsonArray()) {
            var all = new LinkedHashSet<Material>();
            for (var part : value.getAsJsonArray()) all.addAll(ingredient(part));
            return Set.copyOf(all);
        }
        String key = value.getAsString();
        return key.startsWith("#") ? Objects.requireNonNull(tags.get(key.substring(1)), key) : Set.of(material(key));
    }

    public Match craft(List<ItemStack> grid, int width) {
        for (var recipe : recipes) {
            if (!recipe.type.startsWith("crafting_")) continue;
            Match match = recipe.match(grid, width);
            if (match != null) return match;
        }
        return null;
    }
    public Definition cooking(String type, ItemStack input) {
        return type(type).stream().filter(r -> r.inputs.getFirst().contains(input.material())).findFirst().orElse(null);
    }
    public List<Definition> stonecutting(ItemStack input) {
        return type("stonecutting").stream().filter(r -> r.inputs.getFirst().contains(input.material())).toList();
    }
    public Match smithing(List<ItemStack> grid) {
        for (String type : List.of("smithing_transform", "smithing_trim"))
            for (var recipe : type(type)) {
                if (!recipe.inputs.get(0).contains(grid.get(0).material())
                        || !recipe.inputs.get(1).contains(grid.get(1).material())
                        || !recipe.inputs.get(2).contains(grid.get(2).material())) continue;
                ItemStack result;
                if (type.equals("smithing_transform")) result = grid.get(1).withMaterial(recipe.result.material()).withAmount(recipe.result.amount());
                else {
                    var trimMaterial = grid.get(2).get(DataComponents.PROVIDES_TRIM_MATERIAL);
                    if (trimMaterial == null) continue;
                    var trim = new ArmorTrim(trimMaterial, RegistryKey.unsafeOf(recipe.json.get("pattern").getAsString()));
                    if (trim.equals(grid.get(1).get(DataComponents.TRIM))) continue;
                    result = grid.get(1).withAmount(1).with(DataComponents.TRIM, trim);
                }
                return recipe.consume(grid, result);
            }
        return null;
    }

    public static ItemStack remainder(ItemStack input) {
        // Crafting remainders differ from the use_remainder component (e.g. mushroom stew).
        return switch (input.material().key().value()) {
            case "milk_bucket", "water_bucket", "lava_bucket", "powder_snow_bucket" -> ItemStack.of(Material.BUCKET);
            case "honey_bottle", "dragon_breath" -> ItemStack.of(Material.GLASS_BOTTLE);
            default -> ItemStack.AIR;
        };
    }

    public final class Definition implements Recipe {
        public final String id, type;
        public final JsonObject json;
        public final List<Set<Material>> inputs;
        public final ItemStack result;
        public final int width, height, cookingTicks;
        public final float experience;
        private final List<RecipeDisplay> recipeDisplays;

        Definition(String id, JsonObject json) {
            this.id = id; this.json = json;
            type = json.get("type").getAsString().replace("minecraft:", "");
            result = json.has("result") ? ItemStack.CODEC.decode(new RegistryTranscoder<>(Transcoder.JSON, MinecraftServer.process()), json.get("result")).orElseThrow(id) : ItemStack.AIR;
            cookingTicks = json.has("cookingtime") ? json.get("cookingtime").getAsInt() : type.equals("smelting") ? 200 : 100;
            experience = json.has("experience") ? json.get("experience").getAsFloat() : 0;
            var slots = new ArrayList<Set<Material>>();
            int w = 0, h = 0;
            switch (type) {
                case "crafting_shaped" -> {
                    var pattern = json.getAsJsonArray("pattern");
                    h = pattern.size(); w = pattern.get(0).getAsString().length();
                    for (var row : pattern) for (char key : row.getAsString().toCharArray())
                        slots.add(key == ' ' ? Set.of() : ingredient(json.getAsJsonObject("key").get(String.valueOf(key))));
                }
                case "crafting_shapeless" -> { for (var input : json.getAsJsonArray("ingredients")) slots.add(ingredient(input)); }
                case "crafting_transmute" -> { slots.add(ingredient(json.get("input"))); slots.add(ingredient(json.get("material"))); }
                case "smelting", "blasting", "smoking", "campfire_cooking", "stonecutting" -> slots.add(ingredient(json.get("ingredient")));
                case "smithing_transform", "smithing_trim" -> {
                    slots.add(ingredient(json.get("template"))); slots.add(ingredient(json.get("base"))); slots.add(ingredient(json.get("addition")));
                }
                default -> SpecialRecipes.requireSupported(type);
            }
            inputs = List.copyOf(slots); width = w; height = h;
            recipeDisplays = makeDisplays();
        }
        public Set<Material> input(String field) { return ingredient(json.get(field)); }
        public Match consume(List<ItemStack> grid, ItemStack output) {
            return new Match(this, output, grid.stream().map(item -> item.isAir() ? ItemStack.AIR : remainder(item)).toList());
        }
        Match match(List<ItemStack> grid, int size) {
            if (width > 0) {
                for (int y = 0; y <= size - height; y++) for (int x = 0; x <= size - width; x++)
                    for (boolean mirror : new boolean[]{false, true}) {
                        boolean valid = true;
                        for (int i = 0; i < grid.size(); i++) {
                            int dx = i % size - x, dy = i / size - y;
                            var accepted = dx >= 0 && dx < width && dy >= 0 && dy < height
                                    ? inputs.get(dy * width + (mirror ? width - 1 - dx : dx)) : Set.<Material>of();
                            if (accepted.isEmpty() ? !grid.get(i).isAir() : !accepted.contains(grid.get(i).material())) { valid = false; break; }
                        }
                        if (valid) return consume(grid, result);
                    }
                return null;
            }
            if (type.equals("crafting_transmute")) {
                var used = grid.stream().filter(i -> !i.isAir()).toList();
                var sources = used.stream().filter(i -> inputs.getFirst().contains(i.material())).toList();
                if (sources.size() != 1) return null;
                var source = sources.getFirst();
                if (used.stream().filter(i -> i != source).anyMatch(i -> !inputs.get(1).contains(i.material()))) return null;
                int count = used.size() - 1;
                int min = json.has("material_count") ? json.getAsJsonObject("material_count").get("min").getAsInt() : 1;
                int max = json.has("material_count") ? json.getAsJsonObject("material_count").get("max").getAsInt() : 1;
                boolean copies = json.has("add_material_count_to_result") && json.get("add_material_count_to_result").getAsBoolean();
                if (count < min || count > max || !copies && source.material() == result.material()) return null;
                return consume(grid, source.withMaterial(result.material()).withAmount(result.amount() + (copies ? count : 0)));
            }
            if (type.equals("crafting_shapeless")) {
                var used = grid.stream().filter(i -> !i.isAir()).toList();
                if (used.size() != inputs.size() || !assign(inputs, used, 0, new boolean[used.size()])) return null;
                return consume(grid, result);
            }
            return SpecialRecipes.match(this, grid, size);
        }
        @Override public List<RecipeDisplay> createRecipeDisplays() { return recipeDisplays; }
        @Override public String recipeBookGroup() { return json.has("group") ? json.get("group").getAsString() : null; }
        @Override public RecipeBookCategory recipeBookCategory() {
            String category = json.has("category") ? json.get("category").getAsString() : "misc";
            return switch (type) {
                case "smelting" -> category.equals("food") ? RecipeBookCategory.FURNACE_FOOD : category.equals("blocks") ? RecipeBookCategory.FURNACE_BLOCKS : RecipeBookCategory.FURNACE_MISC;
                case "blasting" -> category.equals("blocks") ? RecipeBookCategory.BLAST_FURNACE_BLOCKS : RecipeBookCategory.BLAST_FURNACE_MISC;
                case "smoking" -> RecipeBookCategory.SMOKER_FOOD;
                case "campfire_cooking" -> RecipeBookCategory.CAMPFIRE;
                case "stonecutting" -> RecipeBookCategory.STONECUTTER;
                case "smithing_transform", "smithing_trim" -> RecipeBookCategory.SMITHING;
                default -> switch (category) {
                    case "building" -> RecipeBookCategory.CRAFTING_BUILDING_BLOCKS;
                    case "redstone" -> RecipeBookCategory.CRAFTING_REDSTONE;
                    case "equipment" -> RecipeBookCategory.CRAFTING_EQUIPMENT;
                    default -> RecipeBookCategory.CRAFTING_MISC;
                };
            };
        }
        @Override public List<Ingredient> craftingRequirements() {
            return type.startsWith("crafting_") && !inputs.isEmpty()
                    ? inputs.stream().filter(i -> !i.isEmpty()).map(i -> new Ingredient(List.copyOf(i))).toList() : null;
        }
        @Override public Map<RecipeProperty, List<Material>> itemProperties() {
            return switch (type) {
                case "smelting" -> Map.of(RecipeProperty.FURNACE_INPUT, List.copyOf(inputs.getFirst()));
                case "blasting" -> Map.of(RecipeProperty.BLAST_FURNACE_INPUT, List.copyOf(inputs.getFirst()));
                case "smoking" -> Map.of(RecipeProperty.SMOKER_INPUT, List.copyOf(inputs.getFirst()));
                case "campfire_cooking" -> Map.of(RecipeProperty.CAMPFIRE_INPUT, List.copyOf(inputs.getFirst()));
                case "smithing_transform", "smithing_trim" -> Map.of(RecipeProperty.SMITHING_TEMPLATE, List.copyOf(inputs.get(0)), RecipeProperty.SMITHING_BASE, List.copyOf(inputs.get(1)), RecipeProperty.SMITHING_ADDITION, List.copyOf(inputs.get(2)));
                default -> Map.of();
            };
        }
        private SlotDisplay trimDisplay() {
            // The pinned SmithingTrim display codec encodes a slot where 26.2 expects a
            // registry holder. Concrete trimmed item variants use the valid item-template
            // codec and keep the recipe visible without that malformed demo payload.
            var material = inputs.get(2).stream().map(ItemStack::of)
                    .map(i -> i.get(DataComponents.PROVIDES_TRIM_MATERIAL)).filter(Objects::nonNull)
                    .findFirst().orElseThrow();
            var trim = new ArmorTrim(material, RegistryKey.unsafeOf(json.get("pattern").getAsString()));
            return new SlotDisplay.Composite(inputs.get(1).stream()
                    .map(base -> (SlotDisplay) new SlotDisplay.ItemStack(ItemStack.of(base).with(DataComponents.TRIM, trim))).toList());
        }
        private List<RecipeDisplay> makeDisplays() {
            var resultDisplay = new SlotDisplay.ItemStack(result);
            var station = new SlotDisplay.Item(Material.CRAFTING_TABLE);
            var ingredients = inputs.stream().map(VanillaRecipes::display).toList();
            return switch (type) {
                case "crafting_shaped" -> List.of(new RecipeDisplay.CraftingShaped(width, height, ingredients, resultDisplay, station));
                case "crafting_shapeless", "crafting_transmute" -> List.of(new RecipeDisplay.CraftingShapeless(ingredients, resultDisplay, station));
                case "smelting", "blasting", "smoking", "campfire_cooking" -> List.of(new RecipeDisplay.Furnace(ingredients.getFirst(), SlotDisplay.AnyFuel.INSTANCE, resultDisplay,
                        new SlotDisplay.Item(switch(type) { case "blasting" -> Material.BLAST_FURNACE; case "smoking" -> Material.SMOKER; case "campfire_cooking" -> Material.CAMPFIRE; default -> Material.FURNACE; }), cookingTicks, experience));
                case "stonecutting" -> List.of(new RecipeDisplay.Stonecutter(ingredients.getFirst(), resultDisplay, new SlotDisplay.Item(Material.STONECUTTER)));
                case "smithing_transform", "smithing_trim" -> List.of(new RecipeDisplay.Smithing(ingredients.get(0), ingredients.get(1), ingredients.get(2),
                        type.equals("smithing_trim") ? trimDisplay() : resultDisplay,
                        new SlotDisplay.Item(Material.SMITHING_TABLE)));
                default -> List.of(); // Dynamic recipes have no fixed output until their components are supplied.
            };
        }
    }
    private static SlotDisplay display(Set<Material> ingredient) {
        if (ingredient.isEmpty()) return SlotDisplay.Empty.INSTANCE;
        if (ingredient.size() == 1) return new SlotDisplay.Item(ingredient.iterator().next());
        return new SlotDisplay.Composite(ingredient.stream().map(m -> (SlotDisplay) new SlotDisplay.Item(m)).toList());
    }
    private static boolean assign(List<Set<Material>> inputs, List<ItemStack> items, int at, boolean[] used) {
        if (at == inputs.size()) return true;
        for (int i = 0; i < items.size(); i++) if (!used[i] && inputs.get(at).contains(items.get(i).material())) {
            used[i] = true;
            if (assign(inputs, items, at + 1, used)) return true;
            used[i] = false;
        }
        return false;
    }
}
