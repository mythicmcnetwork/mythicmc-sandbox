package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.NoiseLayer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.function.BiConsumer;

/**
 * A sample is fbm(x*frequency, z*frequency, octaves, lacunarity, persistence) * amplitude; the seed offset picks the
 * seeded noise in the bank.
 */
public final class NoiseLayerMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.noise-layer-menu.";

    private final NoiseLayersMenu.Channel channel;

    public NoiseLayerMenu(GeneratorStore store, WorldStore worlds, String genId, NoiseLayersMenu.Channel channel) {
        super(Strings.text(KEY + "title", "layer", channel.label()), store, worlds, genId);
        this.channel = channel;
        NoiseLayer layer = channel.layer.apply(gen.noise);
        doubleTile(10, Material.CLOCK, "#54b4f0", "frequency", layer.frequency, 0.0, 1.0,
                (p, v) -> layer.frequency = v);
        doubleTile(12, Material.SCAFFOLDING, "#7be05d", "amplitude", layer.amplitude, -64.0, 64.0,
                (p, v) -> layer.amplitude = v);
        doubleTile(14, Material.SPYGLASS, "#c792ea", "lacunarity", layer.lacunarity, 0.0, 8.0,
                (p, v) -> layer.lacunarity = v);
        doubleTile(16, Material.FEATHER, "#fcca56", "persistence", layer.persistence, 0.0, 1.0,
                (p, v) -> layer.persistence = v);
        intTile(20, Material.REPEATER, "#54e0a0", "octaves", layer.octaves, 1, 8, (p, v) -> layer.octaves = v);
        intTile(22, Material.WHEAT_SEEDS, "#c79a6b", "seed-offset", layer.seedOffset, 0, 7,
                (p, v) -> layer.seedOffset = v);
        nav(Strings.text(KEY + "back"), Strings.text(KEY + "close"), p -> new NoiseLayersMenu(store, worlds, genId).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new NoiseLayerMenu(store, worlds, genId, channel).open(player);
    }

    @Override
    protected String currentLine(String value) {
        return Style.LORE + Strings.text(KEY + "current", "value", value);
    }

    @Override
    protected String editCta() {
        return Strings.text(KEY + "edit");
    }

    private void doubleTile(int slot, Material icon, String color, String setting, double current, double min,
                            double max, BiConsumer<Player, Double> set) {
        doubleTile(slot, icon, color, Strings.text(KEY + setting), Strings.lines(KEY + setting + "-desc"), current,
                min, max, (p, v) -> { set.accept(p, v); announce(p, setting, v); });
    }

    private void intTile(int slot, Material icon, String color, String setting, int current, int min, int max,
                         BiConsumer<Player, Integer> set) {
        intTile(slot, icon, color, Strings.text(KEY + setting), Strings.lines(KEY + setting + "-desc"), current,
                min, max, (p, v) -> { set.accept(p, v); announce(p, setting, v); });
    }

    private void announce(Player player, String setting, Object value) {
        String label = Strings.text(player, KEY + "feedback.setting",
                "layer", channel.label(), "setting", Strings.text(player, KEY + setting));
        announceSet(player, KEY + "feedback.subject", label, value);
    }
}
