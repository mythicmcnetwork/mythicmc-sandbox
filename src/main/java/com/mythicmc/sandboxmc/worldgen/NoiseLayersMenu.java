package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.NoiseLayer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class NoiseLayersMenu extends Menu {

    private static final String[] KEYS = {
            "continentalness", "erosion", "weirdness", "temperature",
            "humidity", "detail"};
    private static final String[] COLORS = {
            "#7be05d", "#c79a6b", "#c792ea", "#F55C5C", "#54e0a0", "#54b4f0"};
    private static final int[] SLOTS = {10, 11, 12, 13, 19, 20};

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public NoiseLayersMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.noise-layers-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        build();
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        for (int i = 0; i < KEYS.length; i++) {
            String key = KEYS[i];
            String color = COLORS[i];
            NoiseLayer layer = NoiseLayerMenu.layerOf(gen, key);
            setButton(SLOTS[i], new ItemBuilder(Material.fromKey("minecraft:note_block"))
                    .name(color + Style.smallCaps(pretty(key)))
                .lore(Style.LORE + Strings.text("worldgen.noise-layers-menu.octaves", "count", layer.octaves),
                        Style.LORE + Strings.text("worldgen.noise-layers-menu.amplitude", "value", layer.amplitude),
                            "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.noise-layers-menu.edit")))
                    .build(), p -> { Sounds.click(p); new NoiseLayerMenu(store, worlds, genId, key).open(p); });
        }

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.noise-layers-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.noise-layers-menu.close"))).build(), Player::closeInventory);
    }

    static String pretty(String key) {
        return switch (key) {
            case "continentalness" -> Strings.text("worldgen.noise-layers-menu.name.continentalness");
            case "erosion" -> Strings.text("worldgen.noise-layers-menu.name.erosion");
            case "weirdness" -> Strings.text("worldgen.noise-layers-menu.name.weirdness");
            case "temperature" -> Strings.text("worldgen.noise-layers-menu.name.temperature");
            case "humidity" -> Strings.text("worldgen.noise-layers-menu.name.humidity");
            case "detail" -> Strings.text("worldgen.noise-layers-menu.name.detail");
            default -> key;
        };
    }

    static List<String> keys() {
        return List.of(KEYS);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
