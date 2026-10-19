package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

abstract class GeneratorEditorMenu extends Menu {

    private static final String DEFAULT_ICON = "minecraft:stone";

    protected GeneratorEditorMenu(int rows, String title) {
        super(rows, title);
    }

    protected abstract void reopen(Player player);

    protected void blockTile(int slot, String color, String label, String key, Consumer<String> set) {
        blockTile(slot, color, label, key, null, DEFAULT_ICON, set);
    }

    protected void blockTile(int slot, String color, String label, String key, List<String> description,
                             Consumer<String> set) {
        blockTile(slot, color, label, key, description, DEFAULT_ICON, set);
    }

    protected void blockTile(int slot, String color, String label, String key, List<String> description,
                             String fallbackIcon, Consumer<String> set) {
        Material icon = key == null ? null : Material.fromKey(key);
        if (icon == null) {
            icon = Material.fromKey(fallbackIcon);
        }
        List<String> lore = new ArrayList<>(description == null ? List.of() : description);
        if (!lore.isEmpty()) {
            lore.add("");
        }
        lore.add(Strings.text("worldgen.generator-editor-menu.current-key", "key", key == null ? Strings.text("worldgen.generator-editor-menu.none") : key));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-editor-menu.choose-block")));
        setButton(slot, new ItemBuilder(icon)
                .name(color + Style.smallCaps(label)).lore(lore).build(), p -> openBlockPicker(p, picked -> {
            set.accept(picked);
            announceSet(p, label, picked);
        }));
    }

    /** Chat record of a saved generator setting; the editors show nothing once they close. */
    static void announceSet(Player player, String setting, Object value) {
        announceSet(player, "worldgen.generator-editor-menu.feedback.subject", setting, value);
    }

    static void announceSet(Player player, String subjectKey, String setting, Object value) {
        Msg.changed(player, Msg.SUCCESS, subjectKey, "worldgen.generator-editor-menu.feedback.set",
                "setting", MiniText.escape(setting), "value", MiniText.escape(String.valueOf(value)));
    }

    protected void openBlockPicker(Player player, Consumer<String> set) {
        Sounds.click(player);
        new MaterialPickerMenu(0, "", (pl, material) -> {
            set.accept(material.key().asString());
            Sounds.success(pl);
            reopen(pl);
        }, this::reopen).open(player);
    }

    protected void valueTile(int slot, String materialKey, String color, String label, String value,
                             List<String> description, Consumer<Player> handler) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Strings.text("worldgen.generator-editor-menu.current-value", "value", value));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-editor-menu.click-edit")));
        setButton(slot, new ItemBuilder(Material.fromKey(materialKey))
                        .name(color + Style.smallCaps(label)).lore(lore).build(),
                p -> { Sounds.click(p); handler.accept(p); });
    }

    protected void toggleTile(int slot, String label, boolean on, Consumer<Player> handler) {
        setButton(slot, new ItemBuilder(Material.fromKey(on ? "minecraft:lime_dye" : "minecraft:gray_dye"))
                .name((on ? "#7be05d" : "#F55C5C") + Style.smallCaps(label))
                .lore(Style.LORE + Strings.text("worldgen.generator-editor-menu.state-prefix") + (on ? Strings.text("worldgen.generator-editor-menu.on") : Strings.text("worldgen.generator-editor-menu.off")),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-editor-menu.click-toggle")))
                .build(), p -> { Sounds.click(p); handler.accept(p); });
    }
}
