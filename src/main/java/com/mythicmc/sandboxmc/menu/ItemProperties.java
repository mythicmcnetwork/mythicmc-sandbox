package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.color.DyeColor;
import net.minestom.server.component.DataComponent;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.CustomModelData;
import net.minestom.server.item.component.EnchantmentList;
import net.minestom.server.item.component.ItemRarity;
import net.minestom.server.item.component.MapPostProcessing;
import net.minestom.server.utils.Unit;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * Deeply nested record components (food, tools, attribute modifiers, potions, banners, ...) are deliberately absent:
 * each needs its own sub-editor. A scope ({@link ItemProperty#only}) shows a property only on matching materials:
 * {@link #proto} scopes by default components, {@link #keyIn} covers addable-but-not-in-prototype ones.
 */
final class ItemProperties {

    private static final int INT_MAX = 32767;

    private static final List<ItemProperty> ALL = List.of(
            material(),
            amount(),
            name(),
            textProp("item-name", "minecraft:name_tag", "#f0c987", DataComponents.ITEM_NAME),
            lore(),
            enumProp(label("rarity"), "minecraft:nether_star", "#ff7edb", DataComponents.RARITY,
                    List.of(ItemRarity.values()), r -> r.name().toLowerCase(), r -> Material.NETHER_STAR),
            bool("glint-override", "minecraft:glowstone_dust", "#fcd462", DataComponents.ENCHANTMENT_GLINT_OVERRIDE),
            stringProp("item-model", "minecraft:item_frame", "#9aa0ff", DataComponents.ITEM_MODEL),
            stringProp("tooltip-style", "minecraft:painting", "#c8b0ff", DataComponents.TOOLTIP_STYLE),
            // Stored enchantments exist only on enchanted books (their prototype carries the component).
            enchants("enchantments", "#9b8bfd", DataComponents.ENCHANTMENTS),
            enchants("stored-enchantments", "#b39ddb", DataComponents.STORED_ENCHANTMENTS)
                    .only(proto(DataComponents.STORED_ENCHANTMENTS)),
            // minecraft:enchantable requires value >= 1; 0 makes the held-equipment packet fail to encode and
            // disconnects every nearby viewer.
            intProp("enchantability", "minecraft:bookshelf", "#c8a96a", DataComponents.ENCHANTABLE, 1, INT_MAX),
            // Damage values are intrinsic to damageable items (the prototype carries MAX_DAMAGE), so gate on that.
            flag("unbreakable", "minecraft:netherite_ingot", "#c0b7c8", DataComponents.UNBREAKABLE),
            intProp("damage", "minecraft:iron_sword", "#b8b8b8", DataComponents.DAMAGE, 0, INT_MAX)
                    .only(proto(DataComponents.MAX_DAMAGE)),
            intProp("max-damage", "minecraft:anvil", "#8c8c8c", DataComponents.MAX_DAMAGE, 1, INT_MAX)
                    .only(proto(DataComponents.MAX_DAMAGE)),
            intProp("repair-cost", "minecraft:experience_bottle", "#6fd66f", DataComponents.REPAIR_COST, 0, INT_MAX),
            intProp("max-stack-size", "minecraft:chest", "#b07a4a", DataComponents.MAX_STACK_SIZE, 1, 99),
            stringProp("note-block-sound", "minecraft:note_block", "#4fc3f7", DataComponents.NOTE_BLOCK_SOUND)
                    .only(m -> key(m).endsWith("_head") || key(m).endsWith("_skull")),
            intProp("map-id", "minecraft:filled_map", "#7bd88f", DataComponents.MAP_ID, 0, INT_MAX)
                    .only(keyIn("filled_map")),
            enumProp(label("map-post-processing"), "minecraft:map", "#74c0ff", DataComponents.MAP_POST_PROCESSING,
                    List.of(MapPostProcessing.values()), m -> m.name().toLowerCase(), m -> Material.MAP)
                    .only(keyIn("filled_map")),
            intProp("ominous-amplifier", "minecraft:ominous_bottle", "#b39ddb",
                    DataComponents.OMINOUS_BOTTLE_AMPLIFIER, 0, 4).only(keyIn("ominous_bottle")),
            intProp("trade-cost-bonus", "minecraft:emerald", "#48c9b0", DataComponents.ADDITIONAL_TRADE_COST, 0, INT_MAX),
            floatProp("min-attack-charge", "minecraft:clock", "#ffd24a", DataComponents.MINIMUM_ATTACK_CHARGE)
                    .only(proto(DataComponents.WEAPON)),
            floatProp("potion-duration-scale", "minecraft:splash_potion", "#d98aff", DataComponents.POTION_DURATION_SCALE)
                    .only(keyIn("potion", "splash_potion", "lingering_potion", "tipped_arrow")),
            customModel(),
            flag("glider", "minecraft:elytra", "#aee7ff", DataComponents.GLIDER).only(proto(DataComponents.GLIDER)),
            flag("intangible-projectile", "minecraft:arrow", "#cfcfcf", DataComponents.INTANGIBLE_PROJECTILE)
                    .only(m -> key(m).contains("arrow")),
            flag("creative-slot-lock", "minecraft:barrier", "#f5a05c", DataComponents.CREATIVE_SLOT_LOCK),
            rgbProp("dyed-color", "minecraft:leather_chestplate", "#f59e5c", DataComponents.DYED_COLOR)
                    .only(keyIn("leather_helmet", "leather_chestplate", "leather_leggings", "leather_boots",
                            "leather_horse_armor", "wolf_armor")),
            rgbProp("map-color", "minecraft:filled_map", "#9ccc65", DataComponents.MAP_COLOR).only(keyIn("filled_map")),
            enumProp(label("banner-base-color"), "minecraft:white_banner", "#e8e8e8", DataComponents.BASE_COLOR,
                    List.of(DyeColor.values()), dye -> dye.name().toLowerCase().replace('_', ' '),
                    dye -> Material.fromKey("minecraft:" + dye.name().toLowerCase() + "_wool"))
                    .only(m -> key(m).endsWith("_banner") || key(m).equals("shield")));

    private ItemProperties() {
    }

    static List<ItemProperty> forMaterial(Material material) {
        return ALL.stream().filter(prop -> prop.scope().test(material)).toList();
    }

    static void clear(Player player, ItemDraft draft, ItemProperty prop, Runnable reopen) {
        prop.clear().accept(draft);
        cleared(player, draft, prop.label());
        reopen.run();
    }

    private static void cleared(Player player, ItemDraft draft, String label) {
        draft.applyTo(player);
        Sounds.success(player);
        Msg.changed(player, Msg.WARN, "menu.item-properties.feedback.subject", "menu.item-properties.feedback.cleared",
                "label", label);
    }

    private static ItemProperty material() {
        String label = label("material");
        return new ItemProperty(label, "minecraft:item_frame", "#d98aff", m -> true, d -> true,
                d -> MaterialCatalog.prettyName(d.material()), (player, d, reopen) -> {
                    Sounds.click(player);
                    new MaterialPickerMenu(0, "", (chooser, material) -> {
                        d.material(material);
                        done(chooser, d, label, MaterialCatalog.prettyName(material));
                        reopen.run();
                    }, p -> reopen.run()).open(player);
                }, null);
    }

    private static ItemProperty amount() {
        String label = label("amount");
        return new ItemProperty(label, "minecraft:paper", "#9cd1ff", m -> true, d -> true,
                d -> d.amount() + "/" + d.maxAmount(), (player, d, reopen) -> {
                    if (d.maxAmount() <= 1) {
                        Sounds.fail(player);
                        return;
                    }
                    signInt(player, label, d.amount(), 1, d.maxAmount(), v -> {
                        d.amount(v);
                        done(player, d, label, v);
                    }, reopen);
                }, null);
    }

    private static ItemProperty name() {
        String label = label("display-name");
        return new ItemProperty(label, "minecraft:name_tag", "#f5b971", m -> true, d -> d.name() != null,
                ItemDraft::name, (player, d, reopen) ->
                chat(player, Strings.text("menu.item-properties.name.prompt"), d.name(), text -> {
                    d.name(text);
                    done(player, d, label, text);
                }, reopen), d -> d.name(null));
    }

    private static ItemProperty lore() {
        return new ItemProperty(label("lore"), "minecraft:writable_book", "#e0c989", m -> true,
                d -> !d.lore().isEmpty(), d -> d.lore().size() + " lines", (player, d, reopen) -> {
                    Sounds.click(player);
                    new LoreEditMenu(d, p -> reopen.run()).open(player);
                }, d -> {
                    while (!d.lore().isEmpty()) {
                        d.removeLore(0);
                    }
                });
    }

    private static ItemProperty enchants(String key, String color, DataComponent<EnchantmentList> comp) {
        String label = label(key);
        return new ItemProperty(label, "minecraft:enchanted_book", color, m -> true, d -> d.enchantCount(comp) > 0,
                d -> d.enchantCount(comp) + " active", (player, d, reopen) -> {
                    Sounds.click(player);
                    new EnchantmentMenu(d, comp, label, 0, "", p -> reopen.run()).open(player);
                }, d -> d.remove(comp));
    }

    private static ItemProperty customModel() {
        String label = label("custom-model-data");
        DataComponent<CustomModelData> comp = DataComponents.CUSTOM_MODEL_DATA;
        return comp(label, "minecraft:comparator", "#9ccc65", comp,
                d -> d.get(comp).floats().isEmpty() ? "0" : String.valueOf(d.get(comp).floats().getFirst()),
                (player, d, reopen) -> {
                    float current = d.has(comp) && !d.get(comp).floats().isEmpty() ? d.get(comp).floats().getFirst() : 0f;
                    sign(player, current, Strings.text("menu.item-properties.custom-model-prop.sign-label"),
                            Strings.text("menu.item-properties.custom-model-prop.unit-number"), text -> {
                                float v = Float.parseFloat(text.trim());
                                d.set(comp, new CustomModelData(List.of(v), List.of(), List.of(), List.of()));
                                done(player, d, label, v);
                            }, reopen);
                });
    }

    private static ItemProperty textProp(String key, String icon, String color, DataComponent<Component> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> Text.legacy(d.get(comp)), (player, d, reopen) ->
                chat(player, Strings.text("menu.item-properties.text.prompt"),
                        d.has(comp) ? Text.legacy(d.get(comp)) : null, text -> {
                            d.set(comp, Text.color(text).decoration(TextDecoration.ITALIC, false));
                            done(player, d, label, text);
                        }, reopen));
    }

    private static ItemProperty flag(String key, String icon, String color, DataComponent<Unit> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> "yes", (player, d, reopen) -> {
            if (d.has(comp)) {
                d.remove(comp);
            } else {
                d.setFlag(comp);
            }
            d.applyTo(player);
            Sounds.success(player);
            boolean on = d.has(comp);
            Msg.changed(player, on ? Msg.SUCCESS : Msg.WARN, "menu.item-properties.feedback.subject",
                    on ? "menu.item-properties.feedback.on" : "menu.item-properties.feedback.off", "label", label);
            reopen.run();
        });
    }

    /** Cycles absent, true, false, absent. */
    private static ItemProperty bool(String key, String icon, String color, DataComponent<Boolean> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> String.valueOf(d.get(comp, Boolean.FALSE)), (player, d, reopen) -> {
            if (d.has(comp) && !d.get(comp, Boolean.FALSE)) {
                d.remove(comp);
                cleared(player, d, label);
            } else {
                d.set(comp, !d.has(comp));
                done(player, d, label, d.get(comp, Boolean.FALSE));
            }
            reopen.run();
        });
    }

    private static ItemProperty intProp(String key, String icon, String color, DataComponent<Integer> comp,
                                        int min, int max) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> String.valueOf(d.get(comp, 0)), (player, d, reopen) ->
                signInt(player, label, d.get(comp, min), min, max, v -> {
                    d.set(comp, v);
                    done(player, d, label, v);
                }, reopen));
    }

    private static ItemProperty floatProp(String key, String icon, String color, DataComponent<Float> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> String.valueOf(d.get(comp, 0f)), (player, d, reopen) ->
                sign(player, d.get(comp, 0f), label, Strings.text("menu.item-properties.float-prop.unit-decimal"), text -> {
                    float v = Float.parseFloat(text.trim());
                    d.set(comp, v);
                    done(player, d, label, v);
                }, reopen));
    }

    private static ItemProperty stringProp(String key, String icon, String color, DataComponent<String> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> d.get(comp, ""), (player, d, reopen) ->
                chat(player, Strings.text("menu.item-properties.value.prompt", "label", label), d.get(comp, null), text -> {
                    d.set(comp, text);
                    done(player, d, label, text);
                }, reopen));
    }

    private static ItemProperty rgbProp(String key, String icon, String color, DataComponent<RGBLike> comp) {
        String label = label(key);
        return comp(label, icon, color, comp, d -> hex(d.get(comp)), (player, d, reopen) ->
                chat(player, Strings.text("menu.item-properties.hex-colour.prompt"),
                        d.has(comp) ? hex(d.get(comp)) : null, text -> {
                            Color rgb = new Color(Integer.parseInt(text.trim().replace("#", ""), 16));
                            d.set(comp, rgb);
                            done(player, d, label, hex(rgb));
                        }, reopen));
    }

    private static <E> ItemProperty enumProp(String label, String icon, String color, DataComponent<E> comp,
                                             List<E> values, Function<E, String> namer, Function<E, Material> iconOf) {
        return comp(label, icon, color, comp, d -> namer.apply(d.get(comp)), (player, d, reopen) -> {
            Sounds.click(player);
            new EnumPickerMenu<>(label, values, 0, d.get(comp, null), namer, iconOf, (chooser, value) -> {
                d.set(comp, value);
                done(chooser, d, label, namer.apply(value));
                reopen.run();
            }, p -> reopen.run()).open(player);
        });
    }

    /** A property stored as one data component: set while present, cleared by removing it. */
    private static ItemProperty comp(String label, String icon, String color, DataComponent<?> comp,
                                     Function<ItemDraft, String> value, ItemProperty.Editor edit) {
        return new ItemProperty(label, icon, color, m -> true, d -> d.has(comp), value, edit, d -> d.remove(comp));
    }

    private static void done(Player player, ItemDraft draft, String label, Object value) {
        draft.applyTo(player);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.item-properties.feedback.subject", "menu.item-properties.feedback.set",
                "label", label, "value", MiniText.escape(String.valueOf(value)));
    }

    private static void signInt(Player player, String label, int current, int min, int max,
                                IntConsumer onValue, Runnable reopen) {
        sign(player, current, label, min + "-" + max,
                text -> onValue.accept(Math.max(min, Math.min(max, Integer.parseInt(text.trim())))), reopen);
    }

    /** A sign prompt; unparseable input plays the fail sound. Reopens either way. */
    private static void sign(Player player, Object current, String label, String hint, Consumer<String> onText,
                             Runnable reopen) {
        SignInput.open(player, List.of(String.valueOf(current), "↑ ↑ ↑ ↑ ↑", label, hint), text -> {
            parse(player, onText, text);
            reopen.run();
        });
    }

    private static void chat(Player player, String prompt, String current, Consumer<String> onText, Runnable reopen) {
        ChatInput.open(player, prompt, current, text -> {
            if (text != null) {
                parse(player, onText, text);
            }
            reopen.run();
        });
    }

    private static void parse(Player player, Consumer<String> onText, String text) {
        try {
            onText.accept(text);
        } catch (NumberFormatException e) {
            Sounds.fail(player);
        }
    }

    private static String label(String key) {
        return Strings.text("menu.item-properties.property." + key);
    }

    private static String key(Material material) {
        return material.key().value();
    }

    private static String hex(RGBLike rgb) {
        return String.format("#%02X%02X%02X", rgb.red(), rgb.green(), rgb.blue());
    }

    private static Predicate<Material> proto(DataComponent<?> component) {
        return material -> material.prototype().has(component);
    }

    private static Predicate<Material> keyIn(String... keys) {
        Set<String> set = Set.of(keys);
        return material -> set.contains(key(material));
    }
}
