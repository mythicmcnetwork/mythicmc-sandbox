package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * Deeply nested record components (food, tools, attribute modifiers, potions, banners, ...) are deliberately absent:
 * each needs its own sub-editor.
 */
public final class ItemProperties {

    private static final int INT_MAX = 32767;

    private static final List<ItemProperty> ALL = build();

    public static List<ItemProperty> all() {
        return ALL;
    }

    public static List<ItemProperty> forMaterial(Material material) {
        return ALL.stream().filter(prop -> prop.appliesTo(material)).toList();
    }

    private static List<ItemProperty> build() {
        List<ItemProperty> p = new ArrayList<>();

        p.add(materialProp());
        p.add(amountProp());

        p.add(nameProp());
        p.add(componentText(Strings.text("menu.item-properties.property.item-name"),
                "minecraft:name_tag", "#f0c987", DataComponents.ITEM_NAME));
        p.add(loreProp());
        p.add(enumProp(Strings.text("menu.item-properties.property.rarity"), "minecraft:nether_star", "#ff7edb",
                DataComponents.RARITY,
                List.of(ItemRarity.values()), r -> r.name().toLowerCase(), r -> "minecraft:nether_star"));
        p.add(bool(Strings.text("menu.item-properties.property.glint-override"),
                "minecraft:glowstone_dust", "#fcd462",
                DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        p.add(stringProp(Strings.text("menu.item-properties.property.item-model"),
                "minecraft:item_frame", "#9aa0ff", DataComponents.ITEM_MODEL));
        p.add(stringProp(Strings.text("menu.item-properties.property.tooltip-style"),
                "minecraft:painting", "#c8b0ff", DataComponents.TOOLTIP_STYLE));

        // Stored enchantments exist only on enchanted books (their prototype carries the component).
        p.add(enchantProp(Strings.text("menu.item-properties.property.enchantments"),
                "#9b8bfd", DataComponents.ENCHANTMENTS));
        p.add(scoped(enchantProp(Strings.text("menu.item-properties.property.stored-enchantments"),
                        "#b39ddb", DataComponents.STORED_ENCHANTMENTS),
                proto(DataComponents.STORED_ENCHANTMENTS)));
        // minecraft:enchantable requires value >= 1; 0 makes the held-equipment packet fail to encode and disconnects
        // every nearby viewer.
        p.add(intProp(Strings.text("menu.item-properties.property.enchantability"),
                "minecraft:bookshelf", "#c8a96a", DataComponents.ENCHANTABLE, 1, INT_MAX));

        // Damage values are intrinsic to damageable items (the prototype carries MAX_DAMAGE), so gate on that.
        p.add(flag(Strings.text("menu.item-properties.property.unbreakable"),
                "minecraft:netherite_ingot", "#c0b7c8", DataComponents.UNBREAKABLE));
        p.add(scoped(intProp(Strings.text("menu.item-properties.property.damage"),
                        "minecraft:iron_sword", "#b8b8b8", DataComponents.DAMAGE, 0, INT_MAX),
                proto(DataComponents.MAX_DAMAGE)));
        p.add(scoped(intProp(Strings.text("menu.item-properties.property.max-damage"),
                        "minecraft:anvil", "#8c8c8c", DataComponents.MAX_DAMAGE, 1, INT_MAX),
                proto(DataComponents.MAX_DAMAGE)));
        p.add(intProp(Strings.text("menu.item-properties.property.repair-cost"),
                "minecraft:experience_bottle", "#6fd66f", DataComponents.REPAIR_COST, 0, INT_MAX));
        p.add(intProp(Strings.text("menu.item-properties.property.max-stack-size"),
                "minecraft:chest", "#b07a4a", DataComponents.MAX_STACK_SIZE, 1, 99));

        // Addable but not in any prototype, so gated by item type.
        p.add(scoped(stringProp(Strings.text("menu.item-properties.property.note-block-sound"),
                        "minecraft:note_block", "#4fc3f7", DataComponents.NOTE_BLOCK_SOUND),
                keyEndsWith("_head", "_skull")));
        p.add(scoped(intProp(Strings.text("menu.item-properties.property.map-id"),
                        "minecraft:filled_map", "#7bd88f", DataComponents.MAP_ID, 0, INT_MAX),
                keyIn("filled_map")));
        p.add(scoped(enumProp(Strings.text("menu.item-properties.property.map-post-processing"),
                        "minecraft:map", "#74c0ff", DataComponents.MAP_POST_PROCESSING,
                        List.of(MapPostProcessing.values()), m -> m.name().toLowerCase(), m -> "minecraft:map"),
                keyIn("filled_map")));
        p.add(scoped(intProp(Strings.text("menu.item-properties.property.ominous-amplifier"),
                        "minecraft:ominous_bottle", "#b39ddb",
                        DataComponents.OMINOUS_BOTTLE_AMPLIFIER, 0, 4), keyIn("ominous_bottle")));
        p.add(intProp(Strings.text("menu.item-properties.property.trade-cost-bonus"),
                "minecraft:emerald", "#48c9b0", DataComponents.ADDITIONAL_TRADE_COST, 0, INT_MAX));
        p.add(scoped(floatProp(Strings.text("menu.item-properties.property.min-attack-charge"),
                        "minecraft:clock", "#ffd24a", DataComponents.MINIMUM_ATTACK_CHARGE),
                proto(DataComponents.WEAPON)));
        p.add(scoped(floatProp(Strings.text("menu.item-properties.property.potion-duration-scale"),
                        "minecraft:splash_potion", "#d98aff", DataComponents.POTION_DURATION_SCALE),
                keyIn("potion", "splash_potion", "lingering_potion", "tipped_arrow")));
        p.add(customModelProp());

        p.add(scoped(flag(Strings.text("menu.item-properties.property.glider"),
                        "minecraft:elytra", "#aee7ff", DataComponents.GLIDER), proto(DataComponents.GLIDER)));
        p.add(scoped(flag(Strings.text("menu.item-properties.property.intangible-projectile"),
                        "minecraft:arrow", "#cfcfcf", DataComponents.INTANGIBLE_PROJECTILE),
                keyContains("arrow")));
        p.add(flag(Strings.text("menu.item-properties.property.creative-slot-lock"),
                "minecraft:barrier", "#f5a05c", DataComponents.CREATIVE_SLOT_LOCK));

        p.add(scoped(rgbProp(Strings.text("menu.item-properties.property.dyed-color"),
                        "minecraft:leather_chestplate", "#f59e5c", DataComponents.DYED_COLOR),
                keyIn("leather_helmet", "leather_chestplate", "leather_leggings", "leather_boots",
                        "leather_horse_armor", "wolf_armor")));
        p.add(scoped(rgbProp(Strings.text("menu.item-properties.property.map-color"),
                        "minecraft:filled_map", "#9ccc65", DataComponents.MAP_COLOR), keyIn("filled_map")));
        p.add(scoped(dyeProp(Strings.text("menu.item-properties.property.banner-base-color"),
                        "minecraft:white_banner", "#e8e8e8", DataComponents.BASE_COLOR),
                either(keyEndsWith("_banner"), keyIn("shield"))));

        return p;
    }

    private static ItemProperty materialProp() {
        return new Base(Strings.text("menu.item-properties.property.material"), "minecraft:item_frame", "#d98aff") {
            @Override public boolean optional() { return false; }
            @Override public boolean isSet(ItemDraft d) { return true; }
            @Override public String valueText(ItemDraft d) { return MaterialCatalog.prettyName(d.material()); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                Sounds.click(player);
                new MaterialPickerMenu(0, "", (chooser, material) -> {
                    d.material(material);
                    d.applyTo(chooser);
                    Sounds.success(chooser);
                    saved(chooser, label(), MaterialCatalog.prettyName(material));
                    reopen.run();
                }, p -> reopen.run()).open(player);
            }
        };
    }

    private static ItemProperty amountProp() {
        return new Base(Strings.text("menu.item-properties.property.amount"), "minecraft:paper", "#9cd1ff") {
            @Override public boolean optional() { return false; }
            @Override public boolean isSet(ItemDraft d) { return true; }
            @Override public String valueText(ItemDraft d) { return d.amount() + "/" + d.maxAmount(); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                int max = d.maxAmount();
                if (max <= 1) { Sounds.fail(player); return; }
                signInt(player, Strings.text("menu.item-properties.property.amount"), d.amount(), 1, max, v -> {
                    d.amount(v); d.applyTo(player); Sounds.success(player); saved(player, label(), v);
                }, reopen);
            }
        };
    }

    private static ItemProperty nameProp() {
        return new Base(Strings.text("menu.item-properties.property.display-name"),
                "minecraft:name_tag", "#f5b971") {
            @Override public boolean isSet(ItemDraft d) { return d.name() != null; }
            @Override public String valueText(ItemDraft d) { return d.name(); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                chatText(player, Strings.text("menu.item-properties.name.prompt"), d.name(), text -> {
                    d.name(text); d.applyTo(player); Sounds.success(player); saved(player, label(), text);
                }, reopen);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.name(null); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty componentText(String label, String icon, String color,
                                              DataComponent<net.kyori.adventure.text.Component> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) {
                return com.mythicmc.sandboxmc.core.text.Text.legacy(d.get(comp));
            }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                String current = d.has(comp) ? com.mythicmc.sandboxmc.core.text.Text.legacy(d.get(comp)) : null;
                chatText(player, Strings.text("menu.item-properties.text.prompt"), current, text -> {
                    d.set(comp, com.mythicmc.sandboxmc.core.text.Text.color(text)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
                    d.applyTo(player); Sounds.success(player); saved(player, label(), text);
                }, reopen);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty loreProp() {
        return new Base(Strings.text("menu.item-properties.property.lore"),
                "minecraft:writable_book", "#e0c989") {
            @Override public boolean isSet(ItemDraft d) { return !d.lore().isEmpty(); }
            @Override public String valueText(ItemDraft d) { return d.lore().size() + " lines"; }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                Sounds.click(player);
                new LoreEditMenu(d, p -> reopen.run()).open(player);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                while (!d.lore().isEmpty()) d.removeLore(0);
                d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty enchantProp(String label, String color, DataComponent<EnchantmentList> comp) {
        return new Base(label, "minecraft:enchanted_book", color) {
            @Override public boolean isSet(ItemDraft d) { return d.enchantCount(comp) > 0; }
            @Override public String valueText(ItemDraft d) { return d.enchantCount(comp) + " active"; }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                Sounds.click(player);
                new EnchantmentMenu(d, comp, label, 0, "", p -> reopen.run()).open(player);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty flag(String label, String icon, String color, DataComponent<Unit> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return "yes"; }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                if (d.has(comp)) d.remove(comp); else d.setFlag(comp);
                d.applyTo(player); Sounds.success(player); toggled(player, label(), d.has(comp)); reopen.run();
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty bool(String label, String icon, String color, DataComponent<Boolean> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return String.valueOf(d.get(comp, Boolean.FALSE)); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                // Cycle absent -> true -> false -> absent.
                if (!d.has(comp)) d.set(comp, Boolean.TRUE);
                else if (Boolean.TRUE.equals(d.get(comp, Boolean.FALSE))) d.set(comp, Boolean.FALSE);
                else d.remove(comp);
                d.applyTo(player); Sounds.success(player);
                if (d.has(comp)) saved(player, label(), d.get(comp, Boolean.FALSE)); else cleared(player, label());
                reopen.run();
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty intProp(String label, String icon, String color,
                                        DataComponent<Integer> comp, int min, int max) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return String.valueOf(d.get(comp, 0)); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                signInt(player, label, d.get(comp, min), min, max, v -> {
                    d.set(comp, v); d.applyTo(player); Sounds.success(player); saved(player, label, v);
                }, reopen);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty floatProp(String label, String icon, String color, DataComponent<Float> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return String.valueOf(d.get(comp, 0f)); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                List<String> prompt = List.of(String.valueOf(d.get(comp, 0f)), "↑ ↑ ↑ ↑ ↑", label,
                        Strings.text("menu.item-properties.float-prop.unit-decimal"));
                SignInput.open(player, prompt, text -> {
                    try {
                        float parsed = Float.parseFloat(text.trim());
                        d.set(comp, parsed);
                        d.applyTo(player); Sounds.success(player); saved(player, label, parsed);
                    } catch (NumberFormatException e) {
                        Sounds.fail(player);
                    }
                    reopen.run();
                });
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty stringProp(String label, String icon, String color, DataComponent<String> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return d.get(comp, ""); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                chatText(player, Strings.text("menu.item-properties.value.prompt", "label", label), d.get(comp, null), text -> {
                    d.set(comp, text); d.applyTo(player); Sounds.success(player); saved(player, label, text);
                }, reopen);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static <E> ItemProperty enumProp(String label, String icon, String color, DataComponent<E> comp,
                                             List<E> values, Function<E, String> namer, Function<E, String> iconKey) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return namer.apply(d.get(comp)); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                Sounds.click(player);
                new EnumPickerMenu<>(label, values, 0, d.get(comp, null),
                        namer, v -> Material.fromKey(iconKey.apply(v)),
                        (chooser, value) -> {
                            d.set(comp, value); d.applyTo(chooser); Sounds.success(chooser);
                            saved(chooser, label, namer.apply(value)); reopen.run();
                        },
                        p -> reopen.run()).open(player);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty dyeProp(String label, String icon, String color, DataComponent<DyeColor> comp) {
        return enumProp(label, icon, color, comp, List.of(DyeColor.values()),
                dye -> dye.name().toLowerCase().replace('_', ' '),
                dye -> "minecraft:" + dye.name().toLowerCase() + "_wool");
    }

    private static ItemProperty rgbProp(String label, String icon, String color, DataComponent<RGBLike> comp) {
        return new Base(label, icon, color) {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) { return hex(d.get(comp)); }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                String current = d.has(comp) ? hex(d.get(comp)) : null;
                chatText(player, Strings.text("menu.item-properties.hex-colour.prompt"), current, text -> {
                    try {
                        int rgb = Integer.parseInt(text.trim().replace("#", ""), 16);
                        d.set(comp, new Color(rgb)); d.applyTo(player); Sounds.success(player);
                        saved(player, label, hex(new Color(rgb)));
                    } catch (NumberFormatException e) {
                        Sounds.fail(player);
                    }
                }, reopen);
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static ItemProperty customModelProp() {
        DataComponent<CustomModelData> comp = DataComponents.CUSTOM_MODEL_DATA;
        return new Base(Strings.text("menu.item-properties.property.custom-model-data"),
                "minecraft:comparator", "#9ccc65") {
            @Override public boolean isSet(ItemDraft d) { return d.has(comp); }
            @Override public String valueText(ItemDraft d) {
                List<Float> floats = d.get(comp).floats();
                return floats.isEmpty() ? "0" : String.valueOf(floats.get(0));
            }
            @Override public void edit(Player player, ItemDraft d, Runnable reopen) {
                float cur = d.has(comp) && !d.get(comp).floats().isEmpty() ? d.get(comp).floats().get(0) : 0f;
                List<String> prompt = List.of(String.valueOf(cur), "↑ ↑ ↑ ↑ ↑",
                        Strings.text("menu.item-properties.custom-model-prop.sign-label"),
                        Strings.text("menu.item-properties.custom-model-prop.unit-number"));
                SignInput.open(player, prompt, text -> {
                    try {
                        float v = Float.parseFloat(text.trim());
                        d.set(comp, new CustomModelData(List.of(v), List.of(), List.of(), List.of()));
                        d.applyTo(player); Sounds.success(player); saved(player, label(), v);
                    } catch (NumberFormatException e) {
                        Sounds.fail(player);
                    }
                    reopen.run();
                });
            }
            @Override public void clear(Player player, ItemDraft d, Runnable reopen) {
                d.remove(comp); d.applyTo(player); Sounds.success(player); cleared(player, label()); reopen.run();
            }
        };
    }

    private static void saved(Player player, String label, Object value) {
        Msg.changed(player, Msg.SUCCESS, "menu.item-properties.feedback.subject", "menu.item-properties.feedback.set",
                "label", label, "value", MiniText.escape(String.valueOf(value)));
    }

    private static void cleared(Player player, String label) {
        Msg.changed(player, Msg.WARN, "menu.item-properties.feedback.subject", "menu.item-properties.feedback.cleared",
                "label", label);
    }

    private static void toggled(Player player, String label, boolean on) {
        Msg.changed(player, on ? Msg.SUCCESS : Msg.WARN, "menu.item-properties.feedback.subject",
                on ? "menu.item-properties.feedback.on" : "menu.item-properties.feedback.off", "label", label);
    }

    private static void signInt(Player player, String label, int current, int min, int max,
                                IntConsumer onValue, Runnable reopen) {
        List<String> prompt = List.of(String.valueOf(current), "↑ ↑ ↑ ↑ ↑", label, min + "-" + max);
        SignInput.open(player, prompt, text -> {
            try {
                onValue.accept(Math.max(min, Math.min(max, Integer.parseInt(text.trim()))));
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen.run();
        });
    }

    private static void chatText(Player player, String prompt, String current,
                                 java.util.function.Consumer<String> onValue, Runnable reopen) {
        ChatInput.open(player, prompt, current, text -> {
            if (text != null) onValue.accept(text);
            reopen.run();
        });
    }

    private static String hex(RGBLike rgb) {
        return String.format("#%02X%02X%02X", rgb.red(), rgb.green(), rgb.blue());
    }

    /**
     * Shows a property only on materials matching {@code scope}: {@link #proto} scopes by default components, the key-
     * based helpers cover addable-but-not-in-prototype ones (dyed leather, map data).
     */
    private static ItemProperty scoped(ItemProperty inner, Predicate<Material> scope) {
        return new ItemProperty() {
            @Override public boolean appliesTo(Material material) { return scope.test(material); }
            @Override public String label() { return inner.label(); }
            @Override public Material icon() { return inner.icon(); }
            @Override public String color() { return inner.color(); }
            @Override public boolean isSet(ItemDraft draft) { return inner.isSet(draft); }
            @Override public String valueText(ItemDraft draft) { return inner.valueText(draft); }
            @Override public boolean optional() { return inner.optional(); }
            @Override public void edit(Player player, ItemDraft draft, Runnable reopen) { inner.edit(player, draft, reopen); }
            @Override public void clear(Player player, ItemDraft draft, Runnable reopen) { inner.clear(player, draft, reopen); }
        };
    }

    private static Predicate<Material> proto(DataComponent<?> component) {
        return material -> material.prototype().has(component);
    }

    private static Predicate<Material> keyIn(String... keys) {
        Set<String> set = Set.of(keys);
        return material -> set.contains(material.key().value());
    }

    private static Predicate<Material> keyEndsWith(String... suffixes) {
        return material -> {
            String value = material.key().value();
            for (String suffix : suffixes) {
                if (value.endsWith(suffix)) return true;
            }
            return false;
        };
    }

    private static Predicate<Material> keyContains(String part) {
        return material -> material.key().value().contains(part);
    }

    @SafeVarargs
    private static Predicate<Material> either(Predicate<Material>... scopes) {
        return material -> {
            for (Predicate<Material> scope : scopes) {
                if (scope.test(material)) return true;
            }
            return false;
        };
    }

    private abstract static class Base implements ItemProperty {
        private final String label;
        private final String iconKey;
        private final String color;

        Base(String label, String iconKey, String color) {
            this.label = label;
            this.iconKey = iconKey;
            this.color = color;
        }

        @Override public String label() { return label; }
        @Override public Material icon() { return Material.fromKey(iconKey); }
        @Override public String color() { return color; }
    }

    private ItemProperties() {
    }
}
