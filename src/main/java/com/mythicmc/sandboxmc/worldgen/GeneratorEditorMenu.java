package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One screen of the generator editor. Every edit saves the generator and reopens the screen; a live world only feels
 * it after a rebuild.
 */
abstract class GeneratorEditorMenu extends Menu {

    static final MenuGate STAFF = MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators",
            AdminMode::isActive);

    protected final GeneratorStore store;
    protected final WorldStore worlds;
    protected final String genId;
    protected final GeneratorDef gen;

    protected GeneratorEditorMenu(String title, GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(title));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.gen = store.get(genId);
    }

    protected abstract void reopen(Player player);

    @Override
    protected final MenuGate gate() {
        return STAFF;
    }

    /** Chat record of a saved generator setting; the editors show nothing once they close. */
    static void announceSet(Player player, String setting, Object value) {
        announceSet(player, "worldgen.generator-editor-menu.feedback.subject", setting, value);
    }

    static void announceSet(Player player, String subjectKey, String setting, Object value) {
        Msg.changed(player, Msg.SUCCESS, subjectKey, "worldgen.generator-editor-menu.feedback.set",
                "setting", MiniText.escape(setting), "value", MiniText.escape(String.valueOf(value)));
    }

    static ItemStack backItem(String label) {
        return new ItemBuilder(Material.ARROW).name(Style.NAV + Style.smallCaps(label)).build();
    }

    /** The lowercase id form biome and feature ids are stored in; empty when nothing usable was typed. */
    static String slug(String typed) {
        return typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    static void sign(Player player, String current, String label, Consumer<String> typed) {
        SignInput.open(player, List.of(current == null ? "" : current, "↑ ↑ ↑ ↑ ↑", Style.smallCaps(label), ""), typed);
    }

    /** Back to the parent screen, plus a close button. */
    protected void nav(String backLabel, String closeLabel, Consumer<Player> back) {
        setBack(backItem(backLabel), p -> {
            Sounds.click(p);
            back.accept(p);
        });
        setClose(new ItemBuilder(Material.BARRIER).name(Style.DESTRUCTIVE + Style.smallCaps(closeLabel)).build(),
                Player::closeInventory);
    }

    /** A tile that leads somewhere: its description, then the call to action. */
    protected void tile(int slot, Material icon, String color, String label, List<String> description, String cta,
                        Consumer<Player> click) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        setButton(slot, new ItemBuilder(icon).name(color + Style.smallCaps(label)).lore(lore).build(), click);
    }

    protected String currentLine(String value) {
        return Strings.text("worldgen.generator-editor-menu.current-value", "value", value);
    }

    protected String editCta() {
        return Strings.text("worldgen.generator-editor-menu.click-edit");
    }

    protected void valueTile(int slot, Material icon, String color, String label, String value,
                             List<String> description, Consumer<Player> click) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(currentLine(value));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(editCta()));
        setButton(slot, new ItemBuilder(icon).name(color + Style.smallCaps(label)).lore(lore).build(),
                p -> { Sounds.click(p); click.accept(p); });
    }

    protected void intTile(int slot, Material icon, String color, String label, List<String> description,
                           int current, int min, int max, BiConsumer<Player, Integer> set) {
        valueTile(slot, icon, color, label, String.valueOf(current), description,
                p -> Editors.promptInt(p, label, current, min, max, v -> {
                    set.accept(p, v);
                    store.save(gen);
                }, () -> reopen(p)));
    }

    /** current is boxed so a float field shows as typed (0.7, not 0.699999988079071). */
    protected void doubleTile(int slot, Material icon, String color, String label, List<String> description,
                              Number current, double min, double max, BiConsumer<Player, Double> set) {
        valueTile(slot, icon, color, label, String.valueOf(current), description,
                p -> Editors.promptDouble(p, label, current.doubleValue(), min, max, v -> {
                    set.accept(p, v);
                    store.save(gen);
                }, () -> reopen(p)));
    }

    protected <T> void pickTile(int slot, Material icon, String color, String label, String shown,
                                List<String> description, List<T> options, T current, Function<T, String> name,
                                Function<T, Material> optionIcon, BiConsumer<Player, T> set) {
        valueTile(slot, icon, color, label, shown, description,
                p -> new EnumPickerMenu<>(label, options, 0, current, name, optionIcon, (pl, picked) -> {
                    set.accept(pl, picked);
                    store.save(gen);
                    reopen(pl);
                }, this::reopen).open(p));
    }

    protected void blockTile(int slot, String color, String label, String key, Consumer<String> set) {
        blockTile(slot, color, label, key, List.of(), Material.STONE, set);
    }

    protected void blockTile(int slot, String color, String label, String key, List<String> description,
                             Material fallbackIcon, Consumer<String> set) {
        Material icon = key == null ? null : Material.fromKey(key);
        List<String> lore = new ArrayList<>(description);
        if (!lore.isEmpty()) {
            lore.add("");
        }
        lore.add(Strings.text("worldgen.generator-editor-menu.current-key",
                "key", key == null ? Strings.text("worldgen.generator-editor-menu.none") : key));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-editor-menu.choose-block")));
        setButton(slot, new ItemBuilder(icon == null ? fallbackIcon : icon)
                .name(color + Style.smallCaps(label)).lore(lore).build(), p -> {
            Sounds.click(p);
            new MaterialPickerMenu(0, "", (pl, material) -> {
                String picked = material.key().asString();
                set.accept(picked);
                store.save(gen);
                announceSet(pl, label, picked);
                Sounds.success(pl);
                reopen(pl);
            }, this::reopen).open(p);
        });
    }

    protected void toggleTile(int slot, String label, boolean on, Runnable flip) {
        setButton(slot, new ItemBuilder(on ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((on ? "#7be05d" : "#F55C5C") + Style.smallCaps(label))
                .lore(Style.LORE + Strings.text("worldgen.generator-editor-menu.state-prefix")
                                + Strings.text(on ? "worldgen.generator-editor-menu.on" : "worldgen.generator-editor-menu.off"),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-editor-menu.click-toggle")))
                .build(), p -> {
            Sounds.click(p);
            flip.run();
            store.save(gen);
            reopen(p);
        });
    }

    /** Typed text replaces a name; blank is refused. */
    protected void editText(Player player, String current, String label, Consumer<String> set) {
        Sounds.click(player);
        sign(player, current, label, typed -> {
            String trimmed = typed == null ? "" : typed.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
            } else {
                set.accept(trimmed);
                store.save(gen);
                Sounds.success(player);
            }
            reopen(player);
        });
    }

    /** Typed text becomes an id slug; nothing usable is refused. */
    protected void editSlug(Player player, String current, String label, Consumer<String> set) {
        Sounds.click(player);
        sign(player, current, label, typed -> {
            String slug = slug(typed);
            if (slug.isEmpty()) {
                Sounds.fail(player);
            } else {
                set.accept(slug);
                store.save(gen);
                Sounds.success(player);
            }
            reopen(player);
        });
    }
}
