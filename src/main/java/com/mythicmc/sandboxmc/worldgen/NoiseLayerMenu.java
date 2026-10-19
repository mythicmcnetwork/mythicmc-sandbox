package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Editors;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A sample is fbm(x*frequency, z*frequency, octaves, lacunarity, persistence) * amplitude; the seed offset picks the
 * seeded noise in the bank.
 */
public final class NoiseLayerMenu extends Menu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final String key;

    public NoiseLayerMenu(GeneratorStore store, WorldStore worlds, String genId, String key) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.noise-layer-menu.title", "layer", NoiseLayersMenu.pretty(key))));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.key = key;
        build();
    }

    private void reopen(Player player) {
        new NoiseLayerMenu(store, worlds, genId, key).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        NoiseLayer layer = layerOf(gen, key);

        valueTile(10, "minecraft:clock", "#54b4f0", Strings.text("worldgen.noise-layer-menu.frequency"), String.valueOf(layer.frequency),
                Strings.lines("worldgen.noise-layer-menu.frequency-desc"),
                p -> Editors.promptDouble(p, Strings.text("worldgen.noise-layer-menu.frequency"), layer.frequency, 0.0, 1.0, v -> {
                    layer.frequency = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.frequency", v);
                }, () -> reopen(p)));

        valueTile(12, "minecraft:scaffolding", "#7be05d", Strings.text("worldgen.noise-layer-menu.amplitude"), String.valueOf(layer.amplitude),
                Strings.lines("worldgen.noise-layer-menu.amplitude-desc"),
                p -> Editors.promptDouble(p, Strings.text("worldgen.noise-layer-menu.amplitude"), layer.amplitude, -64.0, 64.0, v -> {
                    layer.amplitude = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.amplitude", v);
                }, () -> reopen(p)));

        valueTile(14, "minecraft:spyglass", "#c792ea", Strings.text("worldgen.noise-layer-menu.lacunarity"), String.valueOf(layer.lacunarity),
                Strings.lines("worldgen.noise-layer-menu.lacunarity-desc"),
                p -> Editors.promptDouble(p, Strings.text("worldgen.noise-layer-menu.lacunarity"), layer.lacunarity, 0.0, 8.0, v -> {
                    layer.lacunarity = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.lacunarity", v);
                }, () -> reopen(p)));

        valueTile(16, "minecraft:feather", "#fcca56", Strings.text("worldgen.noise-layer-menu.persistence"), String.valueOf(layer.persistence),
                Strings.lines("worldgen.noise-layer-menu.persistence-desc"),
                p -> Editors.promptDouble(p, Strings.text("worldgen.noise-layer-menu.persistence"), layer.persistence, 0.0, 1.0, v -> {
                    layer.persistence = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.persistence", v);
                }, () -> reopen(p)));

        valueTile(20, "minecraft:repeater", "#54e0a0", Strings.text("worldgen.noise-layer-menu.octaves"), String.valueOf(layer.octaves),
                Strings.lines("worldgen.noise-layer-menu.octaves-desc"),
                p -> Editors.promptInt(p, Strings.text("worldgen.noise-layer-menu.octaves"), layer.octaves, 1, 8, v -> {
                    layer.octaves = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.octaves", v);
                }, () -> reopen(p)));

        valueTile(22, "minecraft:wheat_seeds", "#c79a6b", Strings.text("worldgen.noise-layer-menu.seed-offset"), String.valueOf(layer.seedOffset),
                Strings.lines("worldgen.noise-layer-menu.seed-offset-desc"),
                p -> Editors.promptInt(p, Strings.text("worldgen.noise-layer-menu.seed-offset"), layer.seedOffset, 0, 7, v -> {
                    layer.seedOffset = v;
                    store.save(gen);
                    announce(p, "worldgen.noise-layer-menu.seed-offset", v);
                }, () -> reopen(p)));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.noise-layer-menu.back"))).build(),
                p -> { Sounds.click(p); new NoiseLayersMenu(store, worlds, genId).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.noise-layer-menu.close"))).build(), Player::closeInventory);
    }

    private void announce(Player player, String labelKey, Object value) {
        String setting = Strings.text(player, "worldgen.noise-layer-menu.feedback.setting",
                "layer", NoiseLayersMenu.pretty(key), "setting", Strings.text(player, labelKey));
        GeneratorEditorMenu.announceSet(player, "worldgen.noise-layer-menu.feedback.subject", setting, value);
    }

    static NoiseLayer layerOf(GeneratorDef gen, String key) {
        return switch (key) {
            case "erosion" -> gen.noise.erosion;
            case "weirdness" -> gen.noise.weirdness;
            case "temperature" -> gen.noise.temperature;
            case "humidity" -> gen.noise.humidity;
            case "detail" -> gen.noise.detail;
            default -> gen.noise.continentalness;
        };
    }

    private void valueTile(int slot, String materialKey, String color, String label, String value,
                           List<String> description, Consumer<Player> handler) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
            lore.add(Style.LORE + Strings.text("worldgen.noise-layer-menu.current", "value", value));
        lore.add("");
            lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.noise-layer-menu.edit")));
        setButton(slot, new ItemBuilder(Material.fromKey(materialKey))
                .name(color + Style.smallCaps(label)).lore(lore).build(),
                p -> { Sounds.click(p); handler.accept(p); });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
