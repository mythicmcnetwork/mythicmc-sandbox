package com.mythicmc.sandboxmc.npc;

import net.minestom.server.color.DyeColor;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.EntityMeta;
import net.minestom.server.entity.metadata.animal.ChickenMeta;
import net.minestom.server.entity.metadata.animal.CowMeta;
import net.minestom.server.entity.metadata.animal.FoxMeta;
import net.minestom.server.entity.metadata.animal.FrogMeta;
import net.minestom.server.entity.metadata.animal.MooshroomMeta;
import net.minestom.server.entity.metadata.animal.PigMeta;
import net.minestom.server.entity.metadata.animal.RabbitMeta;
import net.minestom.server.entity.metadata.animal.SheepMeta;
import net.minestom.server.entity.metadata.animal.tameable.CatMeta;
import net.minestom.server.entity.metadata.animal.tameable.ParrotMeta;
import net.minestom.server.entity.metadata.animal.tameable.WolfMeta;
import net.minestom.server.entity.metadata.golem.ShulkerMeta;
import net.minestom.server.entity.metadata.water.AxolotlMeta;
import net.minestom.server.registry.RegistryKey;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The breed/variant catalog: decorative metadata traits (axolotl colour, cat fur, sheep wool...). Villagers are absent;
 * they have dedicated menus.
 */
public final class NpcVariants {

    public record Variant(String id, String label, String material, String color, Consumer<EntityMeta> apply) {
    }

    private record Catalog(String trait, List<Variant> variants) {
    }

    // DYE_HEX must be declared before BY_TYPE: build() reads it, and statics initialize in source order.
    private static final Map<DyeColor, String> DYE_HEX = dyeHex();

    private static final Map<EntityType, Catalog> BY_TYPE = build();

    public static boolean has(EntityType type) {
        return BY_TYPE.containsKey(type);
    }

    public static List<Variant> forType(EntityType type) {
        Catalog catalog = BY_TYPE.get(type);
        return catalog == null ? List.of() : catalog.variants();
    }

    public static String trait(EntityType type) {
        Catalog catalog = BY_TYPE.get(type);
        return catalog == null ? Strings.text("npc.npc-variants.trait.variant") : catalog.trait();
    }

    public static Optional<Variant> find(EntityType type, String id) {
        if (id == null) {
            return Optional.empty();
        }
        return forType(type).stream().filter(variant -> variant.id().equals(id)).findFirst();
    }

    public static String defaultId(EntityType type) {
        List<Variant> variants = forType(type);
        return variants.isEmpty() ? null : variants.get(0).id();
    }

    private static Variant v(String id, String label, String material, String color, Consumer<EntityMeta> apply) {
        return new Variant(id, label, material, color, apply);
    }

    /** A registry key built directly for RegistryKey-style variants, as their constant holders are package-private. */
    private static <T> RegistryKey<T> reg(String key) {
        return RegistryKey.unsafeOf(key);
    }

    private static Map<EntityType, Catalog> build() {
        Map<EntityType, Catalog> map = new LinkedHashMap<>();

        map.put(EntityType.AXOLOTL, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("LUCY", Strings.text("npc.npc-variants.label.lucy"), "minecraft:pink_dye", "#f7b6cf", m -> ((AxolotlMeta) m).setVariant(AxolotlMeta.Variant.LUCY)),
                v("WILD", Strings.text("npc.npc-variants.label.wild"), "minecraft:brown_dye", "#8a5a3b", m -> ((AxolotlMeta) m).setVariant(AxolotlMeta.Variant.WILD)),
                v("GOLD", Strings.text("npc.npc-variants.label.gold"), "minecraft:gold_ingot", "#f7d64a", m -> ((AxolotlMeta) m).setVariant(AxolotlMeta.Variant.GOLD)),
                v("CYAN", Strings.text("npc.npc-variants.label.cyan"), "minecraft:cyan_dye", "#3fb6c4", m -> ((AxolotlMeta) m).setVariant(AxolotlMeta.Variant.CYAN)),
                v("BLUE", Strings.text("npc.npc-variants.label.blue"), "minecraft:blue_dye", "#4a6cf0", m -> ((AxolotlMeta) m).setVariant(AxolotlMeta.Variant.BLUE)))));

        map.put(EntityType.CAT, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("TABBY", Strings.text("npc.npc-variants.label.tabby"), "minecraft:brown_dye", "#a67c52", m -> ((CatMeta) m).setVariant(reg("minecraft:tabby"))),
                v("BLACK", Strings.text("npc.npc-variants.label.black"), "minecraft:black_dye", "#3a3a3a", m -> ((CatMeta) m).setVariant(reg("minecraft:black"))),
                v("RED", Strings.text("npc.npc-variants.label.red"), "minecraft:orange_dye", "#d98a3a", m -> ((CatMeta) m).setVariant(reg("minecraft:red"))),
                v("SIAMESE", Strings.text("npc.npc-variants.label.siamese"), "minecraft:bone_meal", "#d8cfc0", m -> ((CatMeta) m).setVariant(reg("minecraft:siamese"))),
                v("BRITISH_SHORTHAIR", Strings.text("npc.npc-variants.label.british-shorthair"), "minecraft:gray_dye", "#8a8a8a", m -> ((CatMeta) m).setVariant(reg("minecraft:british_shorthair"))),
                v("CALICO", Strings.text("npc.npc-variants.label.calico"), "minecraft:orange_dye", "#d9a04a", m -> ((CatMeta) m).setVariant(reg("minecraft:calico"))),
                v("PERSIAN", Strings.text("npc.npc-variants.label.persian"), "minecraft:white_wool", "#ece5da", m -> ((CatMeta) m).setVariant(reg("minecraft:persian"))),
                v("RAGDOLL", Strings.text("npc.npc-variants.label.ragdoll"), "minecraft:white_dye", "#e6ddd0", m -> ((CatMeta) m).setVariant(reg("minecraft:ragdoll"))),
                v("WHITE", Strings.text("npc.npc-variants.label.white"), "minecraft:white_dye", "#f0f0f0", m -> ((CatMeta) m).setVariant(reg("minecraft:white"))),
                v("JELLIE", Strings.text("npc.npc-variants.label.jellie"), "minecraft:light_gray_dye", "#b8bcc0", m -> ((CatMeta) m).setVariant(reg("minecraft:jellie"))),
                v("ALL_BLACK", Strings.text("npc.npc-variants.label.all-black"), "minecraft:ink_sac", "#2a2a2a", m -> ((CatMeta) m).setVariant(reg("minecraft:all_black"))))));

        map.put(EntityType.WOLF, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("PALE", Strings.text("npc.npc-variants.label.pale"), "minecraft:bone_meal", "#d8ccb8", m -> ((WolfMeta) m).setVariant(reg("minecraft:pale"))),
                v("ASHEN", Strings.text("npc.npc-variants.label.ashen"), "minecraft:gray_dye", "#8a8a8a", m -> ((WolfMeta) m).setVariant(reg("minecraft:ashen"))),
                v("BLACK", Strings.text("npc.npc-variants.label.black"), "minecraft:black_dye", "#333333", m -> ((WolfMeta) m).setVariant(reg("minecraft:black"))),
                v("CHESTNUT", Strings.text("npc.npc-variants.label.chestnut"), "minecraft:brown_dye", "#7a4a2a", m -> ((WolfMeta) m).setVariant(reg("minecraft:chestnut"))),
                v("RUSTY", Strings.text("npc.npc-variants.label.rusty"), "minecraft:orange_dye", "#9a5a30", m -> ((WolfMeta) m).setVariant(reg("minecraft:rusty"))),
                v("SNOWY", Strings.text("npc.npc-variants.label.snowy"), "minecraft:snowball", "#f0f0f0", m -> ((WolfMeta) m).setVariant(reg("minecraft:snowy"))),
                v("SPOTTED", Strings.text("npc.npc-variants.label.spotted"), "minecraft:light_gray_dye", "#c8a877", m -> ((WolfMeta) m).setVariant(reg("minecraft:spotted"))),
                v("STRIPED", Strings.text("npc.npc-variants.label.striped"), "minecraft:brown_dye", "#b08a5a", m -> ((WolfMeta) m).setVariant(reg("minecraft:striped"))),
                v("WOODS", Strings.text("npc.npc-variants.label.woods"), "minecraft:dirt", "#6a5a3a", m -> ((WolfMeta) m).setVariant(reg("minecraft:woods"))))));

        map.put(EntityType.RABBIT, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("BROWN", Strings.text("npc.npc-variants.label.brown"), "minecraft:brown_dye", "#8a5a3b", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.BROWN)),
                v("WHITE", Strings.text("npc.npc-variants.label.white"), "minecraft:white_dye", "#f0f0f0", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.WHITE)),
                v("BLACK", Strings.text("npc.npc-variants.label.black"), "minecraft:black_dye", "#333333", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.BLACK)),
                v("BLACK_AND_WHITE", Strings.text("npc.npc-variants.label.black-and-white"), "minecraft:light_gray_dye", "#b0b0b0", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.BLACK_AND_WHITE)),
                v("GOLD", Strings.text("npc.npc-variants.label.gold"), "minecraft:gold_ingot", "#f7d64a", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.GOLD)),
                v("SALT_AND_PEPPER", Strings.text("npc.npc-variants.label.salt-and-pepper"), "minecraft:gray_dye", "#c0b0a0", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.SALT_AND_PEPPER)),
                v("KILLER_BUNNY", Strings.text("npc.npc-variants.label.killer-bunny"), "minecraft:redstone", "#d94a4a", m -> ((RabbitMeta) m).setVariant(RabbitMeta.Variant.KILLER_BUNNY)))));

        map.put(EntityType.FOX, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("RED", Strings.text("npc.npc-variants.label.red"), "minecraft:orange_dye", "#d9743a", m -> ((FoxMeta) m).setVariant(FoxMeta.Variant.RED)),
                v("SNOW", Strings.text("npc.npc-variants.label.snow"), "minecraft:snowball", "#f0f0f0", m -> ((FoxMeta) m).setVariant(FoxMeta.Variant.SNOW)))));

        map.put(EntityType.MOOSHROOM, new Catalog(Strings.text("npc.npc-variants.trait.breed"), List.of(
                v("RED", Strings.text("npc.npc-variants.label.red"), "minecraft:red_mushroom", "#c0392b", m -> ((MooshroomMeta) m).setVariant(MooshroomMeta.Variant.RED)),
                v("BROWN", Strings.text("npc.npc-variants.label.brown"), "minecraft:brown_mushroom", "#8a5a3b", m -> ((MooshroomMeta) m).setVariant(MooshroomMeta.Variant.BROWN)))));

        map.put(EntityType.PARROT, new Catalog(Strings.text("npc.npc-variants.trait.color"), List.of(
                v("RED_BLUE", Strings.text("npc.npc-variants.label.red"), "minecraft:red_dye", "#d94a4a", m -> ((ParrotMeta) m).setColor(ParrotMeta.Color.RED_BLUE)),
                v("BLUE", Strings.text("npc.npc-variants.label.blue"), "minecraft:blue_dye", "#4a6cf0", m -> ((ParrotMeta) m).setColor(ParrotMeta.Color.BLUE)),
                v("GREEN", Strings.text("npc.npc-variants.label.green"), "minecraft:green_dye", "#4a9e4a", m -> ((ParrotMeta) m).setColor(ParrotMeta.Color.GREEN)),
                v("YELLOW_BLUE", Strings.text("npc.npc-variants.label.yellow"), "minecraft:yellow_dye", "#f0d040", m -> ((ParrotMeta) m).setColor(ParrotMeta.Color.YELLOW_BLUE)),
                v("GREY", Strings.text("npc.npc-variants.label.grey"), "minecraft:gray_dye", "#9a9a9a", m -> ((ParrotMeta) m).setColor(ParrotMeta.Color.GREY)))));

        map.put(EntityType.FROG, new Catalog(Strings.text("npc.npc-variants.trait.variant"), List.of(
                v("TEMPERATE", Strings.text("npc.npc-variants.label.temperate"), "minecraft:orange_dye", "#d98a3a", m -> ((FrogMeta) m).setVariant(reg("minecraft:temperate"))),
                v("WARM", Strings.text("npc.npc-variants.label.warm"), "minecraft:bone_meal", "#e6ddc8", m -> ((FrogMeta) m).setVariant(reg("minecraft:warm"))),
                v("COLD", Strings.text("npc.npc-variants.label.cold"), "minecraft:light_blue_dye", "#4a9e4a", m -> ((FrogMeta) m).setVariant(reg("minecraft:cold"))))));

        map.put(EntityType.COW, new Catalog(Strings.text("npc.npc-variants.trait.variant"), List.of(
                v("TEMPERATE", Strings.text("npc.npc-variants.label.temperate"), "minecraft:brown_dye", "#8a5a3b", m -> ((CowMeta) m).setVariant(reg("minecraft:temperate"))),
                v("WARM", Strings.text("npc.npc-variants.label.warm"), "minecraft:orange_dye", "#d99a5a", m -> ((CowMeta) m).setVariant(reg("minecraft:warm"))),
                v("COLD", Strings.text("npc.npc-variants.label.cold"), "minecraft:light_blue_dye", "#bfe6ff", m -> ((CowMeta) m).setVariant(reg("minecraft:cold"))))));

        map.put(EntityType.PIG, new Catalog(Strings.text("npc.npc-variants.trait.variant"), List.of(
                v("TEMPERATE", Strings.text("npc.npc-variants.label.temperate"), "minecraft:pink_dye", "#f2b6c0", m -> ((PigMeta) m).setVariant(reg("minecraft:temperate"))),
                v("WARM", Strings.text("npc.npc-variants.label.warm"), "minecraft:orange_dye", "#e0a070", m -> ((PigMeta) m).setVariant(reg("minecraft:warm"))),
                v("COLD", Strings.text("npc.npc-variants.label.cold"), "minecraft:light_blue_dye", "#bfe6ff", m -> ((PigMeta) m).setVariant(reg("minecraft:cold"))))));

        map.put(EntityType.CHICKEN, new Catalog(Strings.text("npc.npc-variants.trait.variant"), List.of(
                v("TEMPERATE", Strings.text("npc.npc-variants.label.temperate"), "minecraft:white_dye", "#f0f0f0", m -> ((ChickenMeta) m).setVariant(reg("minecraft:temperate"))),
                v("WARM", Strings.text("npc.npc-variants.label.warm"), "minecraft:orange_dye", "#e0a070", m -> ((ChickenMeta) m).setVariant(reg("minecraft:warm"))),
                v("COLD", Strings.text("npc.npc-variants.label.cold"), "minecraft:light_blue_dye", "#bfe6ff", m -> ((ChickenMeta) m).setVariant(reg("minecraft:cold"))))));

        map.put(EntityType.SHEEP, new Catalog(Strings.text("npc.npc-variants.trait.color"),
                dyeVariants("wool", (m, color) -> ((SheepMeta) m).setColor(color))));
        map.put(EntityType.SHULKER, new Catalog(Strings.text("npc.npc-variants.trait.color"),
                dyeVariants("shulker_box", (m, color) -> ((ShulkerMeta) m).setColor(color))));

        return map;
    }

    private static List<Variant> dyeVariants(String iconSuffix, BiConsumer<EntityMeta, DyeColor> apply) {
        List<Variant> variants = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            String key = color.name().toLowerCase();
            variants.add(new Variant(color.name(), key.replace('_', ' '),
                    "minecraft:" + key + "_" + iconSuffix, DYE_HEX.getOrDefault(color, "#ffffff"),
                    m -> apply.accept(m, color)));
        }
        return variants;
    }

    private static Map<DyeColor, String> dyeHex() {
        Map<DyeColor, String> hex = new LinkedHashMap<>();
        hex.put(DyeColor.WHITE, "#f0f0f0");
        hex.put(DyeColor.ORANGE, "#e08a3a");
        hex.put(DyeColor.MAGENTA, "#c85ac8");
        hex.put(DyeColor.LIGHT_BLUE, "#6aa5e0");
        hex.put(DyeColor.YELLOW, "#f0d040");
        hex.put(DyeColor.LIME, "#7ac83a");
        hex.put(DyeColor.PINK, "#f2a0c0");
        hex.put(DyeColor.GRAY, "#6a6a6a");
        hex.put(DyeColor.LIGHT_GRAY, "#a0a0a0");
        hex.put(DyeColor.CYAN, "#3fa5b5");
        hex.put(DyeColor.PURPLE, "#9a4ac8");
        hex.put(DyeColor.BLUE, "#4a5ad0");
        hex.put(DyeColor.BROWN, "#8a5a3b");
        hex.put(DyeColor.GREEN, "#6aa03a");
        hex.put(DyeColor.RED, "#d94a4a");
        hex.put(DyeColor.BLACK, "#3a3a3a");
        return hex;
    }

    private NpcVariants() {
    }
}
